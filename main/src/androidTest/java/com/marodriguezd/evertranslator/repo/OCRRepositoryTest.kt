package com.marodriguezd.evertranslator.repo

import junit.framework.TestCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.marodriguezd.evertranslator.pref.AppPref
import com.marodriguezd.evertranslator.recognition.TextRecognitionProviderType
import com.marodriguezd.evertranslator.utils.LangCode

class OCRRepositoryTest : TestCase() {

    private val repo = OCRRepository()

    public override fun setUp() {
        super.setUp()
    }

    fun testSetSelectedOCRLanguage() = runBlocking {
        val lang = "zh"
        repo.setSelectedOCRLanguage(LangCode(lang), TextRecognitionProviderType.GoogleMLKit)

        assertEquals(lang, AppPref.selectedOCRLang)
    }

    fun testGetAllOCRLanguages() = runBlocking {
        assertTrue(repo.getAllOCRLanguages().first().isNotEmpty())
    }
}
