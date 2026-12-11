package com.marodriguezd.evertranslator.translator.mymemory

import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.pages.setting.SettingManager
import com.marodriguezd.evertranslator.pref.AppPref
import com.marodriguezd.evertranslator.translator.TranslationLanguage
import com.marodriguezd.evertranslator.translator.TranslationProviderType
import com.marodriguezd.evertranslator.translator.TranslationResult
import com.marodriguezd.evertranslator.translator.Translator
import com.marodriguezd.evertranslator.utils.Logger
import com.marodriguezd.evertranslator.utils.firstPart

object MyMemoryTranslator : Translator {
    private val logger: Logger by lazy { Logger(this::class) }

    override val type: TranslationProviderType
        get() = TranslationProviderType.MyMemory

    override val defaultLanguage: String
        get() = "en-GB"

    override suspend fun supportedLanguages(): List<TranslationLanguage> {
        val langCodeList =
            context.resources.getStringArray(R.array.mymemory_translationLangCode_iso639_iso3166)
        val langNameList = context.resources.getStringArray(R.array.mymemory_translationLangName)

        val selectedLangCode = selectedLangCode(langCodeList)

        return (langCodeList.indices).map { i ->
            val code = langCodeList[i]
            val name = langNameList[i]

            TranslationLanguage(
                code = code,
                displayName = name,
                selected = code == selectedLangCode
            )
        }
    }

    override suspend fun translate(text: String, sourceLangCode: String): TranslationResult {
        if (!isLangSupport()) {
            return TranslationResult.SourceLangNotSupport(type)
        }

        if (text.isBlank()) {
            return TranslationResult.TranslatedResult(result = "", type)
        }

        val targetLangCode = supportedLanguages().firstOrNull { it.selected }?.code
            ?: return TranslationResult.TranslationFailed(IllegalArgumentException("The selected translation language is not found"))

        if (AppPref.selectedOCRLang.firstPart() == targetLangCode) {
            return TranslationResult.TranslatedResult(result = text, type)
        }

        return doTranslate(
            text = text,
            sourceLangCode = sourceLangCode,
            targetLangCode = targetLangCode,
            email = SettingManager.myMemoryEmail,
        )
    }

    private suspend fun doTranslate(
        text: String,
        sourceLangCode: String,
        targetLangCode: String,
        email: String?,
    ): TranslationResult {
        MyMemoryTranslatorAPI.translate(
            text = text,
            from = sourceLangCode,
            to = targetLangCode,
            email = email,
        ).onSuccess {
            return TranslationResult.TranslatedResult(it, type)
        }.onFailure {
            return TranslationResult.TranslationFailed(it)
        }

        return TranslationResult.TranslationFailed(IllegalStateException("Illegal state"))
    }
}
