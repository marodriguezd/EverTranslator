package com.marodriguezd.evertranslator.repo

import android.content.Context
import androidx.lifecycle.asFlow
import com.chibatching.kotpref.livedata.asLiveData
import java.io.File
import java.io.IOException
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import com.marodriguezd.evertranslator.api.ApiHub
import com.marodriguezd.evertranslator.pref.AppPref
import com.marodriguezd.evertranslator.recognition.RecognitionLanguage
import com.marodriguezd.evertranslator.recognition.TesseractTextRecognizer
import com.marodriguezd.evertranslator.recognition.TextRecognitionProviderType
import com.marodriguezd.evertranslator.recognition.TextRecognizer
import com.marodriguezd.evertranslator.utils.LangCode
import com.marodriguezd.evertranslator.utils.Logger
import com.marodriguezd.evertranslator.utils.Utils

class OCRRepository {
    private val logger: Logger by lazy { Logger(OCRRepository::class) }
    private val context: Context by lazy { Utils.context }

    // Every in-flight download, not just the latest: a second download must
    // never orphan the first one's cancellation handle.
    // (newSetFromMap, not ConcurrentHashMap.newKeySet: the latter needs
    // API 24 and minSdk is 21.)
    private val activeDownloadCalls: MutableSet<Call<ResponseBody>> =
        Collections.newSetFromMap(ConcurrentHashMap())

    val selectedOCRLangFlow: Flow<LangCode>
        get() = AppPref.asLiveData(AppPref::selectedOCRLang).asFlow()
            .map { LangCode(it) }
            .flowOn(Dispatchers.Default)

    fun getAllOCRLanguages(): Flow<List<RecognitionLanguage>> = flow {
        val supportedLangList = TextRecognizer.allSupportedLanguages(
            AppPref.selectedOCRLangCode,
            AppPref.selectedOCRProvider
        )

        emit(supportedLangList)
    }.flowOn(Dispatchers.Default)

    suspend fun setSelectedOCRLanguage(
        langCode: LangCode,
        ocrProviderType: TextRecognitionProviderType,
    ) {
        withContext(Dispatchers.Default) {
            AppPref.selectedOCRLangCode = langCode
            AppPref.selectedOCRProvider = ocrProviderType
        }
    }

    @Throws(Exception::class)
    suspend fun downloadTessData(
        langCode: String,
        destFile: File = TesseractTextRecognizer.getTessDataFile(langCode),
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): Boolean =
        withContext(Dispatchers.IO) {
            val call = ApiHub.tessDataDownloader.downloadFromGithub(langCode)
            activeDownloadCalls.add(call)
            try {
                // Enqueued instead of execute(): cancelling the coroutine
                // now cancels the HTTP call, and vice versa.
                val response = suspendCancellableCoroutine {
                    it.invokeOnCancellation { call.cancel() }
                    call.enqueue(object : Callback<ResponseBody> {
                        override fun onResponse(
                            call: Call<ResponseBody>,
                            response: Response<ResponseBody>
                        ) {
                            if (it.isActive) it.resume(response)
                        }

                        override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                            if (it.isActive) it.resumeWithException(t)
                        }
                    })
                }
                if (response.isSuccessful) {
                    return@withContext response.body()?.saveToFile(destFile, onProgress) == true
                } else {
                    val status = response.code()
                    val error = response.errorBody()?.string()
                    val msg = "Download Tesseract data failed, status: $status, error: $error"
                    logger.warn(msg)

                    throw Exception(msg)
                }
            } catch (e: Exception) {
                logger.warn("Download Tesseract data failed", e)

                throw e
            } finally {
                activeDownloadCalls.remove(call)
            }
        }

    fun cancelDownloadingTessData() {
        activeDownloadCalls.forEach { it.cancel() }
    }

    @Throws(IOException::class)
    suspend fun ResponseBody.saveToFile(
        destFile: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): Boolean =
        withContext(Dispatchers.IO) {
            val parent = destFile.parentFile ?: run {
                logger.error("Tesseract data destination has no parent, path: $destFile")
                return@withContext false
            }
            if (!parent.exists() && !parent.mkdirs()) {
                logger.error("Creating tesseract data folder failed, path: $parent")
                return@withContext false
            }
            val temp = File.createTempFile(destFile.name, ".tmp", parent)
            val totalBytes = contentLength()
            var downloadedBytes = 0L
            var lastProgress = -1
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var moved = false

            try {
                byteStream().use { input ->
                    temp.outputStream().use { output ->
                        while (true) {
                            val bytesRead = input.read(buffer)
                            if (bytesRead == -1) break

                            output.write(buffer, 0, bytesRead)
                            downloadedBytes += bytesRead
                            if (totalBytes > 0) {
                                val progress = (downloadedBytes * 100 / totalBytes).toInt()
                                if (progress != lastProgress) {
                                    onProgress(downloadedBytes, totalBytes)
                                    lastProgress = progress
                                }
                            } else if (downloadedBytes == bytesRead.toLong()) {
                                onProgress(downloadedBytes, totalBytes)
                            }
                        }
                    }
                }

                if (destFile.exists() && !destFile.delete()) {
                    logger.error("Deleting dest tesseract data failed, path: $destFile")
                    return@withContext false
                }
                if (!temp.renameTo(destFile)) {
                    logger.error("Moving downloaded tesseract data failed, path: $destFile")
                    return@withContext false
                }
                moved = true
            } finally {
                if (!moved) temp.delete()
            }

            return@withContext true
        }
}
