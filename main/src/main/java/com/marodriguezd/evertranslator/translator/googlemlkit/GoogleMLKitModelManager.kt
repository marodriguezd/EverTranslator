package com.marodriguezd.evertranslator.translator.googlemlkit

import android.content.Context
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.floatings.dialog.DialogView
import com.marodriguezd.evertranslator.log.EventLog
import com.marodriguezd.evertranslator.utils.Utils
import com.marodriguezd.evertranslator.utils.firstPart
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Owns the ML Kit translation models for [GoogleMLKitTranslator]: checking
 * which of the needed models are on the device and downloading the missing
 * ones, with the dialogs that go with it. The translator itself only
 * translates; whether its models exist is this object's one job.
 */
object GoogleMLKitModelManager {
    private const val DOWNLOAD_SITE = "GoogleMLKit"

    private val context: Context
        get() = Utils.context

    // Explicit owner of the model downloads. The download dialog's OK button
    // launches the download here and it must run to completion after
    // checkTranslationResources has returned, so the scope shares this
    // object's process lifetime and is never cancelled (Main, under a
    // SupervisorJob).
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val remoteModelManager: RemoteModelManager by lazy { RemoteModelManager.getInstance() }

    suspend fun checkTranslationResources(langList: List<String>): Boolean {
        val langToDownload = try {
            checkResources(langList)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            EventLog.logException(e)

            DialogView(context).apply {
                setTitle(context.getString(R.string.title_failed_to_check_resources))
                setMessage(e.localizedMessage ?: context.getString(R.string.error_unknown))
                setDialogType(DialogView.DialogType.CONFIRM_ONLY)
            }.attachToScreen()
            return false
        }

        if (langToDownload.isNotEmpty()) {
            DialogView(context).apply {
                setTitle(context.getString(R.string.title_download))
                setMessage(
                    context.getString(R.string.msg_models_to_download) +
                            "\n\n${displayNamesOf(langToDownload)}"
                )
                setDialogType(DialogView.DialogType.CONFIRM_CANCEL)

                onButtonOkClicked = {
                    downloadScope.launch {
                        downloadTranslationResources(langToDownload)
                    }
                }
            }.attachToScreen()

            EventLog.logShowOCRFilesNotFoundAlert()

            return false
        }
        return true
    }

    private suspend fun checkResources(langList: List<String>): List<String> {
        val downloaded = try {
            downloadedLanguageCodes()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // ML Kit's bulk enumeration of the downloaded models fails
            // inside the library on a cold model store (translate
            // 17.0.3: getDownloadedModels dies with an NPE before any
            // model exists; seen on device on the cold installs of
            // 29 Dec 2026, 2/2). This check only needs the languages
            // in langList, so fall back to asking for each one; a
            // failure there is a real error and propagates as before.
            return langList.filterNot { isModelDownloaded(it) }
        }
        return langList - downloaded
    }

    private suspend fun downloadedLanguageCodes(): Set<String> =
        suspendCancellableCoroutine {
            remoteModelManager.getDownloadedModels(TranslateRemoteModel::class.java)
                .addOnSuccessListener { modelList ->
                    if (it.isActive) it.resume(modelList.map { it.language }.toSet())
                }
                .addOnFailureListener { e ->
                    if (it.isActive) it.resumeWithException(e)
                }
        }

    private suspend fun isModelDownloaded(lang: String): Boolean =
        suspendCancellableCoroutine {
            remoteModelManager.isModelDownloaded(TranslateRemoteModel.Builder(lang).build())
                .addOnSuccessListener { downloaded ->
                    if (it.isActive) it.resume(downloaded)
                }
                .addOnFailureListener { e ->
                    if (it.isActive) it.resumeWithException(e)
                }
        }

    /**
     * Maps ISO-639-1 codes to the human readable language names declared in resources,
     * so the download dialog shows "Spanish" instead of "es".
     */
    private fun displayNameOf(code: String): String {
        val langCodeList =
            context.resources.getStringArray(R.array.google_MLKit_translationLangCode_iso6391)
        val langNameList =
            context.resources.getStringArray(R.array.google_MLKit_translationLangName)
        val index = langCodeList.indexOfFirst { it.firstPart() == code.firstPart() }
        return if (index >= 0 && index < langNameList.size) {
            "${langNameList[index]} ($code)"
        } else {
            code
        }
    }

