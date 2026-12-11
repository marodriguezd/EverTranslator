package com.marodriguezd.evertranslator.translator

import android.content.Context
import android.os.Build
import androidx.annotation.StringRes
import kotlinx.coroutines.CoroutineScope
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.pref.AppPref
import com.marodriguezd.evertranslator.translator.app.BingTranslateAppTranslator
import com.marodriguezd.evertranslator.translator.app.GoogleTranslateAppTranslator
import com.marodriguezd.evertranslator.translator.app.OtherTranslateAppTranslator
import com.marodriguezd.evertranslator.translator.app.PapagoTranslateAppTranslator
import com.marodriguezd.evertranslator.translator.app.YandexTranslateAppTranslator
import com.marodriguezd.evertranslator.translator.azure.MicrosoftAzureTranslator
import com.marodriguezd.evertranslator.translator.googlemlkit.GoogleMLKitTranslator
import com.marodriguezd.evertranslator.translator.mymemory.MyMemoryTranslator
import com.marodriguezd.evertranslator.translator.ocronly.OCROnlyTranslator
import com.marodriguezd.evertranslator.utils.Constants
import com.marodriguezd.evertranslator.utils.Utils
import com.marodriguezd.evertranslator.utils.firstPart

interface Translator {
    companion object {
        fun getTranslator(
            type: TranslationProviderType = TranslationProviderType.fromKey(
                AppPref.selectedTranslationProvider
            )
        ): Translator =
            when (type) {
                TranslationProviderType.MicrosoftAzure -> MicrosoftAzureTranslator
                TranslationProviderType.GoogleMLKit -> GoogleMLKitTranslator
                TranslationProviderType.MyMemory -> MyMemoryTranslator
                TranslationProviderType.GoogleTranslateApp -> GoogleTranslateAppTranslator
                TranslationProviderType.BingTranslateApp -> BingTranslateAppTranslator
                TranslationProviderType.PapagoTranslateApp -> PapagoTranslateAppTranslator
                TranslationProviderType.YandexTranslateApp -> YandexTranslateAppTranslator
                TranslationProviderType.OtherTranslateApp -> OtherTranslateAppTranslator
                TranslationProviderType.OCROnly -> OCROnlyTranslator
            }
    }

    val type: TranslationProviderType
    val context: Context
        get() = Utils.context
    val translationHint: String?
        get() = null
    val defaultLanguage: String
        get() = Constants.DEFAULT_TRANSLATION_LANG

    suspend fun checkEnvironment(coroutineScope: CoroutineScope): Boolean = true

    suspend fun isLangSupport(): Boolean =
        supportedLanguages().any { it.code.firstPart() == AppPref.selectedOCRLang.firstPart() }

    suspend fun supportedLanguages(): List<TranslationLanguage> = emptyList()
    suspend fun translate(text: String, sourceLangCode: String): TranslationResult
    suspend fun selectedLangCode(supportedLangList: Array<String>): String {
        val selectedLangCode = AppPref.selectedTranslationLang

        return if (supportedLangList.any { it == selectedLangCode }) selectedLangCode
        else {
            defaultLanguage.also { AppPref.selectedTranslationLang = it }
        }
    }
}

enum class TranslationProviderType(
    val index: Int,
    val key: String,
    @StringRes val nameRes: Int,
    val nonTranslation: Boolean = false,
    val minSDKVersion: Int = Build.VERSION_CODES.BASE,
) {
    MicrosoftAzure(0, "microsoft_azure", R.string.translation_provider_microsoft_azure),
    GoogleMLKit(1, "google_ml_kit", R.string.translation_provider_google_ml_kit),
    MyMemory(3, "my_memory", R.string.translation_provider_my_memory),
    GoogleTranslateApp(
        10, "google_translate_app", R.string.translation_provider_google_translate_app,
        nonTranslation = true,
        minSDKVersion = Build.VERSION_CODES.M,
    ),
    BingTranslateApp(
        11, "Bing_translate_app", R.string.translation_provider_Bing_translate_app,
        nonTranslation = true,
    ),
    PapagoTranslateApp(
        12, "Papago_translate_app", R.string.translation_provider_Papago_translate_app,
        nonTranslation = true,
    ),
    YandexTranslateApp(
        13, "yandex_translate_app", R.string.translation_provider_yandex_translate_app,
        nonTranslation = true,
        minSDKVersion = Build.VERSION_CODES.M,
    ),
    OtherTranslateApp(
        14, "other_translate_app", R.string.translation_provider_other_translate_app,
        nonTranslation = true,
        minSDKVersion = Build.VERSION_CODES.M,
    ),

    OCROnly(20, "ocr_only", R.string.translation_provider_none, nonTranslation = true);

    companion object {
        fun fromKey(key: String): TranslationProviderType =
            values().firstOrNull { it.key == key } ?: Constants.DEFAULT_TRANSLATION_PROVIDER
    }
}

data class TranslationProvider(
    val key: String,
    val displayName: String,
    val nonTranslation: Boolean,
    val type: TranslationProviderType,
    val selected: Boolean,
) {
    companion object {
        fun fromType(
            context: Context, type: TranslationProviderType, selected: Boolean = false
        ): TranslationProvider =
            TranslationProvider(
                key = type.key,
                displayName = context.getString(type.nameRes),
                nonTranslation = type.nonTranslation,
                type = type,
                selected = selected,
            )
    }
}

data class TranslationLanguage(
    val code: String, /*val langCode: String,*/
    val displayName: String,
    val selected: Boolean
)

sealed class TranslationResult {
    data class TranslatedResult(val result: String, val type: TranslationProviderType) :
        TranslationResult()

    data class TranslationFailed(val error: Throwable) : TranslationResult()

    data class SourceLangNotSupport(val type: TranslationProviderType) : TranslationResult()
    object OCROnlyResult : TranslationResult()
    object OuterTranslatorLaunched : TranslationResult()
}
