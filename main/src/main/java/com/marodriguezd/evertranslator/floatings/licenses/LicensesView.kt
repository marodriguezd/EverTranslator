package com.marodriguezd.evertranslator.floatings.licenses

import android.content.Context
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.databinding.ViewLicensesBinding
import com.marodriguezd.evertranslator.floatings.dialog.DialogView
import com.marodriguezd.evertranslator.utils.getThemedLayoutInflater

/**
 * The fleet-standard "About · Licenses" screen: the FireMaples origin
 * attribution and the GPL-3.0 statement, followed by the full texts
 * bundled in assets/licenses (the GPL itself and the SIL Open Font
 * License of the two bundled fonts, Inter and Syne). Everything is
 * read from the APK's own assets, so the screen works fully offline.
 */
class LicensesView(context: Context) : DialogView(context) {
    private val binding = ViewLicensesBinding.inflate(context.getThemedLayoutInflater())

    init {
        setTitle(context.getString(R.string.title_licenses))
        setDialogType(DialogType.CONFIRM_ONLY)
        setCancelByClickingOutside(true)
        setContentView(binding.root)
    }

    override fun onAttachedToScreen() {
        super.onAttachedToScreen()
        binding.tvLicenses.text = buildLicensesText()
    }

    private fun buildLicensesText(): String {
        fun assetText(name: String) =
            context.assets.open("licenses/$name").bufferedReader().readText()

        return buildString {
            append(context.getString(R.string.licenses_origin))
            append("\n\n")
            append(assetText("GPL-3.0.txt"))
            append("\n\n")
            append(context.getString(R.string.licenses_fonts_title))
            append("\n\nInter\n\n")
            append(assetText("OFL-Inter.txt"))
            append("\n\nSyne\n\n")
            append(assetText("OFL-Syne.txt"))
        }
    }
}
