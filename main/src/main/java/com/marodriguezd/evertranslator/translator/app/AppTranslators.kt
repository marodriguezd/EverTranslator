package com.marodriguezd.evertranslator.translator.app

import com.marodriguezd.evertranslator.translator.BaseAppTranslator
import com.marodriguezd.evertranslator.translator.TranslationProviderType
import com.marodriguezd.evertranslator.translator.Translator
import com.marodriguezd.evertranslator.translator.utils.DataTranslatorUtils
import com.marodriguezd.evertranslator.translator.utils.OtherTranslateUtils
import com.marodriguezd.evertranslator.translator.utils.TranslatorUtils
import com.marodriguezd.evertranslator.utils.Constants

/**
 * The single registry of the external translator apps. Each app is one row
 * of data — provider type, package and target activity — and both the
 * [Translator] and its [TranslatorUtils] are built from that same row, so
 * the two can never disagree about which provider they represent.
 */
object AppTranslators {
    private val utilsByType: Map<TranslationProviderType, TranslatorUtils> = listOf(
        DataTranslatorUtils(
            type = TranslationProviderType.GoogleTranslateApp,
            packageName = Constants.PACKAGE_NAME_GOOGLE_TRANSLATE,
            targetActivityName = Constants.TARGET_ACTIVITY_GOOGLE_TRANSLATE
        ),
        DataTranslatorUtils(
            type = TranslationProviderType.BingTranslateApp,
            packageName = Constants.PACKAGE_NAME_BING_TRANSLATE,
            targetActivityName = Constants.TARGET_ACTIVITY_BING_TRANSLATE
        ),
        DataTranslatorUtils(
            type = TranslationProviderType.PapagoTranslateApp,
            packageName = Constants.PACKAGE_NAME_PAPAGO_TRANSLATE,
            targetActivityName = Constants.TARGET_ACTIVITY_PAPAGO_TRANSLATE
        ),
        DataTranslatorUtils(
            type = TranslationProviderType.YandexTranslateApp,
            packageName = Constants.PACKAGE_NAME_YANDEX_TRANSLATE,
            targetActivityName = Constants.TARGET_ACTIVITY_YANDEX_TRANSLATE
        ),
        // "Other" has no package of its own and overrides the installed
        // check, so it keeps its dedicated implementation as its row.
        OtherTranslateUtils
    ).associateBy { it.type }

    private val translatorsByType: Map<TranslationProviderType, Translator> =
        utilsByType.mapValues { (type, utils) -> AppTranslator(type, utils) }

    fun translatorFor(type: TranslationProviderType): Translator = translatorsByType[type]
        ?: error("No external translator app registered for $type")

    fun utilsFor(type: TranslationProviderType): TranslatorUtils = utilsByType[type]
        ?: error("No external translator app registered for $type")
}

private class AppTranslator(
    override val type: TranslationProviderType,
    override val translatorUtils: TranslatorUtils
) : BaseAppTranslator()
