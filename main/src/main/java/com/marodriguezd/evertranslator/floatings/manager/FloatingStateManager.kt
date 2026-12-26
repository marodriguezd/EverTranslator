package com.marodriguezd.evertranslator.floatings.manager

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import java.io.IOException
import kotlin.reflect.KClass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.floatings.base.FloatingView
import com.marodriguezd.evertranslator.floatings.dialog.showErrorDialog
import com.marodriguezd.evertranslator.floatings.main.MainBar
import com.marodriguezd.evertranslator.floatings.result.ResultView
import com.marodriguezd.evertranslator.floatings.screenCircling.ScreenCirclingView
import com.marodriguezd.evertranslator.log.EventLog
import com.marodriguezd.evertranslator.pages.setting.SettingManager
import com.marodriguezd.evertranslator.pref.AppPref
import com.marodriguezd.evertranslator.recognition.RecognitionResult
import com.marodriguezd.evertranslator.recognition.TextRecognitionProviderType
import com.marodriguezd.evertranslator.recognition.TextRecognizer
import com.marodriguezd.evertranslator.screenshot.ScreenExtractor
import com.marodriguezd.evertranslator.translator.azure.MicrosoftAzureTranslator
import com.marodriguezd.evertranslator.translator.TranslationProviderType
import com.marodriguezd.evertranslator.translator.TranslationResult
import com.marodriguezd.evertranslator.translator.Translator
import com.marodriguezd.evertranslator.utils.Constants
import com.marodriguezd.evertranslator.utils.LangCode
import com.marodriguezd.evertranslator.utils.Logger
import com.marodriguezd.evertranslator.utils.Utils
import com.marodriguezd.evertranslator.utils.setReusable

object FloatingStateManager {
    /**
     * Time given to the window manager to actually hide our own overlays before taking
     * a screenshot during continuous translation.
     */
    private const val HIDE_OVERLAY_DELAY_MS = 120L

    private val logger: Logger by lazy { Logger(FloatingStateManager::class) }
    private val context: Context by lazy { Utils.context }

    // Owned by this singleton: the single scope every state-machine
    // launch runs on; it lives for the process, like the manager itself.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val currentStateFlow = MutableStateFlow<State>(State.Idle)
    val currentState: State
        get() = currentStateFlow.value

    private val mainBar: MainBar by lazy { MainBar(context) }
    private val screenCirclingView: ScreenCirclingView by lazy {
        ScreenCirclingView(context).apply {
            onAreaSelected = { parent, selected ->
                this@FloatingStateManager.onAreaSelected(parent, selected)
            }
        }
    }
    private val resultView: ResultView by lazy {
        ResultView(context).apply {
            onUserDismiss = {
                this@FloatingStateManager.backToIdle()
            }
        }
    }

    val showingStateChangedFlow = MutableStateFlow(false)
    val isMainBarAttached: Boolean
        get() = mainBar.attached

    private var selectedOCRLang: LangCode = LangCode(Constants.DEFAULT_OCR_LANG)
    private val selectedOCRProvider: TextRecognitionProviderType get() = AppPref.selectedOCRProvider
    private var parentRect: Rect? = null
    private var selectedRect: Rect? = null
    private var croppedBitmap: Bitmap? = null

    /** Job running the continuous (subtitle) translation loop, if any. */
    private var continuousJob: Job? = null

    /** Last OCR text that was actually translated, used to skip redundant work. */
    private var lastRecognizedText: String? = null

    val isContinuousModeRunning: Boolean
        get() = continuousJob?.isActive == true

    fun showMainBar() {
        if (isMainBarAttached) return
        mainBar.attachToScreen()
        scope.launch {
            showingStateChangedFlow.emit(true)
        }
    }

    private fun hideMainBar() {
        if (!isMainBarAttached) return
        mainBar.detachFromScreen()
        scope.launch {
            showingStateChangedFlow.emit(false)
        }
    }

    private fun arrangeMainBarToTop() {
        mainBar.detachFromScreen()
        mainBar.attachToScreen()
    }

