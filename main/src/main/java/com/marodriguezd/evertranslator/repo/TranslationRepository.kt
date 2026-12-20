package com.marodriguezd.evertranslator.repo

import android.content.Context
import android.os.Build
import androidx.lifecycle.asFlow
import com.chibatching.kotpref.livedata.asLiveData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import com.marodriguezd.evertranslator.pref.AppPref
import com.marodriguezd.evertranslator.translator.TranslationLanguage
import com.marodriguezd.evertranslator.translator.TranslationProvider
import com.marodriguezd.evertranslator.translator.TranslationProviderType
import com.marodriguezd.evertranslator.translator.Translator
import com.marodriguezd.evertranslator.utils.LangCode
import com.marodriguezd.evertranslator.utils.Utils

class TranslationRepository {
    private val context: Context by lazy { Utils.context }

    val selectedProviderTypeFlow: Flow<TranslationProviderType>
        get() = AppPref.asLiveData(AppPref::selectedTranslationProvider).asFlow()
            .map { TranslationProviderType.fromKey(it) }
            .flowOn(Dispatchers.Default)
    val selectedTranslationLangFlow: Flow<LangCode>
        get() = AppPref.asLiveData(AppPref::selectedTranslationLang).asFlow()
            .map { LangCode(it) }
            .flowOn(Dispatchers.Default)

    fun getAllProviders(): Flow<List<TranslationProvider>> = flow {
        val selected = AppPref.selectedTranslationProvider

        val result = TranslationProviderType.values()
            .filter { it.minSDKVersion <= Build.VERSION.SDK_INT }
            .sortedBy { it.index }
            .map {
                TranslationProvider.fromType(
                    context = context,
                    type = it,
                    selected = it.key == selected
                )
            }

        emit(result)
    }.flowOn(Dispatchers.Default)

    fun getSelectedProvider(): Flow<TranslationProvider> = flow {
        val type = TranslationProviderType.fromKey(AppPref.selectedTranslationProvider)

        emit(TranslationProvider.fromType(context, type, true))
    }.flowOn(Dispatchers.Default)

    fun setSelectedProvider(key: String): Flow<TranslationProvider> = flow {
        val type = TranslationProviderType.fromKey(key)
        AppPref.selectedTranslationProvider = type.key

        emit(TranslationProvider.fromType(context, type, true))
    }.flowOn(Dispatchers.Default)

    fun getTranslationLanguageList(providerKey: String): Flow<List<TranslationLanguage>> = flow {
        val type = TranslationProviderType.fromKey(providerKey)
        emit(Translator.getTranslator(type).supportedLanguages())
    }.flowOn(Dispatchers.Default)

    suspend fun setSelectedTranslationLang(langCode: LangCode) {
        withContext(Dispatchers.Default) {
            AppPref.selectedTranslationLangCode = langCode
        }
    }

    fun getTranslationHint(providerKey: String): Flow<String?> = flow {
        val type = TranslationProviderType.fromKey(providerKey)
        emit(Translator.getTranslator(type).translationHint)
    }.flowOn(Dispatchers.Default)
}


