package com.marodriguezd.evertranslator

import android.app.Application
import com.google.android.material.color.DynamicColors
import com.marodriguezd.evertranslator.log.EventLog

class CoreApplication : Application() {
    companion object {
        lateinit var instance: Application
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        // Apply Material 3 Dynamic Colors across the application where supported (Android 12+)
        DynamicColors.applyToActivitiesIfAvailable(this)

        EventLog.validateSignature()
    }
}