    fun detachAllViews() {
        backToIdle()
        scope.launch {
            hideMainBar()
            FloatingView.detachAllFloatingViews()
        }
    }

    fun startScreenCircling() = stateIn(State.Idle::class, State.ResultDisplaying::class) {
        if (!Translator.getTranslator().checkEnvironment()) {
            return@stateIn
        }

        logger.debug("startScreenCircling()")
        stopContinuousTranslation()
        resultView.backToIdle()
        if (!changeState(State.ScreenCircling)) return@stateIn
        EventLog.logStartAreaSelection()
        screenCirclingView.attachToScreen()
        arrangeMainBarToTop()
    }

    private fun onAreaSelected(parentRect: Rect, selectedRect: Rect) =
        stateIn(State.ScreenCircling::class, State.ScreenCircled::class) {
            logger.debug("onAreaSelected(), parentRect: $parentRect, selectedRect: $selectedRect, size: ${selectedRect.width()}x${selectedRect.height()}")
            if (currentState != State.ScreenCircled) {
                changeState(State.ScreenCircled)
            }
            this@FloatingStateManager.selectedRect = selectedRect
            this@FloatingStateManager.parentRect = parentRect
        }

    fun cancelScreenCircling() = stateIn(
        State.ScreenCircling::class,
        State.ScreenCircled::class,
        State.ResultDisplaying::class
    ) {
        logger.debug("cancelScreenCircling()")
        backToIdle()
    }

    fun startScreenCapturing(selectedOCRLang: LangCode) = stateIn(State.ScreenCircled::class) {
        if (!Translator.getTranslator().checkEnvironment()) {
            return@stateIn
        }

        this@FloatingStateManager.selectedOCRLang = selectedOCRLang
        val parent = parentRect ?: return@stateIn
        val selected = selectedRect ?: return@stateIn
        logger.debug("startScreenCapturing(), parentRect: $parent, selectedRect: $selected")
        if (!changeState(State.ScreenCapturing)) return@stateIn
        mainBar.detachFromScreen()
        screenCirclingView.detachFromScreen()

        delay(100L)

        // The user may have hidden the floating views (notification/quick tile) while we
        // were waiting for the overlays to disappear. Bail out instead of re-attaching
        // the main bar behind their back and capturing anyway.
        if (currentState != State.ScreenCapturing) {
            logger.debug("startScreenCapturing() aborted, state is $currentState")
            return@stateIn
        }

        try {
            EventLog.logStartCaptureScreen()
            val croppedBitmap =
                ScreenExtractor.extractBitmapFromScreen(parentRect = parent, cropRect = selected)
            this@FloatingStateManager.croppedBitmap = croppedBitmap
            EventLog.logCaptureScreenFinished()

            mainBar.attachToScreen()

            startRecognition(croppedBitmap, parent, selected)
        } catch (t: TimeoutCancellationException) {
            logger.debug(t = t)
            showError(context.getString(R.string.error_capture_screen_timeout))
            EventLog.logCaptureScreenFailed(t)
        } catch (t: CancellationException) {
            throw t
        } catch (t: Throwable) {
            logger.debug(t = t)
            showError(t.message ?: context.getString(R.string.error_unknown_error_capturing_screen))
            EventLog.logCaptureScreenFailed(t)
        }
    }

