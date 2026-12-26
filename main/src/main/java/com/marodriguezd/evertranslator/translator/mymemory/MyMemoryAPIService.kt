package com.marodriguezd.evertranslator.translator.mymemory

import androidx.annotation.Keep
import com.squareup.moshi.Json
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

internal interface MyMemoryAPIService {
    @GET("https://api.mymemory.translated.net/get")
    suspend fun translate(
        @Query("langpair") langPair: String,
        @Query("de") email: String? = null,
        @Query("q") text: String,
    ): Response<TranslateResponse>
}

@Keep
internal data class TranslateResponse(
    @Json(name = "responseData")
    val responseData: ResponseData,
    @Json(name = "quotaFinished")
    val quotaFinished: Boolean?,
    @Json(name = "mtLangSupported")
    val mtLangSupported: Any?,
    @Json(name = "responseDetails")
    val responseDetails: String,
    @Json(name = "responseStatus")
    val responseStatus: Any?, // this field can be a number or string
    @Json(name = "responderId")
    val responderId: Any?,
    @Json(name = "exceptionCode")
    val exceptionCode: Any?,
) {
    fun isSuccess(): Boolean = responseStatus.toString().toDoubleOrNull() == 200.0
}

@Keep
internal data class ResponseData(
    @Json(name = "translatedText")
    val translatedText: String,
    @Json(name = "match")
    val match: Float?,
)
