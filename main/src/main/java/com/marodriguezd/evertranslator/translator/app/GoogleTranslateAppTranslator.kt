package com.marodriguezd.evertranslator.translator.app

import com.marodriguezd.evertranslator.translator.BaseAppTranslator
import com.marodriguezd.evertranslator.translator.TranslationProviderType
import com.marodriguezd.evertranslator.translator.utils.GoogleTranslateUtils
import com.marodriguezd.evertranslator.translator.utils.TranslatorUtils

object GoogleTranslateAppTranslator : BaseAppTranslator() {
    override val type: TranslationProviderType
        get() = TranslationProviderType.GoogleTranslateApp

    override val translatorUtils: TranslatorUtils
        get() = GoogleTranslateUtils
}
