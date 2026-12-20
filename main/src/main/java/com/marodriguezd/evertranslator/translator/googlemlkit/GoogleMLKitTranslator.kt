package com.marodriguezd.evertranslator.translator.googlemlkit

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.floatings.dialog.DialogView
import com.marodriguezd.evertranslator.log.EventLog
import com.marodriguezd.evertranslator.pref.AppPref
import com.marodriguezd.evertranslator.translator.TranslationLanguage
import com.marodriguezd.evertranslator.translator.TranslationProviderType
import com.marodriguezd.evertranslator.translator.TranslationResult
import com.marodriguezd.evertranslator.translator.Translator
import com.marodriguezd.evertranslator.utils.LangCode
import com.marodriguezd.evertranslator.utils.firstPart

object GoogleMLKitTranslator : Translator {
    private const val DOWNLOAD_SITE = "GoogleMLKit"

    // Explicit owner of the model downloads. The download dialog's OK button
    // launches the download here and it must run to completion after
    // checkEnvironment has returned, so the scope shares this translator
    // object's process lifetime and is never cancelled — the same lifetime
    // and dispatcher (Main, under a SupervisorJob) the launch had when
    // checkEnvironment borrowed the caller's scope for it.
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val remoteModelManager: RemoteModelManager by lazy { RemoteModelManager.getInstance() }

    override val type: TranslationProviderType
        get() = TranslationProviderType.GoogleMLKit

    private val clientLock = Any()
    private var currentClient: ClientHolder? = null

    // A client is closed only once it has been replaced AND its last
    // in-flight translation has finished: never closed under an active
    // call, and never leaked by being overwritten while still current.
    private class ClientHolder(
        val langKey: String,
        val client: com.google.mlkit.nl.translate.Translator
    ) {
        var users = 0
        var retired = false
    }

    private fun acquireClient(
        langKey: String,
        sourceLang: String,
        targetLang: String
    ): ClientHolder = synchronized(clientLock) {
        val current = currentClient
        if (current != null && current.langKey == langKey) {
            current.users++
            return@synchronized current
        }
        val created = ClientHolder(
            langKey,
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(sourceLang)
                    .setTargetLanguage(targetLang)
                    .build()
            )
        )
        created.users = 1
        if (current != null) {
            current.retired = true
            if (current.users == 0) current.client.close()
        }
        currentClient = created
        created
    }

    private fun releaseClient(holder: ClientHolder) {
        synchronized(clientLock) {
            holder.users--
            if (holder.retired && holder.users == 0) holder.client.close()
        }
    }

    override suspend fun supportedLanguages(): List<TranslationLanguage> {
        val langCodeList =
            context.resources.getStringArray(R.array.google_MLKit_translationLangCode_iso6391)
        val langNameList =
            context.resources.getStringArray(R.array.google_MLKit_translationLangName)

        val selectedLangCode = selectedLangCode(langCodeList)

        return (0 until minOf(langCodeList.size, langNameList.size)).map { i ->
            val code = langCodeList[i]
            val name = langNameList[i]

            TranslationLanguage(
                code = LangCode(code),
                displayName = name,
                selected = LangCode(code) == selectedLangCode
            )
        }
    }

    override suspend fun checkEnvironment(): Boolean = checkTranslationResources()

    override suspend fun translate(text: String, sourceLangCode: LangCode): TranslationResult {
        if (!isLangSupport()) {
            return TranslationResult.SourceLangNotSupport(type)
        }

        val targetLangCode = supportedLanguages().firstOrNull { it.selected }?.code
            ?: return TranslationResult.TranslationFailed(IllegalArgumentException("Selected language code is not found"))
        val sourceLang = TranslateLanguage.fromLanguageTag(sourceLangCode.firstPart())
            ?: return TranslationResult.TranslationFailed(IllegalArgumentException("Parsing language tag failed, sourceLangCode: $sourceLangCode"))
        val targetLang = TranslateLanguage.fromLanguageTag(targetLangCode.value)
            ?: return TranslationResult.TranslationFailed(IllegalArgumentException("Parsing language tag failed, targetLangCode: $targetLangCode"))

        val langKey = "${sourceLang}_$targetLang"

        val holder = acquireClient(langKey, sourceLang, targetLang)
        return try {
            translateWith(holder.client, text)
        } finally {
            releaseClient(holder)
        }
    }

    private suspend fun translateWith(
        client: com.google.mlkit.nl.translate.Translator,
        text: String
    ): TranslationResult = suspendCancellableCoroutine { c ->
        client.translate(text)
            .addOnSuccessListener {
                if (c.isActive) {
                    c.resume(
                        TranslationResult.TranslatedResult(
                            it, type
                        )
                    )
                }
            }
            .addOnFailureListener {
                if (c.isActive) c.resumeWithException(it)
            }
    }

    private suspend fun checkTranslationResources(): Boolean {
        val langList = supportedLanguages().filter {
            it.code.firstPart() == AppPref.selectedOCRLangCode.firstPart()
                    || it.code.firstPart() == AppPref.selectedTranslationLangCode.firstPart()
        }.map { it.code.value }.toList()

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

    private suspend fun checkResources(langList: List<String>): List<String> =
        suspendCancellableCoroutine {
            remoteModelManager.getDownloadedModels(TranslateRemoteModel::class.java)
                .addOnSuccessListener { modelList ->
                    if (it.isActive) it.resume(langList - modelList.map { it.language }.toSet())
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
