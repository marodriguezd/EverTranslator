package com.marodriguezd.evertranslator.translator.app

import com.marodriguezd.evertranslator.translator.BaseAppTranslator
import com.marodriguezd.evertranslator.translator.TranslationProviderType
import com.marodriguezd.evertranslator.translator.utils.TranslatorUtils
import com.marodriguezd.evertranslator.translator.utils.YandexTranslateUtils

object YandexTranslateAppTranslator : BaseAppTranslator() {
    override val type: TranslationProviderType
        get() = TranslationProviderType.BingTranslateApp

    override val translatorUtils: TranslatorUtils
        get() = YandexTranslateUtils
}
