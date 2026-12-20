package com.marodriguezd.evertranslator.utils

/**
 * A language code as used across the app (OCR selection, translation
 * selection, provider language lists): the raw text is exactly what
 * preferences, provider APIs and resource arrays carry — this type only
 * stops it being mixed up with any other string. Provider-internal codes
 * (RecognitionLanguage.innerCode, Tesseract file names) stay raw strings.
 */
@JvmInline
value class LangCode(val value: String) {
    /** The primary subtag: everything before the first ':' or '-'. */
    fun firstPart(): String = value.split(":")[0].split("-")[0]

    override fun toString(): String = value
}
