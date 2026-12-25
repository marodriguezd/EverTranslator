package com.marodriguezd.evertranslator.translator.googlemlkit

import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import com.marodriguezd.evertranslator.R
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
        val langList = supportedLanguages().filter {
            it.code.firstPart() == AppPref.selectedOCRLangCode.firstPart()
                    || it.code.firstPart() == AppPref.selectedTranslationLangCode.firstPart()
        }.map { it.code.value }.toList()

        return GoogleMLKitModelManager.checkTranslationResources(langList)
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
