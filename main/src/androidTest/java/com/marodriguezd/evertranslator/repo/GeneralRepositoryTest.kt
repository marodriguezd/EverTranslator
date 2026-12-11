package com.marodriguezd.evertranslator.repo

import android.graphics.Rect
import junit.framework.TestCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.marodriguezd.evertranslator.pref.AppPref

class GeneralRepositoryTest : TestCase() {

    private val repo = GeneralRepository()

    public override fun setUp() {
        super.setUp()
    }

    public override fun tearDown() {}

    fun testLastRememberedSelectionArea() = runBlocking {
        val rect = Rect(1, 2, 3, 4)
        repo.setLastRememberedSelectionArea(rect)
        val result = repo.getLastRememberedSelectionArea().first()

        assertEquals(rect, result)
    }

    fun testIsReadmeAlreadyShown() = runBlocking {
        AppPref.lastReadmeShownVersion = null

        assertFalse(repo.isReadmeAlreadyShown().first())

        assertTrue(repo.isReadmeAlreadyShown().first())
    }

    fun testIsVersionHistoryAlreadyShown() = runBlocking {
        AppPref.lastVersionHistoryShownVersion = null

        assertTrue(repo.showVersionHistory().first())

        assertFalse(repo.showVersionHistory().first())
    }
}