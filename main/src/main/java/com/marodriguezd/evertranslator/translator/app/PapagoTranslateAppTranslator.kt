package com.marodriguezd.evertranslator.translator.app

import com.marodriguezd.evertranslator.translator.BaseAppTranslator
import com.marodriguezd.evertranslator.translator.TranslationProviderType
import com.marodriguezd.evertranslator.translator.utils.PapagoTranslateUtils
import com.marodriguezd.evertranslator.translator.utils.TranslatorUtils

object PapagoTranslateAppTranslator: BaseAppTranslator() {
    override val type: TranslationProviderType
        get() = TranslationProviderType.PapagoTranslateApp

    override val translatorUtils: TranslatorUtils
        get() = PapagoTranslateUtils
}
