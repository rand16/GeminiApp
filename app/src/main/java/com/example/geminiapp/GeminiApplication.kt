package com.example.geminiapp

import android.app.Application
import com.example.geminiapp.di.AppContainer

class GeminiApplication : Application() {
    val container by lazy { AppContainer(this) }
}
