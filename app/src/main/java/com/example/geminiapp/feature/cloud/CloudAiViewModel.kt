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
import com.example.geminiapp.ui.R as UiR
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
            result = savedStateHandle.get<String>(KEY_RESULT_TEXT)?.let(CloudAiResult::Success)
                ?: CloudAiResult.Idle,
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

        savedStateHandle.remove<String>(KEY_RESULT_TEXT)
        uiState = request.copy(result = CloudAiResult.Loading)
        viewModelScope.launch {
            val result = try {
                val image = sampleImages[request.selectedImageIndex]
                val text = repository.generateText(image.imageRes, request.prompt)
                savedStateHandle[KEY_RESULT_TEXT] = text
                CloudAiResult.Success(text)
            } catch (e: AiException) {
                CloudAiResult.Error(e.messageRes)
            }
            uiState = uiState.copy(result = result)
        }
    }

    private companion object {
        const val KEY_PROMPT = "prompt"
        const val KEY_IMAGE_INDEX = "selectedImageIndex"
        const val KEY_RESULT_TEXT = "resultText"
    }
}

@get:StringRes
private val AiException.messageRes: Int
    get() = when (this) {
        is AiException.Unavailable -> R.string.error_cloud_unavailable
        is AiException.RateLimited -> UiR.string.error_rate_limited
        is AiException.Network -> UiR.string.error_network
        is AiException.Blocked -> UiR.string.error_blocked
        is AiException.EmptyResponse -> UiR.string.error_empty_response
        is AiException.Unknown -> UiR.string.error_unknown
    }
