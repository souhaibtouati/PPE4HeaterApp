package com.touati.ppe4heaterapp

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class HeaterApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Application initialization
    }
}