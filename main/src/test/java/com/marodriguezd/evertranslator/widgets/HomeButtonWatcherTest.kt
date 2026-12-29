package com.marodriguezd.evertranslator.widgets

import android.app.Application
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowApplication

/**
 * H3 regression guard: startWatch() must register the close-system-dialogs
 * receiver with an exported flag (ContextCompat + RECEIVER_NOT_EXPORTED).
 * The flag-less registration this replaces threw a SecurityException on
 * targetSdk 34+ and killed the process when the result panel first
 * attached (device evidence, 29 Dec 2026). Robolectric does not enforce
 * the platform flag rule, so this test pins the registration lifecycle
 * and the callback routing instead.
 *
 * Assertions filter the shadow's receiver list by the watcher's action:
 * the merged manifest contributes its own receivers (e.g. WorkManager's
 * RescheduleReceiver), so the raw list never holds the watcher alone —
 * the first CI run of this test failed all four cases on exactly that
 * assumption.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeButtonWatcherTest {

    private val app: Application = RuntimeEnvironment.getApplication()

    private fun watcherReceivers(): List<ShadowApplication.Wrapper> =
        shadowOf(app).registeredReceivers.filter {
            it.intentFilter.hasAction(Intent.ACTION_CLOSE_SYSTEM_DIALOGS)
        }

    @Test
    fun startWatch_registersOneCloseSystemDialogsReceiver() {
        val watcher = HomeButtonWatcher(app)

        watcher.startWatch()

        assertEquals(1, watcherReceivers().size)
    }

    @Test
    fun startWatch_twice_registersOnlyOnce() {
        val watcher = HomeButtonWatcher(app)

        watcher.startWatch()
        watcher.startWatch()

        assertEquals(1, watcherReceivers().size)
    }

    @Test
    fun stopWatch_unregistersTheReceiver() {
        val watcher = HomeButtonWatcher(app)
        watcher.startWatch()

        watcher.stopWatch()

        assertEquals(0, watcherReceivers().size)
    }

    @Test
    fun homeKeyBroadcast_reachesTheHomePressedCallback() {
        var pressed = false
        val watcher = HomeButtonWatcher(app, onHomeButtonPressed = { pressed = true })
        watcher.startWatch()
        val receiver = watcherReceivers().single().broadcastReceiver

        receiver.onReceive(
            app,
            Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS).putExtra("reason", "homekey")
        )

        assertTrue(pressed)
    }
}
