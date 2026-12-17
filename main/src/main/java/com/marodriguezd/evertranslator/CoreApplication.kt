package com.marodriguezd.evertranslator

import android.app.Application

class CoreApplication : Application() {
    companion object {
        lateinit var instance: Application
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }
}
