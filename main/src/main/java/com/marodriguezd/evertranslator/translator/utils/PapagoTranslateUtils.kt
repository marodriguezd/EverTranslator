package com.marodriguezd.evertranslator.translator.utils

import com.marodriguezd.evertranslator.translator.TranslationProviderType
import com.marodriguezd.evertranslator.utils.Constants

object PapagoTranslateUtils : TranslatorUtils() {
    override val packageName: String
        get() = Constants.PACKAGE_NAME_PAPAGO_TRANSLATE

    override val targetActivityName: String
        get() = Constants.TARGET_ACTIVITY_PAPAGO_TRANSLATE

    override val type: TranslationProviderType
        get() = TranslationProviderType.PapagoTranslateApp
}
