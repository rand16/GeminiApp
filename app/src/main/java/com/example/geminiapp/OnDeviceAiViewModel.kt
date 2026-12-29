package com.example.geminiapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geminiapp.data.AiException
import com.example.geminiapp.data.OnDeviceAiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OnDeviceAiViewModel(
    private val repository: OnDeviceAiRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<UiState>(UiState.Initial)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun sendPrompt(prompt: String) {
        _uiState.value = UiState.Loading
        viewModelScope.launch {
            _uiState.value = try {
                UiState.Success(repository.generateText(prompt))
            } catch (e: AiException) {
                UiState.Error(e.message.orEmpty())
            }
        }
    }
}
