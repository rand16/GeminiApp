package com.example.geminiapp.feature.ondevice

import androidx.annotation.StringRes

data class OnDeviceAiUiState(
    val prompt: String = "",
    val result: OnDeviceAiResult = OnDeviceAiResult.Idle,
) {
    val canSend: Boolean
        get() = prompt.isNotBlank() && result !is OnDeviceAiResult.Loading
}

sealed interface OnDeviceAiResult {
    data object Idle : OnDeviceAiResult
    data object Loading : OnDeviceAiResult
    data class Success(val text: String) : OnDeviceAiResult
    data class Error(@param:StringRes val messageRes: Int) : OnDeviceAiResult
}
