package com.marodriguezd.evertranslator.translator.utils

import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.floatings.dialog.DialogView
import com.marodriguezd.evertranslator.translator.TranslationProviderType

object OtherTranslateUtils : TranslatorUtils() {
    override val packageName: String
        get() = ""

    override val targetActivityName: String
        get() = ""

    override val type: TranslationProviderType
        get() = TranslationProviderType.OtherTranslateApp

    override fun checkIsInstalled(): Boolean {
        val intent = getLaunchIntent("")
        if (intent.resolveActivity(context.packageManager) != null) {
            return true
        }

        DialogView(context).apply {
            setTitle(context.getString(R.string.title_error))
            setMessage(
                context.getString(
                    R.string.error_no_translator_app_is_not_found
                )
            )
            setDialogType(DialogView.DialogType.CANCEL_ONLY)
        }.attachToScreen()

        return false
    }
}
