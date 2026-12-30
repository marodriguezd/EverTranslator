package com.marodriguezd.evertranslator.translator.googlemlkit

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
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
    override val type: TranslationProviderType
        get() = TranslationProviderType.GoogleMLKit

    private const val DOWNLOAD_SITE = "GoogleMLKit"
    private const val MODEL_ENSURE_GRACE_MS = 500L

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

    override suspend fun checkEnvironment(): Boolean {
        val sourceLang =
            TranslateLanguage.fromLanguageTag(AppPref.selectedOCRLangCode.firstPart())
        val targetLang = supportedLanguages().firstOrNull { it.selected }?.code?.let {
            TranslateLanguage.fromLanguageTag(it.value)
        }

        // Pairs that cannot be resolved, and same-language pairs, need no
        // model download: translate() reports its own error for them, as
        // it did when the old model check found nothing to download.
        if (sourceLang == null || targetLang == null || sourceLang == targetLang) {
            return true
        }

        val holder = acquireClient("${sourceLang}_$targetLang", sourceLang, targetLang)
        return try {
            ensureModelDownloaded(holder.client, sourceLang, targetLang)
        } finally {
            releaseClient(holder)
        }
    }

    /**
     * Makes sure the pair's translation model is on the device, through
     * the Translator client itself (downloadModelIfNeeded). The route
     * through RemoteModelManager is gone: its model queries fail inside
     * ML Kit on a cold model store (H2, device evidence 29 Dec 2026),
     * while the client route is the library's own supported path.
     *
     * What the user sees: a model that is already downloaded completes
     * the task inside the grace window and no dialog ever appears. A
     * real download outlives the window and gets the indeterminate
     * progress dialog; cancelling it aborts the wait (the library keeps
     * downloading in the background, and the next attempt finds the
     * model or waits again). A failure always ends in the error dialog,
     * never in silence.
     */
    private suspend fun ensureModelDownloaded(
        client: com.google.mlkit.nl.translate.Translator,
        sourceLang: String,
        targetLang: String
    ): Boolean = coroutineScope {
        val download = async { downloadModel(client) }
        val pair = "$sourceLang,$targetLang"

        val finishedInGrace = try {
            withTimeoutOrNull(MODEL_ENSURE_GRACE_MS) {
                download.await()
                true
            } ?: false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            EventLog.logException(e)
            showDownloadFailedDialog(e)
            return@coroutineScope false
        }
        if (finishedInGrace) return@coroutineScope true

        EventLog.logStartDownloadOCRFile(pair, DOWNLOAD_SITE)
        val dialog = DialogView(context).apply {
            setTitle(context.getString(R.string.title_resources_downloading))
            setMessage(context.getString(R.string.msg_downloading_language_models))
            setIndeterminateDownloadProgress()
            setDialogType(DialogView.DialogType.CANCEL_ONLY)
            setCancelByClickingOutside(false)
            onButtonCancelClicked = { download.cancel() }
            attachToScreen()
        }

        try {
            download.await()
            dialog.detachFromScreen()
            EventLog.logOCRFileDownloadFinished()
            true
        } catch (e: CancellationException) {
            dialog.detachFromScreen()
            // The dialog's cancel button cancels the download wait;
            // only a cancellation of this coroutine itself propagates.
            if (isActive) {
                false
            } else {
                throw e
            }
        } catch (e: Exception) {
            dialog.detachFromScreen()
            EventLog.logException(e)
            EventLog.logOCRFileDownloadFailed(
                pair,
                DOWNLOAD_SITE,
                e.localizedMessage ?: e.message
            )
            showDownloadFailedDialog(e)
            false
        }
    }

    private suspend fun downloadModel(client: com.google.mlkit.nl.translate.Translator) =
        suspendCancellableCoroutine { c ->
            client
                .downloadModelIfNeeded(DownloadConditions.Builder().build())
                .addOnSuccessListener {
                    if (c.isActive) c.resume(Unit)
                }.addOnFailureListener { e ->
                    if (c.isActive) c.resumeWithException(e)
                }
        }

    private fun showDownloadFailedDialog(e: Exception) {
        DialogView(context).apply {
            setTitle(context.getString(R.string.title_downloading_resouces_failed))
            setMessage(e.localizedMessage ?: context.getString(R.string.error_unknown))
            setDialogType(DialogView.DialogType.CONFIRM_ONLY)
        }.attachToScreen()
    }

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
}
