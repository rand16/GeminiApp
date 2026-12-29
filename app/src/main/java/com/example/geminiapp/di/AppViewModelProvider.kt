package com.example.geminiapp.di

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.geminiapp.CloudAiViewModel
import com.example.geminiapp.GeminiApplication
import com.example.geminiapp.OnDeviceAiViewModel

/** 各 ViewModel に、[AppContainer] の Repository を渡して生成する。 */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { OnDeviceAiViewModel(appContainer.onDeviceAiRepository) }
        initializer { CloudAiViewModel(appContainer.cloudAiRepository) }
    }
}

private val CreationExtras.appContainer: AppContainer
    get() = (checkNotNull(this[APPLICATION_KEY]) as GeminiApplication).container