    private fun startRecognition(croppedBitmap: Bitmap, parent: Rect, selected: Rect) =
        stateIn(State.ScreenCapturing::class) {
            if (!changeState(State.TextRecognizing)) return@stateIn
            try {
                resultView.startRecognition()
                val recognizer = TextRecognizer.getRecognizer(selectedOCRProvider)
                EventLog.logStartOCR(recognizer.name)
                var result = withContext(Dispatchers.Default) {
                    recognizer.recognize(
                        TextRecognizer.getLanguage(selectedOCRLang, selectedOCRProvider)
                            ?: throw IllegalStateException(
                                "OCR language $selectedOCRLang is not available for " +
                                    "provider $selectedOCRProvider"
                            ),
                        croppedBitmap
                    )
                }
                logger.debug("On text recognized: $result")
                if (SettingManager.removeSpacesInCJK) {
                    val cjkLang = arrayOf("zh", "ja", "ko")
                    if (cjkLang.contains(selectedOCRLang.value.split("-").getOrNull(0))) {
                        result = result.copy(
                            result = result.result.replace(" ", "")
                        )
                    }
                    logger.debug("Remove CJK spaces: $result")
                }
                EventLog.logOCRFinished(recognizer.name)
                lastRecognizedText = result.result.normalizeForComparison()
                resultView.textRecognized(result, parent, selected, croppedBitmap)
                startTranslation(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val error =
                    if (e.message?.contains(Constants.errorInputImageIsTooSmall) == true) {
                        context.getString(R.string.error_selected_area_too_small)
                    } else
                        e.message
                            ?: context.getString(R.string.error_an_unknown_error_found_while_recognition_text)

                logger.warn(t = e)
                showError(error)
                EventLog.logOCRFailed(
                    TextRecognizer.getRecognizer(selectedOCRProvider).name, e
                )
            }
        }

    fun startTranslation(recognitionResult: RecognitionResult) =
        stateIn(State.TextRecognizing::class, State.ResultDisplaying::class) {
            try {
                changeState(State.TextTranslating)

                val translator = Translator.getTranslator()

                resultView.startTranslation(translator.type)

                EventLog.logStartTranslationText(
                    recognitionResult.result,
                    recognitionResult.langCode,
                    translator
                )

                val translationResult = translator
                    .translate(recognitionResult.result, recognitionResult.langCode)

                onTranslationResult(translator, recognitionResult, translationResult)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.warn(t = e)
                EventLog.logException(e)
                if (isContinuousModeRunning) {
                    changeState(State.ResultDisplaying)
                } else {
                    showError(e.message ?: "Unknown error found while translating")
                }
            }
        }

    private fun onTranslationResult(
        translator: Translator,
        recognitionResult: RecognitionResult,
        translationResult: TranslationResult
    ) {
        when (translationResult) {
            TranslationResult.OuterTranslatorLaunched -> {
                EventLog.logTranslationTextFinished(translator)
                backToIdle()
            }

            is TranslationResult.SourceLangNotSupport -> {
                EventLog.logTranslationSourceLangNotSupport(
                    translator, recognitionResult.langCode,
                )
                showResult(
                    Result.SourceLangNotSupport(
                        ocrText = recognitionResult.result,
                        boundingBoxes = recognitionResult.boundingBoxes,
                        providerType = translationResult.type,
                    )
                )
            }

            TranslationResult.OCROnlyResult -> {
                EventLog.logTranslationTextFinished(translator)
                showResult(
                    Result.OCROnly(
                        ocrText = recognitionResult.result,
                        boundingBoxes = recognitionResult.boundingBoxes,
                    )
                )
            }

            is TranslationResult.TranslatedResult -> {
                EventLog.logTranslationTextFinished(translator)
                showResult(
                    Result.Translated(
                        ocrText = recognitionResult.result,
                        boundingBoxes = recognitionResult.boundingBoxes,
                        translatedText = translationResult.result,
                        providerType = translationResult.type,
                    )
                )
            }

            is TranslationResult.TranslationFailed -> {
                EventLog.logTranslationTextFailed(translator)
                val error = translationResult.error

                if (error is MicrosoftAzureTranslator.Error) {
                    EventLog.logMicrosoftTranslationError(error)
                }

                if (isContinuousModeRunning) {
                    logger.warn("Continuous translation pass failed, retrying on next tick: ${error.message}", t = error)
                    changeState(State.ResultDisplaying)
                } else {
                    if (error is IOException) {
                        showError(context.getString(R.string.error_can_not_connect_to_translation_server))
                    } else {
                        EventLog.logException(error)
                        showError(
                            error.localizedMessage
                                ?: context.getString(R.string.error_unknown)
                        )
                    }
                }
            }
        }
    }

    private fun showResult(result: Result) =
        stateIn(State.TextTranslating::class) {
            logger.debug("showResult(), $result")
            changeState(State.ResultDisplaying)

            resultView.textTranslated(result)

            startContinuousTranslationIfNeeded()
        }

    /**
     * Subtitle mode: once a result is displayed, keep re-capturing the same area on an
     * interval and refresh the translation. If the recognized text has not changed since
     * the previous pass, nothing is re-translated so no extra CPU/network is consumed.
     */
    private fun startContinuousTranslationIfNeeded() {
        if (!SettingManager.enableContinuousTranslation) return
        if (isContinuousModeRunning) return

        val parent = parentRect ?: return
        val selected = selectedRect ?: return

        continuousJob = scope.launch {
            logger.debug("Continuous translation started")
            try {
                while (isActive) {
                    delay(SettingManager.continuousTranslationIntervalMs)

                    when (currentState) {
                        State.ResultDisplaying -> runContinuousPass(parent, selected)

                        // A pass is still being translated: wait for the next tick
                        // instead of killing the loop.
                        State.TextTranslating, State.TextRecognizing -> Unit

                        else -> {
                            logger.debug("Continuous translation stops, state is $currentState")
                            break
                        }
                    }
                }
            } catch (e: CancellationException) {
            } catch (e: Exception) {
                logger.warn(t = e)
            } finally {
                logger.debug("Continuous translation finished")
            }
        }
    }

    private suspend fun runContinuousPass(parent: Rect, selected: Rect) {
        val bitmap = captureForContinuousPass(parent, selected) ?: return
        val result = recognizeForContinuousPass(bitmap) ?: return

        val newText = result.result.normalizeForComparison()

        if (newText.isEmpty()) {
            logger.debug("Continuous pass: no text detected on screen")
            bitmap.setReusable()
            if (lastRecognizedText != null) {
                lastRecognizedText = null
                resultView.clearResult()
            }
            return
        }

        if (newText == lastRecognizedText) {
            // Nothing changed on screen: skip recognition display and translation entirely.
            logger.debug("Continuous pass skipped, text unchanged")
            bitmap.setReusable()
            return
        }

        lastRecognizedText = newText

        croppedBitmap?.setReusable()
        croppedBitmap = bitmap

        resultView.textRecognized(result, parent, selected, bitmap)
        startTranslation(result)
    }

    // The result panel and the main bar float ON TOP of the captured area. If they
    // stay visible the screenshot contains our own overlay and the OCR feeds on its
    // own output, producing garbage that compounds on every pass. Hide them first,
    // capture, and put them back whatever happens. Null on a transient capture
    // failure, which must not kill the loop.
    private suspend fun captureForContinuousPass(parent: Rect, selected: Rect): Bitmap? {
        resultView.setHiddenForCapture(true)
        mainBar.setHiddenForCapture(true)

        // Give the window manager a frame to actually remove them from the screen.
        delay(HIDE_OVERLAY_DELAY_MS)

        return try {
            ScreenExtractor.extractBitmapFromScreen(parentRect = parent, cropRect = selected)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn(t = e)
            null
        } finally {
            resultView.setHiddenForCapture(false)
            mainBar.setHiddenForCapture(false)
        }
    }

    // Null when recognition fails; the failed frame goes back to the reuse pool.
    private suspend fun recognizeForContinuousPass(bitmap: Bitmap): RecognitionResult? {
        return try {
            val recognizer = TextRecognizer.getRecognizer(selectedOCRProvider)
            var recognized = withContext(Dispatchers.Default) {
                recognizer.recognize(
                    TextRecognizer.getLanguage(selectedOCRLang, selectedOCRProvider)
                        ?: throw IllegalStateException(
                            "OCR language $selectedOCRLang is not available for " +
                                "provider $selectedOCRProvider"
                        ),
                    bitmap,
                )
            }
            if (SettingManager.removeSpacesInCJK) {
                val cjkLang = arrayOf("zh", "ja", "ko")
                if (cjkLang.contains(selectedOCRLang.value.split("-").getOrNull(0))) {
                    recognized = recognized.copy(result = recognized.result.replace(" ", ""))
                }
            }
            recognized
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn(t = e)
            bitmap.setReusable()
            null
        }
    }

    /**
     * Normalizes OCR output before comparing two passes: collapses whitespace so that
     * minor recognition jitter does not trigger a pointless re-translation.
     */
    private fun String.normalizeForComparison(): String =
        trim().replace(Regex("\\s+"), " ")

    private fun stopContinuousTranslation() {
        continuousJob?.cancel()
        continuousJob = null
        lastRecognizedText = null
    }

    private fun showError(error: String) {
        stopContinuousTranslation()
        scope.launch {
            changeState(State.ErrorDisplaying(error))
            logger.error(error)
            context.showErrorDialog(error)
            backToIdle()
        }
    }

    private fun backToIdle() =
        scope.launch {
            stopContinuousTranslation()
            if (currentState != State.Idle) changeState(State.Idle)
            croppedBitmap?.setReusable()
            // The screen-circling overlay must never outlive the circling states: if it
            // stays attached while the state machine is back in Idle, it keeps covering
            // the whole screen but its selection callbacks are rejected, leaving the app
            // stuck on the area-selection UI.
            screenCirclingView.detachFromScreen()
            resultView.backToIdle()
            showMainBar()
        }

    // Guards the state check in stateIn and every changeState call, so a
    // check-and-launch and a transition can never interleave: two rapid
    // requests for the same transition cannot both get through.
    private val stateLock = Any()

    private fun stateIn(
        vararg states: KClass<out State>,
        block: suspend CoroutineScope.() -> Unit
    ) {
        synchronized(stateLock) {
            if (states.contains(currentState::class)) {
                scope.launch { block.invoke(this) }
            } else logger.error(t = IllegalStateException("The state should be in ${states.toList()}, current is $currentState"))
        }
    }

    private fun changeState(newState: State): Boolean = synchronized(stateLock) {
        val allowedNextStates = when (currentState) {
            State.Idle -> arrayOf(State.ScreenCircling::class)
            State.ScreenCircling -> arrayOf(State.Idle::class, State.ScreenCircled::class)
            State.ScreenCircled -> arrayOf(State.Idle::class, State.ScreenCapturing::class)
            State.ScreenCapturing ->
                arrayOf(
                    State.Idle::class, State.TextRecognizing::class, State.ErrorDisplaying::class
                )

            State.TextRecognizing ->
                arrayOf(
                    State.Idle::class, State.TextTranslating::class, State.ErrorDisplaying::class
                )

            State.TextTranslating ->
                arrayOf(
                    State.ResultDisplaying::class, State.ErrorDisplaying::class, State.Idle::class
                )

            State.ResultDisplaying -> arrayOf(
                State.Idle::class,
                State.TextTranslating::class,
                State.ScreenCircling::class
            )
            is State.ErrorDisplaying -> arrayOf(State.Idle::class)
        }

        if (allowedNextStates.contains(newState::class)) {
            logger.debug("Change state $currentState > $newState")
            currentStateFlow.value = newState
            true
        } else {
            logger.error("Change state from $currentState to $newState is not allowed")
            false
        }
    }
}

sealed class State {
    override fun toString(): String {
        return this::class.simpleName ?: super.toString()
    }

    object Idle : State()
    object ScreenCircling : State()
    object ScreenCircled : State()
    object ScreenCapturing : State()
    object TextRecognizing : State()
    object TextTranslating : State()
    object ResultDisplaying : State()
    data class ErrorDisplaying(val error: String) : State()
}

sealed class Result(
    open val ocrText: String,
    open val boundingBoxes: List<Rect>,
) {
    data class Translated(
        override val ocrText: String,
        override val boundingBoxes: List<Rect>,
        val translatedText: String,
        val providerType: TranslationProviderType,
    ) : Result(ocrText, boundingBoxes)

    data class SourceLangNotSupport(
        override val ocrText: String,
        override val boundingBoxes: List<Rect>,
        val providerType: TranslationProviderType,
    ) : Result(ocrText, boundingBoxes)

    data class OCROnly(
        override val ocrText: String,
        override val boundingBoxes: List<Rect>,
    ) : Result(ocrText, boundingBoxes)
}
