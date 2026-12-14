package com.marodriguezd.evertranslator.translator.azure

import com.marodriguezd.evertranslator.config.AppConfig
import com.marodriguezd.evertranslator.utils.Logger
import com.marodriguezd.evertranslator.utils.Utils
import java.io.IOException

object MicrosoftAzureTranslatorAPI {
    private val logger: Logger by lazy { Logger(this::class) }

    private val apiService: MicrosoftAzureAPIService by lazy {
        Utils.retrofit.create(MicrosoftAzureAPIService::class.java)
    }

    @Throws(IllegalStateException::class, IOException::class)
    suspend fun translate(text: String, targetLang: String): String {
        val result = apiService.translate(
            subscriptionKey = AppConfig.microsoftTranslationKey,
            to = targetLang,
            request = TranslateRequest.single(text),
        )

        if (!result.isSuccessful) {
            throw IOException("Getting result failed: ${result.errorBody()?.toString()}")
        }
        val data = result.body() ?: error("Got null body: $result")
        logger.debug("Get translation result: $data")
        return data.firstOrNull()?.translations
            ?.firstOrNull()?.text
            ?: error("Got empty result")
    }
}
