package com.marodriguezd.evertranslator.translator

import kotlinx.coroutines.CoroutineScope
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.translator.utils.TranslatorUtils
import com.marodriguezd.evertranslator.utils.LangCode
import com.marodriguezd.evertranslator.utils.Logger

abstract class BaseAppTranslator : Translator {
    protected val logger: Logger by lazy { Logger(this::class) }

    abstract val translatorUtils: TranslatorUtils

    override val translationHint: String
        get() = context.getString(
            R.string.msg_select_lang_in_translate_app,
            context.getString(type.nameRes)
        )

    override suspend fun checkEnvironment(
        coroutineScope: CoroutineScope
    ): Boolean = translatorUtils.checkIsInstalled()

    override suspend fun translate(text: String, sourceLangCode: LangCode): TranslationResult {
        translatorUtils.launchTranslator(text)
        return TranslationResult.OuterTranslatorLaunched
    }
}