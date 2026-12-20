package com.marodriguezd.evertranslator.pages.setting

import android.content.Context
import androidx.core.content.edit
import androidx.core.util.PatternsCompat
import androidx.preference.PreferenceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.marodriguezd.evertranslator.recognition.TextRecognizer
import com.marodriguezd.evertranslator.utils.Constants
import com.marodriguezd.evertranslator.utils.Logger
import com.marodriguezd.evertranslator.utils.SamsungSpenInsertedReceiver
import com.marodriguezd.evertranslator.utils.Utils

object SettingManager {
    // Owned by this singleton: lives for the process, like the preference
    // listener registered in init that launches on it.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private const val PREF_RESTORE_MAIN_BAR_POSITION = "pref_restore_main_bar_position"

    private const val PREF_ENABLE_FADING_OUT_WHILE_IDLE = "pref_enable_fading_out_while_idle"
    private const val PREF_FADE_OUT_AFTER_SECONDS = "pref_fade_out_after_seconds"
    private const val PREF_OPAQUE_PERCENTAGE = "pref_opaque_percentage"

    const val PREF_KEEP_MEDIA_PROJECTION_RESOURCES = "pref_keep_media_projection_resources"

    private const val PREF_ENABLE_UNRECOMMENDED_LANG_ITEMS = "pref_enable_unrecommended_lang_items"
    private const val PREF_TIMEOUT_FOR_CAPTURING_SCREEN = "pref_timeout_for_capturing_screen"
    private const val PREF_TEXT_BLOCK_JOINER = "pref_text_block_joiner"
    private const val PREF_REMOVE_END_DASH = "pref_remove_end_dash"
    private const val PREF_REMOVE_LINE_BREAKS_IN_BLOCK = "pref_remove_line_breaks_in_block"
    private const val PREF_REMOVE_SPACES_IN_CJK = "pref_remove_spaces_in_cjk"

    private const val PREF_AUTO_COPY_OCR_RESULT = "pref_auto_copy_ocr_result"
    private const val PREF_HIDE_RECOGNIZED_RESULT_AFTER_TRANSLATED =
        "pref_hide_recognized_result_after_translated"

    private const val PREF_ENABLE_CONTINUOUS_TRANSLATION = "pref_enable_continuous_translation"
    const val PREF_CONTINUOUS_TRANSLATION_INTERVAL =
        "pref_continuous_translation_interval"
    private const val PREF_TRANSLATION_ONLY_MODE = "pref_translation_only_mode"
    private const val PREF_TRANSLATION_TEXT_COLOR = "pref_translation_text_color"
    private const val PREF_TRANSLATION_TEXT_SIZE = "pref_translation_text_size"
    private const val PREF_TRANSLATION_PANEL_OPACITY = "pref_translation_panel_opacity"

    private const val PREF_SAVE_LAST_SELECTION_AREA = "pref_save_last_selection_area"
    private const val PREF_EXIT_APP_WHILE_SPEN_INSERTED = "pref_exit_app_while_spen_inserted"

    const val PREF_MYMEMORY_EMAIL = "pref_mymemory_email"

    private val DEFAULT_JOINER = TextBlockJoiner.Space

    private val context: Context by lazy { Utils.context }
    private val logger: Logger = Logger(SettingManager::class)

    private val preferences by lazy { PreferenceManager.getDefaultSharedPreferences(context) }

    val restoreMainBarPosition: Boolean
        get() = preferences.getBoolean(PREF_RESTORE_MAIN_BAR_POSITION, true)

    val enableFadingOutWhileIdle: Boolean
        get() = preferences.getBoolean(PREF_ENABLE_FADING_OUT_WHILE_IDLE, true)

    val timeoutToFadeOut: Long
        get() = preferences.getInt(PREF_FADE_OUT_AFTER_SECONDS, 5) * 1000L

    val opaquePercentageToFadeOut: Float
        get() = preferences.getInt(PREF_OPAQUE_PERCENTAGE, 60).toFloat() / 100f

    var keepMediaProjectionResources: Boolean
        get() = preferences.getBoolean(PREF_KEEP_MEDIA_PROJECTION_RESOURCES, false)
        set(value) {
            preferences.edit { putBoolean(PREF_KEEP_MEDIA_PROJECTION_RESOURCES, value) }
        }

    val enableUnrecommendedLangItems: Boolean
        get() = preferences.getBoolean(PREF_ENABLE_UNRECOMMENDED_LANG_ITEMS, false)

    val timeoutForCapturingScreen: Long
        get() = preferences.getInt(
            PREF_TIMEOUT_FOR_CAPTURING_SCREEN, Constants.TIMEOUT_EXTRACT_SCREEN
        ) * 1000L

