package com.example.geminiapp

import android.app.Application
import com.example.geminiapp.di.AppContainer
import com.example.geminiapp.di.installAppCheckProvider

class GeminiApplication : Application() {
    val container by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        installAppCheckProvider()
    }
}
