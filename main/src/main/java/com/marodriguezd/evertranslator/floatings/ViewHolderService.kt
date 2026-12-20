package com.marodriguezd.evertranslator.floatings

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import com.marodriguezd.evertranslator.R
import com.marodriguezd.evertranslator.floatings.manager.FloatingStateManager
import com.marodriguezd.evertranslator.pages.launch.LaunchActivity
import com.marodriguezd.evertranslator.pages.setting.SettingManager
import com.marodriguezd.evertranslator.recognition.GoogleMLKitTextRecognizer
import com.marodriguezd.evertranslator.screenshot.ScreenExtractor
import com.marodriguezd.evertranslator.utils.Logger
import com.marodriguezd.evertranslator.utils.SamsungSpenInsertedReceiver

class ViewHolderService : Service() {
    companion object {
        private const val NOTIFICATION_CHANNEL_ID = "floating_view_notification_channel_v1"
        private const val REQUEST_CODE = 1
        private const val ONGOING_NOTIFICATION_ID = 2021

        private const val ACTION_SHOW_VIEWS = "ACTION_SHOW_VIEWS"
        private const val ACTION_HIDE_VIEWS = "ACTION_HIDE_VIEWS"
        private const val ACTION_EXIT = "ACTION_EXIT"

        private val logger: Logger = Logger(ViewHolderService::class)

        // Owns the media-projection teardown launched by exit(). It
        // deliberately outlives the service instance: stopSelf() follows
        // immediately, and the release must still run to completion, so
        // nothing cancels this scope.
        private val teardownScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

        fun showViews(context: Context) {
            startAction(context, ACTION_SHOW_VIEWS)
        }

        fun hideViews(context: Context) {
            startAction(context, ACTION_HIDE_VIEWS)
        }

        fun exit(context: Context) {
            startAction(context, ACTION_EXIT)
        }

        private fun startAction(context: Context, action: String) {
            val intent = Intent(context, ViewHolderService::class.java).apply {
                this.action = action
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                logger.warn("startForegroundService failed, trying startService", e)
                try {
                    context.startService(intent)
                } catch (e2: Exception) {
                    logger.error("startService failed completely", e2)
                }
            }
        }
    }

    private val notificationManager: NotificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    // Owned by the service: cancelled in onDestroy, which stops the
    // floating-state listener collected on it.
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        startForeground()
        serviceScope.launch {
            FloatingStateManager.showingStateChangedFlow.collect { startForeground() }
        }
        if (SettingManager.exitAppWhileSPenInserted) {
            SamsungSpenInsertedReceiver.start()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        logger.debug("Received action: ${intent?.action}")

        return when (intent?.action) {
            ACTION_SHOW_VIEWS -> {
                showViews()
                START_STICKY
            }

            ACTION_HIDE_VIEWS -> {
                hideViews()
                START_STICKY
            }

            ACTION_EXIT -> {
                exit()
                stopForeground()
                START_NOT_STICKY
            }

            else -> {
                logger.debug("Got a unhandled action: ${intent?.action}")
                START_NOT_STICKY
            }
        }
    }

    private fun showViews() {
        if (ScreenExtractor.isGranted) {
            FloatingStateManager.showMainBar()
        } else {
            startActivity(LaunchActivity.getLaunchIntent(this))
        }
    }

    private fun hideViews() {
        FloatingStateManager.detachAllViews()
    }

    private fun exit() {
        hideViews()
        teardownScope.launch { ScreenExtractor.release() }
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        GoogleMLKitTextRecognizer.closeRecognizers()
        SamsungSpenInsertedReceiver.stop()
        serviceScope.cancel()
    }

    private fun startForeground() {
        val notification = createNotification(!FloatingStateManager.isMainBarAttached)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    ONGOING_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION,
                )
            } else {
                startForeground(ONGOING_NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            logger.warn("startForeground with MEDIA_PROJECTION failed, falling back to basic startForeground", e)
            try {
                startForeground(ONGOING_NOTIFICATION_ID, notification)
            } catch (e2: Exception) {
                logger.error("basic startForeground failed", e2)
            }
        }
    }

    private fun stopForeground() {
        stopForeground(true)
    }

    private fun initNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channels = notificationManager.notificationChannels

            channels
                .filter {
                    it.id != NOTIFICATION_CHANNEL_ID && it.id != NotificationChannel.DEFAULT_CHANNEL_ID
                }.forEach {
                    logger.debug("Remove unknown channel: $it")
                    notificationManager.deleteNotificationChannel(it.id)
                }

            if (!channels.any { it.id == NOTIFICATION_CHANNEL_ID }) {
                val channel = NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    getString(R.string.channel_default),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    setShowBadge(false)
                }

                logger.debug("Create notification channel: $channel")
                notificationManager.createNotificationChannel(channel)
            }
        }
    }

    private fun createNotification(clickToShow: Boolean): Notification {
        initNotificationChannel()

        val builder = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setColor(ContextCompat.getColor(this, R.color.appIconColor))
            .setSmallIcon(R.drawable.ic_for_notify)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.ic_launcher_shadow))
            .setTicker(getString(R.string.app_name))
            .setContentTitle(getString(R.string.app_name))
            .setContentText(
                if (clickToShow) getString(R.string.msg_click_to_show_the_floating_bar)
                else getString(R.string.msg_click_to_hide_the_floating_bar)
            )
            .setAutoCancel(false)

        //TODO use notification actions instead of click event
        val intent = Intent(this, ViewHolderService::class.java).apply {
            action = if (clickToShow) ACTION_SHOW_VIEWS else ACTION_HIDE_VIEWS
        }
        val pendingIntent =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                PendingIntent.getService(
                    this, REQUEST_CODE, intent,
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            else
                PendingIntent.getService(
                    this, REQUEST_CODE, intent, PendingIntent.FLAG_UPDATE_CURRENT
                )
        builder.setContentIntent(pendingIntent)

        return builder.build()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
