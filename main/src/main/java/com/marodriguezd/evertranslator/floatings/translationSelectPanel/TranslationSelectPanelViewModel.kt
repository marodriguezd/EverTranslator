package com.marodriguezd.evertranslator.floatings.translationSelectPanel

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.floatings.base.FloatingViewModel
import com.marodriguezd.evertranslator.floatings.dialog.DialogView
import com.marodriguezd.evertranslator.floatings.dialog.showDialog
import com.marodriguezd.evertranslator.floatings.dialog.showErrorDialog
import com.marodriguezd.evertranslator.pref.AppPref
import com.marodriguezd.evertranslator.recognition.RecognitionLanguage
import com.marodriguezd.evertranslator.recognition.TextRecognitionProviderType
import com.marodriguezd.evertranslator.recognition.TextRecognizer
import com.marodriguezd.evertranslator.repo.OCRRepository
import com.marodriguezd.evertranslator.repo.TranslationRepository
import com.marodriguezd.evertranslator.translator.TranslationProvider
import com.marodriguezd.evertranslator.utils.LangCode
import com.marodriguezd.evertranslator.utils.Logger
import com.marodriguezd.evertranslator.utils.Utils

class TranslationSelectPanelViewModel(viewScope: CoroutineScope) :
    FloatingViewModel(viewScope) {

    private val _ocrLanguageList = MutableLiveData<Pair<List<OCRLangItem>, Boolean>>()
    val ocrLanguageList: LiveData<Pair<List<OCRLangItem>, Boolean>> = _ocrLanguageList

    private val _selectedTranslationProviderName = MutableLiveData<String>()
    val selectedTranslationProviderName: LiveData<String> = _selectedTranslationProviderName

    private val _displayTranslationProviders = MutableLiveData<List<TranslationProvider>>()
    val displayTranslateProviders: LiveData<List<TranslationProvider>> =
        _displayTranslationProviders

    private val _translationLangList = MutableLiveData<Pair<List<TranslateLangItem>, Boolean>>()
    val translationLangList: LiveData<Pair<List<TranslateLangItem>, Boolean>> = _translationLangList

    private val _displayTranslationHint = MutableLiveData<String?>()
    val displayTranslationHint: LiveData<String?> = _displayTranslationHint

    private val logger: Logger by lazy { Logger(TranslationSelectPanelViewModel::class) }
    private val context: Context by lazy { Utils.context }

    private val ocrRepo = OCRRepository()
    private val translationRepo = TranslationRepository()

    fun load() {
        viewScope.launch {
            loadOCRLanguageList(true)

            val selectedTranslationProvider =
                translationRepo.getSelectedProvider().first()
            _selectedTranslationProviderName.value = selectedTranslationProvider.displayName

            loadTranslationLanguageList(
                providerKey = selectedTranslationProvider.key,
                scrollToPosition = true,
            )
        }
    }

    private suspend fun loadOCRLanguageList(scrollToPosition: Boolean) {
        val favorites = withContext(Dispatchers.IO) { AppPref.favoriteOCRLang }
        val ocrLanguages = ocrRepo.getAllOCRLanguages().first()
        val list = ocrLanguages
            .map {
                OCRLangItem(
                    code = it.code,
                    displayName = it.displayName,
                    selected = it.selected,
                    showDownloadIcon = !it.downloaded,
                    unrecommended = it.unrecommended,
                    favorite = favorites.contains(it.code.value),
                    ocrLang = it,
                )
            }
        val favoriteList = list.filter { it.favorite }
        _ocrLanguageList.value = favoriteList + list to scrollToPosition
    }

    private suspend fun loadTranslationLanguageList(
        providerKey: String,
        scrollToPosition: Boolean,
    ) {
        val translationLanguages =
            translationRepo.getTranslationLanguageList(providerKey).first()

        if (translationLanguages.isEmpty()) {
            _displayTranslationHint.value = translationRepo.getTranslationHint(providerKey).first()
            _translationLangList.value = emptyList<TranslateLangItem>() to false
        } else {
            val selectedOCRLang = ocrRepo.selectedOCRLangFlow.first()

            if (translationLanguages.any {
                    it.code.firstPart() == selectedOCRLang.firstPart()
                }) {
                val favorites = AppPref.favoriteTranslationLang
                _displayTranslationHint.value = null
                val list = translationLanguages
                    .map {
                        TranslateLangItem(
                            code = it.code,
                            displayName = it.displayName,
                            selected = it.selected,
                            favorite = favorites.contains(it.code.value),
                        )
                    }
                val favoriteList = list.filter { it.favorite }
                _translationLangList.value = favoriteList + list to scrollToPosition
            } else {
                _displayTranslationHint.value =
                    context.getString(R.string.msg_translator_provider_does_not_support_the_ocr_lang)
                _translationLangList.value = emptyList<TranslateLangItem>() to scrollToPosition
            }
        }
    }

    fun onOCRLangSelected(langItem: OCRLangItem) {
        viewScope.launch {
            if (langItem.showDownloadIcon) {
                if (!downloadOCRModel(langItem)) {
                    return@launch
                }

                logger.debug("Download lang item success: $langItem")
            }

            ocrRepo.setSelectedOCRLanguage(langItem.code, langItem.recognizer)
            val ocrLangList = _ocrLanguageList.value ?: return@launch
            _ocrLanguageList.value = ocrLangList.first.map {
                when {
                    it.code == langItem.code && it.recognizer == langItem.recognizer ->
                        it.copy(selected = true, showDownloadIcon = false)

                    it.selected ->
                        it.copy(selected = false)

                    else -> it
                }
            } to true

            loadTranslationLanguageList(
                providerKey = translationRepo.selectedProviderTypeFlow.first().key,
                scrollToPosition = true,
            )
        }
    }

    fun onOCRLangLongClicked(langCode: LangCode) {
        viewScope.launch {
            val favorites = AppPref.favoriteOCRLang
            if (favorites.contains(langCode.value)) {
                favorites.remove(langCode.value)
            } else {
                favorites.add(langCode.value)
            }
            loadOCRLanguageList(false)
        }
    }

    private suspend fun downloadOCRModel(langItem: OCRLangItem): Boolean {
        val ocrLang = langItem.ocrLang
        val result = context.showDialog(
            title = "Download OCR model",
            message = "Do you want to download ${langItem.displayName} language model for OCR?",
            dialogType = DialogView.DialogType.CONFIRM_CANCEL,
            cancelByClickingOutside = true,
        )

        if (result) {
            when (val recognizer = ocrLang.recognizer) {
                TextRecognitionProviderType.Tesseract -> {
                    var cancelled = false
                    val dialog = DialogView(context).apply {
                        setTitle(context.getString(R.string.title_resources_downloading))
                        setMessage("${context.getString(R.string.msg_downloading_current_model, langItem.displayName)}\n0%")
                        setDownloadProgress(0)
                        setDialogType(DialogView.DialogType.CANCEL_ONLY)
                        setCancelByClickingOutside(false)
                        onButtonCancelClicked = {
                            cancelled = true
                            ocrRepo.cancelDownloadingTessData()
                        }
                        attachToScreen()
                    }

                    try {
                        if (ocrRepo.downloadTessData(ocrLang.innerCode) { downloaded, total ->
                                if (total > 0) {
                                    val progress = (downloaded * 100 / total).toInt()
                                    dialog.setMessageAndProgress(
                                        "${context.getString(R.string.msg_downloading_current_model, langItem.displayName)}\n$progress%",
                                        progress,
                                    )
                                } else {
                                    dialog.postIndeterminateDownloadProgress(
                                        context.getString(R.string.msg_downloading_current_model, langItem.displayName),
                                    )
                                }
                            }) {
                            dialog.detachFromScreen()
                            TextRecognizer.invalidSupportLanguages()
                            return true
                        } else if (!cancelled) {
                            dialog.detachFromScreen()
                            context.showErrorDialog("Download OCR model failed with unknown error")
                        }
                    } catch (e: Exception) {
                        dialog.detachFromScreen()
                        if (!cancelled) {
                            context.showErrorDialog("Download OCR model failed: ${e.message ?: e.localizedMessage}")
                        }
                    }
                }

                else -> {
                    logger.warn("The recognizer [$recognizer] does not implement the model downloader")
                }
            }
        }

        return false
    }

    fun onTranslationProviderClicked() {
        viewScope.launch {
            _displayTranslationProviders.value = translationRepo.getAllProviders().first() ?: emptyList()
        }
    }

    fun onTranslationProviderSelected(key: String) {
        viewScope.launch {
            val selectedProvider = translationRepo.setSelectedProvider(key).first()
            _selectedTranslationProviderName.value = selectedProvider.displayName
            loadTranslationLanguageList(
                providerKey = selectedProvider.key,
                scrollToPosition = true,
            )
        }
    }

    fun onTranslationLangChecked(langCode: LangCode) {
        viewScope.launch {
            translationRepo.setSelectedTranslationLang(langCode)
            val translationLangList = _translationLangList.value ?: return@launch
            _translationLangList.value = translationLangList.first.map {
                it.copy(selected = it.code == langCode)
            } to true
        }
    }

    fun onTranslationLangLongClicked(langCode: LangCode) {
        viewScope.launch {
            val favorites = AppPref.favoriteTranslationLang
            if (favorites.contains(langCode.value)) {
                favorites.remove(langCode.value)
            } else {
                favorites.add(langCode.value)
            }

            val selectedTranslationProvider =
                translationRepo.getSelectedProvider().first()

            loadTranslationLanguageList(
                providerKey = selectedTranslationProvider.key,
                scrollToPosition = false,
            )
        }
    }
}

sealed class LangItem(
    open val code: LangCode,
    open val displayName: String,
    open val selected: Boolean,
    open val showDownloadIcon: Boolean = false,
    open val unrecommended: Boolean = false,
    open val favorite: Boolean,
)

data class OCRLangItem(
    override val code: LangCode,
    override val displayName: String,
    override val selected: Boolean,
    override val showDownloadIcon: Boolean = false,
    override val unrecommended: Boolean = false,
    override val favorite: Boolean,
    val ocrLang: RecognitionLanguage,
) : LangItem(
    code = code,
    displayName = displayName,
    selected = selected,
    showDownloadIcon = showDownloadIcon,
    unrecommended = unrecommended,
    favorite = favorite,
) {
    val recognizer: TextRecognitionProviderType get() = ocrLang.recognizer
}

data class TranslateLangItem(
    override val code: LangCode,
    override val displayName: String,
    override val selected: Boolean,
    override val favorite: Boolean,
) : LangItem(
    code = code,
    displayName = displayName,
    selected = selected,
    favorite = favorite,
)
