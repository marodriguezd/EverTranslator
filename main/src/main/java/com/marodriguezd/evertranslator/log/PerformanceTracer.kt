package com.marodriguezd.evertranslator.log

import com.marodriguezd.evertranslator.utils.Logger

const val TRACE_CAPTURE_SCREENSHOT = "capture_screenshot"

const val TRACE_OCR_INITIALIZE = "ocr_initialize"

const val TRACE_OCR_PROCESS = "ocr_process"

const val TRACE_TRANSLATE_TEXT = "translate_text"

const val ATTR_SUCCESS = "success"
const val ATTR_MISSING_STOP = "missing_stop"

/**
 * Local-only performance tracing.
 *
 * This used to create Firebase Performance traces. It now only measures
 * elapsed time on-device and writes it to Logcat; nothing is uploaded.
 */
object PerformanceTracer {
    private val logger by lazy { Logger(PerformanceTracer::class) }

    private data class LocalTrace(
        val startMillis: Long = System.currentTimeMillis(),
        val attrs: MutableMap<String, String> = mutableMapOf(),
        val metrics: MutableMap<String, Long> = mutableMapOf(),
    )

    private val traceMap = mutableMapOf<String, LocalTrace>()

    fun startTracing(key: String): Unit = synchronized(this) {
        if (isTracing(key)) {
            logger.warn("Tracing key [$key] exist when starting a new tracing, force stop previous")
            putAttr(key, ATTR_MISSING_STOP, "true")
            stopTracing(key)
        }

        logger.info("Start tracing for key [$key]")
        traceMap[key] = LocalTrace()
    }

    fun putAttr(key: String, attr: String, value: String): Unit = synchronized(this) {
        getTrace(key)?.also {
            logger.debug("Put attr [$attr] for tracing [$key]")
            it.attrs[attr] = value
        }
    }

    fun putMetric(key: String, attr: String, value: Long): Unit = synchronized(this) {
        getTrace(key)?.also {
            logger.debug("Put metric [$attr] for tracing [$key]")
            it.metrics[attr] = value
        }
    }

    fun increaseMetric(key: String, attr: String, value: Long): Unit = synchronized(this) {
        getTrace(key)?.also {
            logger.debug("Increase metric [$attr] for tracing [$key] with $value")
            it.metrics[attr] = (it.metrics[attr] ?: 0L) + value
        }
    }

    fun stopTracing(key: String, isSuccess: Boolean? = null): Unit = synchronized(this) {
        getTrace(key)?.also {
            isSuccess?.also { success ->
                logger.debug("Set tracing ${if (success) "SUCCESS" else "FAILED"} for [$key]")
                it.attrs[ATTR_SUCCESS] = success.toString()
            }

            val elapsed = System.currentTimeMillis() - it.startMillis
            logger.info("Stop tracing for key [$key], elapsed ${elapsed}ms, attrs: ${it.attrs}, metrics: ${it.metrics}")
            traceMap.remove(key)
        }
    }

    private fun isTracing(key: String): Boolean = traceMap.containsKey(key)

    private fun getTrace(key: String): LocalTrace? = traceMap[key]
}
