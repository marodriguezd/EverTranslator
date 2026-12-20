package com.marodriguezd.evertranslator.pref

import android.graphics.PixelFormat
import android.graphics.Point
import android.graphics.Rect
import com.chibatching.kotpref.Kotpref
import com.chibatching.kotpref.KotprefModel
import com.chibatching.kotpref.gsonpref.gson
import com.chibatching.kotpref.gsonpref.gsonNullablePref
import com.chibatching.kotpref.gsonpref.gsonPref
import com.google.gson.Gson
import com.marodriguezd.evertranslator.recognition.TextRecognitionProviderType
import com.marodriguezd.evertranslator.utils.Constants
import com.marodriguezd.evertranslator.utils.LangCode

object AppPref : KotprefModel() {
    init {
        Kotpref.gson = Gson()
    }

    private var selectedOCRProviderKey by stringPref(
        default = Constants.DEFAULT_OCR_PROVIDER.key
    )
    var selectedOCRProvider: TextRecognitionProviderType
        get() = TextRecognitionProviderType.values()
            .firstOrNull { it.key == selectedOCRProviderKey } ?: Constants.DEFAULT_OCR_PROVIDER
        set(value) {
            selectedOCRProviderKey = value.key
        }
    var selectedOCRLang by stringPref(default = Constants.DEFAULT_OCR_LANG)

    var selectedTranslationProvider by stringPref(
        default = Constants.DEFAULT_TRANSLATION_PROVIDER.key
    )
    var selectedTranslationLang by stringPref(default = Constants.DEFAULT_TRANSLATION_LANG)

    // The language selections as domain codes. The stringPref properties
    // above remain the raw storage — their stored texts are unchanged —
    // and the repositories observe them; everything else uses these.
    var selectedOCRLangCode: LangCode
        get() = LangCode(selectedOCRLang)
        set(value) {
            selectedOCRLang = value.value
        }
    var selectedTranslationLangCode: LangCode
        get() = LangCode(selectedTranslationLang)
        set(value) {
            selectedTranslationLang = value.value
        }

    var lastSelectionArea: Rect? by gsonNullablePref()

    var lastVersionHistoryShownVersion: String? by nullableStringPref(default = null)
    var lastReadmeShownVersion: String? by nullableStringPref(default = null)

    var lastMainBarPosition: Point by gsonPref(default = Point(0, 0))

    var imageReaderFormat: Int by intPref(default = PixelFormat.RGBA_8888)

    var resultWindowFontSize: Float by floatPref(default = Constants.DEFAULT_RESULT_WINDOW_FONT_SIZE)

    var lastTextInfoSearchPage: Int by intPref(default = Constants.DEFAULT_TEXT_INFO_SEARCH_PAGE.id)

    val favoriteOCRLang: MutableSet<String> by stringSetPref(default = mutableSetOf("en"))
    val favoriteTranslationLang: MutableSet<String> by stringSetPref(default = mutableSetOf("en"))

    var displaySelectedTextOnResultWindow: Boolean by booleanPref(default = false)

    var lastDeviceInfo: String by stringPref()
}
