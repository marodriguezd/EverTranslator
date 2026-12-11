package com.marodriguezd.evertranslator.log

import kotlinx.coroutines.TimeoutCancellationException
import com.marodriguezd.evertranslator.config.AppConfig
import com.marodriguezd.evertranslator.pref.AppPref
import com.marodriguezd.evertranslator.translator.Translator
import com.marodriguezd.evertranslator.translator.azure.MicrosoftAzureTranslator
import com.marodriguezd.evertranslator.utils.Logger
import com.marodriguezd.evertranslator.utils.SignatureUtil
import com.marodriguezd.evertranslator.utils.Utils
import java.io.FileNotFoundException

/**
 * Local-only event logging.
 *
 * This used to forward events, exceptions and user properties to Firebase
 * Analytics / Crashlytics / Performance. EverTranslator ships with no ads
 * and no telemetry, so events are now written to Logcat only (and dropped
 * entirely in release builds via [com.marodriguezd.evertranslator.BuildConfig.DISABLE_LOGGING]).
 * Nothing leaves the device from this class.
 */
object EventLog {
    private val logger by lazy { Logger(EventLog::class) }
    private val context by lazy { Utils.context }

    fun logStartAreaSelection() = logger.debug("start_area_selection")

    fun logDragSelectionArea() = logger.debug("drag_selection_area")

    fun logResizeSelectionArea() = logger.debug("resize_selection_area")

    fun logClickTranslationStartButton() = logger.debug("click_translation_start_button")

    fun logShowOCRFilesNotFoundAlert() = logger.debug("show_ocr_files_not_found_alert")

    fun logStartDownloadOCRFile(fileName: String, site: String) =
        logger.debug("start_download_ocr_file: $fileName from $site")

    fun logOCRFileDownloadFinished() = logger.debug("ocr_file_download_finished")

    fun logOCRFileDownloadFailed(fileName: String, site: String, msg: String?) =
        logger.warn("ocr_file_download_failed: $fileName from $site, $msg")

    fun logStartCaptureScreen() {
        PerformanceTracer.startTracing(TRACE_CAPTURE_SCREENSHOT)
        logger.debug("start_capture_screen")
    }

    fun logCaptureScreenFinished() {
        PerformanceTracer.stopTracing(TRACE_CAPTURE_SCREENSHOT, true)
        logger.debug("capture_screen_finished")
    }

    fun logCaptureScreenFailed(e: Throwable) {
        val errorType = when {
            e is TimeoutCancellationException -> "timeout"
            e is UnsupportedOperationException -> "image_format_error"
            e is FileNotFoundException -> "io_exception"
            e.message?.contains("Buffer not large enough for pixels") == true ->
                "out_of_memory"
            else -> "unknown"
        }

        if (e !is TimeoutCancellationException) {
            logException(Exception("Capture screen failed", e))
        }

        PerformanceTracer.putAttr(TRACE_CAPTURE_SCREENSHOT, "error_type", errorType)
        PerformanceTracer.stopTracing(TRACE_CAPTURE_SCREENSHOT, false)
        logger.warn("capture_screen_failed: $errorType, ${e.message}")
    }

    fun logStartOCRInitializing(engine: String) {
        PerformanceTracer.startTracing(TRACE_OCR_INITIALIZE)
        logger.debug("start_ocr_initializing: $engine")
    }

    fun logOCRInitialized(engine: String) {
        PerformanceTracer.stopTracing(TRACE_OCR_INITIALIZE)
        logger.debug("ocr_initialized: $engine")
    }

    fun logStartOCR(engine: String) {
        PerformanceTracer.startTracing(TRACE_OCR_PROCESS)
        logger.debug("start_ocr: $engine")
    }

    fun logOCRFallback(from: String, to: String) =
        logger.debug("ocr_fallback: $from -> $to")

    fun logOCRFailed(engine: String, throwable: Throwable) {
        PerformanceTracer.stopTracing(TRACE_OCR_PROCESS)
        logger.warn("ocr_failed: $engine", throwable)
        logException(throwable)
    }

    fun logOCRFinished(engine: String) {
        PerformanceTracer.stopTracing(TRACE_OCR_PROCESS)
        logger.debug("ocr_finished: $engine")
    }

    fun logStartTranslationText(
        text: String,
        fromLang: String,
        translator: Translator
    ) {
        PerformanceTracer.startTracing(TRACE_TRANSLATE_TEXT)
        PerformanceTracer.putAttr(TRACE_TRANSLATE_TEXT, "service_name", translator.type.name)
        logger.debug(
            "start_translation_text: ${text.length} chars, $fromLang -> " +
                "${AppPref.selectedTranslationLang}, via ${translator.type.name}"
        )
    }

    fun logTranslationTextFinished(translator: Translator) {
        PerformanceTracer.stopTracing(TRACE_TRANSLATE_TEXT, true)
        logger.debug("translation_text_finished: ${translator.type.name}")
    }

    fun logTranslationSourceLangNotSupport(translator: Translator, fromLang: String) {
        PerformanceTracer.stopTracing(TRACE_TRANSLATE_TEXT, false)
        logger.debug("translation_source_lang_not_support: ${translator.type.name}, $fromLang")
    }

    fun logTranslationTextFailed(translator: Translator) {
        PerformanceTracer.stopTracing(TRACE_TRANSLATE_TEXT, false)
        logger.debug("translation_text_failed: ${translator.type.name}")
    }

    fun logMicrosoftTranslationError(error: MicrosoftAzureTranslator.Error) {
        when (error.type) {
            MicrosoftAzureTranslator.ErrorType.OutOfQuota -> {
                logger.warn(
                    "microsoft_translation_out_of_quota, group: " +
                        AppConfig.microsoftTranslationKeyGroupId
                )
            }
        }
    }

    fun logShow3rdPartyTranslator(name: String) =
        logger.debug("show_3rd_party_translator: $name")

    fun logShow3rdPartyTranslatorFailed(name: String, info: String?, e: Throwable) {
        logException(
            IllegalStateException(
                "$name not found or version is too old, info: $info",
                e
            )
        )
        logger.warn("show_3rd_party_translator_failed: $name")
    }

    fun logException(t: Throwable) {
        logger.error("exception", t)
    }

    fun validateSignature() {
        try {
            val sha = SignatureUtil.getCurrentSignatureSHA(context)
            val result = SignatureUtil.validateSignature(context)
            logger.debug("Signature_SHA: $sha, is_correct: $result, package: ${context.packageName}")
        } catch (e: Throwable) {
            logger.warn("ValidateSignatureFailed", e)
        }
    }
}
