package com.marodriguezd.evertranslator.translator.app

import com.marodriguezd.evertranslator.translator.BaseAppTranslator
import com.marodriguezd.evertranslator.translator.TranslationProviderType
import com.marodriguezd.evertranslator.translator.utils.BingTranslateUtils
import com.marodriguezd.evertranslator.translator.utils.TranslatorUtils

object BingTranslateAppTranslator : BaseAppTranslator() {
    override val type: TranslationProviderType
        get() = TranslationProviderType.BingTranslateApp

    override val translatorUtils: TranslatorUtils
        get() = BingTranslateUtils
}
