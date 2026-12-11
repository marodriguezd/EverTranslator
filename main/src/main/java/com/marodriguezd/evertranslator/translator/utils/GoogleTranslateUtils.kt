package com.marodriguezd.evertranslator.translator.utils

import com.marodriguezd.evertranslator.translator.TranslationProviderType
import com.marodriguezd.evertranslator.utils.Constants

object GoogleTranslateUtils : TranslatorUtils() {
    override val packageName: String
        get() = Constants.PACKAGE_NAME_GOOGLE_TRANSLATE

    override val targetActivityName: String
        get() = Constants.TARGET_ACTIVITY_GOOGLE_TRANSLATE

    override val type: TranslationProviderType
        get() = TranslationProviderType.GoogleTranslateApp
}
