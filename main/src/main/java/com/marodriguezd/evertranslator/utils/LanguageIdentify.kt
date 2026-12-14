package com.marodriguezd.evertranslator.utils

import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentifier
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

object LanguageIdentify {
    private val client: LanguageIdentifier by lazy { LanguageIdentification.getClient() }

    suspend fun identifyLanguage(text: String): String? =
        suspendCancellableCoroutine { c ->
            client.identifyLanguage(text)
                .addOnSuccessListener {
                    if (!c.isActive) return@addOnSuccessListener
                    if (it.equals("und", ignoreCase = true)) {
                        c.resume(null)
                    } else {
                        c.resume(it)
                    }
                }
                .addOnFailureListener {
                    if (c.isActive) c.resumeWithException(it)
                }
        }
}
