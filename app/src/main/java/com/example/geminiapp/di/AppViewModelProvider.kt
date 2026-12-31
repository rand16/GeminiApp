package com.example.geminiapp.di

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.geminiapp.GeminiApplication
import com.example.geminiapp.feature.cloud.CloudAiViewModel
import com.example.geminiapp.feature.cloud.R as CloudR
import com.example.geminiapp.feature.ondevice.OnDeviceAiViewModel

/** 各 ViewModel に、[AppContainer] の Repository を渡して生成する。 */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            OnDeviceAiViewModel(
                repository = application.container.onDeviceAiRepository,
                savedStateHandle = createSavedStateHandle(),
            )
        }
        initializer {
            CloudAiViewModel(
                repository = application.container.cloudAiRepository,
                savedStateHandle = createSavedStateHandle(),
                initialPrompt = application.getString(CloudR.string.prompt_placeholder),
            )
        }
    }
}

private val CreationExtras.application: GeminiApplication
    get() = checkNotNull(this[APPLICATION_KEY]) as GeminiApplication
