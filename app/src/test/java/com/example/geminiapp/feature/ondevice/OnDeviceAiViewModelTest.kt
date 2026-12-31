package com.example.geminiapp.feature.ondevice

import androidx.lifecycle.SavedStateHandle
import com.example.geminiapp.R
import com.example.geminiapp.data.AiException
import com.example.geminiapp.data.OnDeviceAiRepository
import com.example.geminiapp.testing.MainDispatcherRule
import com.example.geminiapp.ui.R as UiR
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class OnDeviceAiViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = mockk<OnDeviceAiRepository>()

    private fun createViewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) =
        OnDeviceAiViewModel(repository, savedStateHandle)

    @Test
    fun `cannot send until a prompt is entered`() {
        val viewModel = createViewModel()

        viewModel.sendPrompt()

        assertFalse(viewModel.uiState.canSend)
        assertEquals(OnDeviceAiUiState(), viewModel.uiState)
        coVerify(exactly = 0) { repository.generateText(any()) }
    }

    @Test
    fun `sends the prompt, then shows the text`() {
        coEvery { repository.generateText("Hello") } returns "Hi!"
        val viewModel = createViewModel()

        viewModel.onPromptChange("Hello")
        viewModel.sendPrompt()

        assertEquals(OnDeviceAiResult.Success("Hi!"), viewModel.uiState.result)
    }

    @Test
    fun `ignores repeated sends while loading`() {
        val response = CompletableDeferred<String>()
        coEvery { repository.generateText(any()) } coAnswers { response.await() }
        val viewModel = createViewModel()

        viewModel.onPromptChange("Hello")
        viewModel.sendPrompt()
        viewModel.sendPrompt()

        assertEquals(OnDeviceAiResult.Loading, viewModel.uiState.result)

        response.complete("Hi!")

        assertEquals(OnDeviceAiResult.Success("Hi!"), viewModel.uiState.result)
        coVerify(exactly = 1) { repository.generateText(any()) }
    }

    @Test
    fun `shows a message for each error type`() {
        val cause = RuntimeException()
        mapOf(
            AiException.Unavailable("", cause) to R.string.error_on_device_unavailable,
            AiException.RateLimited("", cause) to UiR.string.error_rate_limited,
            AiException.Network("", cause) to UiR.string.error_network,
            AiException.Blocked("", cause) to UiR.string.error_blocked,
            AiException.EmptyResponse() to UiR.string.error_empty_response,
            AiException.Unknown("", cause) to UiR.string.error_unknown,
        ).forEach { (exception, messageRes) ->
            coEvery { repository.generateText(any()) } throws exception
            val viewModel = createViewModel()

            viewModel.onPromptChange("Hello")
            viewModel.sendPrompt()

            assertEquals(OnDeviceAiResult.Error(messageRes), viewModel.uiState.result)
        }
    }

    @Test
    fun `restores the prompt`() {
        val savedStateHandle = SavedStateHandle()
        createViewModel(savedStateHandle).onPromptChange("saved prompt")

        assertEquals("saved prompt", createViewModel(savedStateHandle).uiState.prompt)
    }

    @Test
    fun `restores a successful result`() {
        coEvery { repository.generateText(any()) } returns "answer"
        val savedStateHandle = SavedStateHandle()
        createViewModel(savedStateHandle).apply {
            onPromptChange("Hello")
            sendPrompt()
        }

        assertEquals(OnDeviceAiResult.Success("answer"), createViewModel(savedStateHandle).uiState.result)
    }

    @Test
    fun `does not restore an old result while loading or after an error`() {
        val savedStateHandle = SavedStateHandle()
        val viewModel = createViewModel(savedStateHandle)
        viewModel.onPromptChange("Hello")
        coEvery { repository.generateText(any()) } returns "old answer"
        viewModel.sendPrompt()

        val response = CompletableDeferred<String>()
        coEvery { repository.generateText(any()) } coAnswers { response.await() }
        viewModel.sendPrompt()
        assertEquals(OnDeviceAiResult.Idle, createViewModel(savedStateHandle).uiState.result)

        response.completeExceptionally(AiException.EmptyResponse())
        assertEquals(OnDeviceAiResult.Error(UiR.string.error_empty_response), viewModel.uiState.result)
        assertEquals(OnDeviceAiResult.Idle, createViewModel(savedStateHandle).uiState.result)
    }
}
