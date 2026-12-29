package com.example.geminiapp.feature.cloud

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geminiapp.R
import com.example.geminiapp.data.AiException
import com.example.geminiapp.data.CloudAiRepository
import kotlinx.coroutines.launch

class CloudAiViewModel(
    private val repository: CloudAiRepository,
    private val savedStateHandle: SavedStateHandle,
    initialPrompt: String,
) : ViewModel() {

    var uiState by mutableStateOf(
        CloudAiUiState(
            prompt = savedStateHandle[KEY_PROMPT] ?: initialPrompt,
            selectedImageIndex = savedStateHandle[KEY_IMAGE_INDEX] ?: 0,
        )
    )
        private set

    fun onPromptChange(prompt: String) {
        savedStateHandle[KEY_PROMPT] = prompt
        uiState = uiState.copy(prompt = prompt)
    }

    fun onImageSelect(index: Int) {
        savedStateHandle[KEY_IMAGE_INDEX] = index
        uiState = uiState.copy(selectedImageIndex = index)
    }

    fun sendPrompt() {
        val request = uiState
        if (!request.canSend) return

        uiState = request.copy(result = CloudAiResult.Loading)
        viewModelScope.launch {
            val result = try {
                val image = sampleImages[request.selectedImageIndex]
                CloudAiResult.Success(repository.generateText(image.imageRes, request.prompt))
            } catch (e: AiException) {
                CloudAiResult.Error(e.messageRes)
            }
            uiState = uiState.copy(result = result)
        }
    }

    private companion object {
        const val KEY_PROMPT = "prompt"
        const val KEY_IMAGE_INDEX = "selectedImageIndex"
    }
}

@get:StringRes
private val AiException.messageRes: Int
    get() = when (this) {
        is AiException.Unavailable -> R.string.error_cloud_unavailable
        is AiException.RateLimited -> R.string.error_rate_limited
        is AiException.Network -> R.string.error_network
        is AiException.Blocked -> R.string.error_blocked
        is AiException.EmptyResponse -> R.string.error_empty_response
        is AiException.Unknown -> R.string.error_unknown
    }