    private fun displayNamesOf(codes: List<String>): String =
        codes.joinToString(", ") { displayNameOf(it) }

    private suspend fun downloadResources(
        langList: List<String>,
        onStartDownloading: (index: Int, lang: String) -> Unit = { _, _ -> },
        onProgress: (completed: Int, total: Int) -> Unit,
    ) {
        for ((index, lang) in langList.withIndex()) {
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            onStartDownloading(index, lang)
            suspendCancellableCoroutine { c ->
                remoteModelManager.download(
                    TranslateRemoteModel.Builder(lang).build(),
                    DownloadConditions.Builder().build()
                ).addOnSuccessListener {
                    if (c.isActive) c.resume(Any())
                }.addOnFailureListener {
                    if (c.isActive) c.resumeWithException(it)
                }
            }
            onProgress(index + 1, langList.size)
        }
    }

    private fun buildDownloadMessage(
        langList: List<String>,
        completed: Int,
        currentIndex: Int,
    ): String = buildString {
        append(context.getString(R.string.msg_downloading_language_models))
        append("\n\n")
        val total = langList.size
        val percent = if (total > 0) completed * 100 / total else 0
        append(
            context.getString(
                R.string.msg_download_progress_count,
                (currentIndex + 1).coerceAtMost(total),
                total,
            )
        )
        append(" ($percent%)")
        langList.getOrNull(currentIndex)?.let {
            append("\n")
            append(context.getString(R.string.msg_downloading_current_model, displayNameOf(it)))
        }
        if (completed > 0) {
            append("\n")
            append(
                context.getString(
                    R.string.msg_download_completed_models,
                    displayNamesOf(langList.take(completed)),
                )
            )
        }
        val pending = langList.drop(maxOf(completed, currentIndex + 1))
        if (pending.isNotEmpty()) {
            append("\n")
            append(
                context.getString(R.string.msg_download_pending_models, displayNamesOf(pending))
            )
        }
    }

    private suspend fun downloadTranslationResources(langList: List<String>) {
        val downloadJob = kotlinx.coroutines.currentCoroutineContext()[Job]
        val dialog = DialogView(context).apply {
            setTitle(context.getString(R.string.title_resources_downloading))
            setMessage(buildDownloadMessage(langList, completed = 0, currentIndex = 0))
            setDownloadProgress(0)
            setDialogType(DialogView.DialogType.CANCEL_ONLY)
            setCancelByClickingOutside(false)
            onButtonCancelClicked = {
                downloadJob?.cancel()
            }

            attachToScreen()
        }

        EventLog.logStartDownloadOCRFile(langList.joinToString(","), DOWNLOAD_SITE)

        try {
            downloadResources(
                langList,
                onStartDownloading = { index, _ ->
                    dialog.setMessageAndProgress(
                        buildDownloadMessage(langList, completed = index, currentIndex = index),
                        index * 100 / langList.size,
                    )
                },
            ) { completed, total ->
                dialog.setMessageAndProgress(
                    buildDownloadMessage(
                        langList,
                        completed = completed,
                        currentIndex = completed.coerceAtMost(total - 1),
                    ),
                    completed * 100 / total,
                )
            }

            dialog.detachFromScreen()
            DialogView(context).apply {
                setTitle(context.getString(R.string.title_resouces_downloaded))
                setMessage(context.getString(R.string.msg_resouces_downloaded))
                setDialogType(DialogView.DialogType.CONFIRM_ONLY)
            }.attachToScreen()

            EventLog.logOCRFileDownloadFinished()
        } catch (e: CancellationException) {
            dialog.detachFromScreen()
            throw e
        } catch (e: Exception) {
            EventLog.logException(e)

            dialog.detachFromScreen()
            DialogView(context).apply {
                setTitle(context.getString(R.string.title_downloading_resouces_failed))
                setMessage(e.localizedMessage ?: context.getString(R.string.error_unknown))
                setDialogType(DialogView.DialogType.CONFIRM_ONLY)
            }.attachToScreen()

            EventLog.logOCRFileDownloadFailed(
                langList.joinToString(","), DOWNLOAD_SITE,
                e.localizedMessage ?: e.message
            )
        }
    }
}
