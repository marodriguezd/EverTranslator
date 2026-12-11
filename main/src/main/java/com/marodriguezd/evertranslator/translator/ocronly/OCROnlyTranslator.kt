package com.marodriguezd.evertranslator.translator.ocronly

import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.translator.TranslationProviderType
import com.marodriguezd.evertranslator.translator.TranslationResult
import com.marodriguezd.evertranslator.translator.Translator

object OCROnlyTranslator : Translator {
    override val type: TranslationProviderType
        get() = TranslationProviderType.OCROnly

    override val translationHint: String
        get() = context.getString(R.string.msg_ocr_only_mode_hint)

    override suspend fun translate(text: String, sourceLangCode: String): TranslationResult =
        TranslationResult.OCROnlyResult
}
