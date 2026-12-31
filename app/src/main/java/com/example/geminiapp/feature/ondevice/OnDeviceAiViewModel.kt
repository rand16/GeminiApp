package com.example.geminiapp.feature.ondevice

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geminiapp.R
import com.example.geminiapp.data.AiException
import com.example.geminiapp.data.OnDeviceAiRepository
import com.example.geminiapp.ui.R as UiR
import kotlinx.coroutines.launch

class OnDeviceAiViewModel(
    private val repository: OnDeviceAiRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    var uiState by mutableStateOf(
        OnDeviceAiUiState(
            prompt = savedStateHandle[KEY_PROMPT] ?: "",
            result = savedStateHandle.get<String>(KEY_RESULT_TEXT)?.let(OnDeviceAiResult::Success)
                ?: OnDeviceAiResult.Idle,
        )
    )
        private set

    fun onPromptChange(prompt: String) {
        savedStateHandle[KEY_PROMPT] = prompt
        uiState = uiState.copy(prompt = prompt)
    }

    fun sendPrompt() {
        val request = uiState
        if (!request.canSend) return

        savedStateHandle.remove<String>(KEY_RESULT_TEXT)
        uiState = request.copy(result = OnDeviceAiResult.Loading)
        viewModelScope.launch {
            val result = try {
                val text = repository.generateText(request.prompt)
                savedStateHandle[KEY_RESULT_TEXT] = text
                OnDeviceAiResult.Success(text)
            } catch (e: AiException) {
                OnDeviceAiResult.Error(e.messageRes)
            }
            uiState = uiState.copy(result = result)
        }
    }

    private companion object {
        const val KEY_PROMPT = "prompt"
        const val KEY_RESULT_TEXT = "resultText"
    }
}

@get:StringRes
private val AiException.messageRes: Int
    get() = when (this) {
        is AiException.Unavailable -> R.string.error_on_device_unavailable
        is AiException.RateLimited -> UiR.string.error_rate_limited
        is AiException.Network -> UiR.string.error_network
        is AiException.Blocked -> UiR.string.error_blocked
        is AiException.EmptyResponse -> UiR.string.error_empty_response
        is AiException.Unknown -> UiR.string.error_unknown
    }
