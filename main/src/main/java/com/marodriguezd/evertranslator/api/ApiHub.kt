package com.marodriguezd.evertranslator.api

import retrofit2.Retrofit

object ApiHub {
    private val retrofit: Retrofit by lazy {
        // This Retrofit serves only the tessdata downloader; its base URL
        // is our own traineddata mirror (Decision 8).
        Retrofit.Builder()
            .baseUrl("https://github.com/marodriguezd/evertranslator-tessdata/blob/main/")
            .build()
    }

    val tessDataDownloader: TessDataDownloader by lazy {
        retrofit.create(TessDataDownloader::class.java)
    }
}
