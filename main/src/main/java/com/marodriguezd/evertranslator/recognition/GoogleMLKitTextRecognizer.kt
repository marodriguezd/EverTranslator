package com.marodriguezd.evertranslator.recognition

import android.content.Context
import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text.TextBlock
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.log.EventLog
import com.marodriguezd.evertranslator.pages.setting.SettingManager
import com.marodriguezd.evertranslator.utils.LangCode
import com.marodriguezd.evertranslator.utils.Utils
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class GoogleMLKitTextRecognizer : TextRecognizer {
    companion object {
        private val devanagariLangCodes = arrayOf("hi", "mr", "ne", "sa")

        fun getSupportedLanguageList(context: Context): List<RecognitionLanguage> {
            val res = context.resources
            val langCodes = res.getStringArray(R.array.lang_ocr_google_mlkit_code_bcp_47)
            val langNames = res.getStringArray(R.array.lang_ocr_google_mlkit_name)

            val result = mutableListOf<RecognitionLanguage>()
            langNames.forEachIndexed { i, name ->
                if (name.startsWith("old ", ignoreCase = true) ||
                    name.startsWith("middle ", ignoreCase = true)
                ) return@forEachIndexed

                val code = langCodes[i]
                val item = RecognitionLanguage(
                    code = LangCode(code),
                    displayName = name,
                    selected = false,
                    downloaded = true,
                    recognizer = TextRecognitionProviderType.GoogleMLKit,
                    innerCode = code,
                )
                result.add(item)
                if (code == "ja" || code.startsWith("zh")) {
                    val itemRTL = item.copy(
                        code = LangCode(item.code.value + ":RTL"),
                        displayName = item.displayName + "(RTL)",
                    )
                    result.add(itemRTL)
                }
            }

            return result
                .distinctBy { it.displayName }
                .sortedBy { it.displayName }
        }

        // Clients are shared by every instance (getRecognizer creates a new
        // instance per recognition pass): creation is atomic under the lock
        // so no duplicate client is ever created and orphaned, and all of
        // them are closed together when the floating service is destroyed.
        private val recognizerLock = Any()
        private val recognizerMap =
            mutableMapOf<ScriptType, com.google.mlkit.vision.text.TextRecognizer>()

        private fun getOrCreateRecognizer(
            script: ScriptType
        ): com.google.mlkit.vision.text.TextRecognizer = synchronized(recognizerLock) {
            recognizerMap.getOrPut(script) {
                val providerName = TextRecognitionProviderType.GoogleMLKit.name
                EventLog.logStartOCRInitializing(providerName)

                val options = when (script) {
                    ScriptType.Chinese -> ChineseTextRecognizerOptions.Builder().build()
                    ScriptType.Devanagari -> DevanagariTextRecognizerOptions.Builder().build()
                    ScriptType.Japanese -> JapaneseTextRecognizerOptions.Builder().build()
                    ScriptType.Korean -> KoreanTextRecognizerOptions.Builder().build()
                    ScriptType.Latin -> TextRecognizerOptions.DEFAULT_OPTIONS
                }

                TextRecognition.getClient(options).also {
                    EventLog.logOCRInitialized(providerName)
                }
            }
        }

        fun closeRecognizers() {
            synchronized(recognizerLock) {
                recognizerMap.values.forEach { it.close() }
                recognizerMap.clear()
            }
        }
    }

    private val context: Context by lazy { Utils.context }

    override val type: TextRecognitionProviderType
        get() = TextRecognitionProviderType.GoogleMLKit

    override val name: String
        get() = type.name

    override suspend fun recognize(lang: RecognitionLanguage, bitmap: Bitmap): RecognitionResult {
        val langInfo = lang.code.value.split(":")
        val targetLang = langInfo[0]
        val rtl = langInfo.getOrNull(1) == "RTL"
        return doRecognize(bitmap, targetLang, rtl)
    }

    private suspend fun doRecognize(bitmap: Bitmap, lang: String, rtl: Boolean): RecognitionResult =
        suspendCancellableCoroutine {
            val script = getScriptType(lang)

            val recognizer = getOrCreateRecognizer(script)

            val image = InputImage.fromBitmap(bitmap, 0)

            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (!it.isActive) return@addOnSuccessListener
                    val joiner = SettingManager.textBlockJoiner.joiner
                    val text = result.textBlocks
                        .joinToString(separator = joiner) {
                            it.getText(rtl)
                                .let { text ->
                                    if (SettingManager.removeEndDash) {
                                        text.replace("-\n", "")
                                            .replace("-$".toRegex(), "")
                                    } else text
                                }
                                .let { text ->
                                    if (SettingManager.removeLineBreakersInBlock) {
                                        text.replace("\n ", " ")
                                            .replace("\n", " ")
                                    } else text
                                }
                        }

                    it.resume(
                        RecognitionResult(
                            langCode = LangCode(lang.toISO639()),
                            result = text,
                            boundingBoxes = result.textBlocks.mapNotNull { it.boundingBox }),
                    )
                }
                .addOnFailureListener { e ->
                    if (it.isActive) it.resumeWithException(e)
                }
        }

    private fun TextBlock.getText(rtl: Boolean): String {
        return if (rtl) {
            lines.joinToString(separator = "\n") { line ->
                line.text.reversed()
            }
        } else {
            this.text
        }
    }

    override suspend fun parseToDisplayLangCode(langCode: LangCode): LangCode =
        LangCode(langCode.value.toISO639())

    private fun getScriptType(lang: String): ScriptType =
        when {
            ScriptType.Japanese.isJapanese(lang) -> ScriptType.Japanese
            ScriptType.Korean.isKorean(lang) -> ScriptType.Korean
            ScriptType.Chinese.isChinese(lang) -> ScriptType.Chinese
            ScriptType.Devanagari.isDevanagari(lang) -> ScriptType.Devanagari
            else -> ScriptType.Latin
        }

    private sealed class ScriptType {
        object Latin : ScriptType()
        object Chinese : ScriptType() {
            fun isChinese(lang: String): Boolean = lang.startsWith("zh")
        }

        object Devanagari : ScriptType() {
            fun isDevanagari(lang: String): Boolean = devanagariLangCodes.contains(lang)
        }

        object Japanese : ScriptType() {
            fun isJapanese(lang: String): Boolean = lang == "ja"
        }

        object Korean : ScriptType() {
            fun isKorean(lang: String): Boolean = lang == "ko"
        }
    }

    private fun String.toISO639(): String = split("-")[0]
}
