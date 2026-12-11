package com.marodriguezd.evertranslator.translator.app

import com.marodriguezd.evertranslator.translator.BaseAppTranslator
import com.marodriguezd.evertranslator.translator.TranslationProviderType
import com.marodriguezd.evertranslator.translator.utils.OtherTranslateUtils
import com.marodriguezd.evertranslator.translator.utils.TranslatorUtils

object OtherTranslateAppTranslator : BaseAppTranslator() {
    override val type: TranslationProviderType
        get() = TranslationProviderType.OtherTranslateApp

    override val translatorUtils: TranslatorUtils
        get() = OtherTranslateUtils
}