    val textBlockJoiner: TextBlockJoiner
        get() =
            try {
                TextBlockJoiner.valueOf(
                    preferences.getString(PREF_TEXT_BLOCK_JOINER, DEFAULT_JOINER.name)
                        ?: DEFAULT_JOINER.name
                )
            } catch (e: Exception) {
                logger.warn(t = e)
                DEFAULT_JOINER
            }

    enum class TextBlockJoiner(val joiner: String) {
        LineBreaker("\n"),
        Space(" "),
        None(""),
    }

    val removeEndDash: Boolean
        get() = preferences.getBoolean(PREF_REMOVE_END_DASH, true)

    val removeLineBreakersInBlock: Boolean
        get() = preferences.getBoolean(PREF_REMOVE_LINE_BREAKS_IN_BLOCK, true)

    val removeSpacesInCJK: Boolean
        get() = preferences.getBoolean(PREF_REMOVE_SPACES_IN_CJK, false)

    val autoCopyOCRResult: Boolean
        get() = preferences.getBoolean(PREF_AUTO_COPY_OCR_RESULT, false)

    val hideRecognizedResultAfterTranslated: Boolean
        get() = preferences.getBoolean(PREF_HIDE_RECOGNIZED_RESULT_AFTER_TRANSLATED, false)

    /**
     * When enabled, the selected area is re-captured, re-recognized and re-translated
     * periodically (subtitle mode) instead of only once.
     */
    var enableContinuousTranslation: Boolean
        get() = preferences.getBoolean(PREF_ENABLE_CONTINUOUS_TRANSLATION, false)
        set(value) {
            preferences.edit { putBoolean(PREF_ENABLE_CONTINUOUS_TRANSLATION, value) }
        }

    /** Delay between two continuous-translation passes, in milliseconds. */
    val continuousTranslationIntervalMs: Long
        get() {
            val stored = preferences.getInt(PREF_CONTINUOUS_TRANSLATION_INTERVAL, 20)
            val deciSeconds = if (stored in 1..4) {
                val migrated = stored * 10
                preferences.edit { putInt(PREF_CONTINUOUS_TRANSLATION_INTERVAL, migrated) }
                migrated
            } else {
                stored
            }
            return deciSeconds.coerceIn(5, 300) * 100L
        }

    /**
     * Minimal overlay mode: only the translated text floats on screen, with no OCR block,
     * no icon bar and no dimmed background.
     */
    val translationOnlyMode: Boolean
        get() = preferences.getBoolean(PREF_TRANSLATION_ONLY_MODE, false)

    /**
     * Colour of the translated text. Always fully opaque: only the panel behind it is
     * translucent, so the text itself stays perfectly readable.
     */
    val translationTextColor: Int
        get() {
            val stored = preferences.getString(PREF_TRANSLATION_TEXT_COLOR, null)
                ?: DEFAULT_TRANSLATION_TEXT_COLOR
            val parsed = try {
                android.graphics.Color.parseColor(stored)
            } catch (e: Exception) {
                logger.warn(t = e)
                android.graphics.Color.parseColor(DEFAULT_TRANSLATION_TEXT_COLOR)
            }
            // Force full alpha regardless of what was stored.
            return parsed or 0xFF000000.toInt()
        }

    /** Font size of the translated text, in sp. */
    val translationTextSize: Float
        get() = preferences.getInt(PREF_TRANSLATION_TEXT_SIZE, 18).coerceIn(8, 48).toFloat()

    /** Opacity of the panel behind the translated text, 0 (invisible) to 100 (solid). */
    val translationPanelOpacity: Int
        get() = preferences.getInt(PREF_TRANSLATION_PANEL_OPACITY, 70).coerceIn(0, 100)

    private const val DEFAULT_TRANSLATION_TEXT_COLOR = "#FFFFFFFF"

    val saveLastSelectionArea: Boolean
        get() = preferences.getBoolean(PREF_SAVE_LAST_SELECTION_AREA, true)

    val exitAppWhileSPenInserted: Boolean
        get() = preferences.getBoolean(PREF_EXIT_APP_WHILE_SPEN_INSERTED, true)

    val myMemoryEmail: String?
        get() = preferences.getString(PREF_MYMEMORY_EMAIL, null)
            ?.takeIf {
                it.isNotEmpty() && PatternsCompat.EMAIL_ADDRESS.matcher(it).matches()
            }

    init {
        preferences.registerOnSharedPreferenceChangeListener { _, key ->
            when (key) {
                PREF_EXIT_APP_WHILE_SPEN_INSERTED -> {
                    scope.launch {
                        if (exitAppWhileSPenInserted) {
                            SamsungSpenInsertedReceiver.start()
                        } else {
                            SamsungSpenInsertedReceiver.stop()
                        }
                    }
                }

                PREF_ENABLE_UNRECOMMENDED_LANG_ITEMS -> {
                    TextRecognizer.invalidSupportLanguages()
                }
            }
        }
    }
}
