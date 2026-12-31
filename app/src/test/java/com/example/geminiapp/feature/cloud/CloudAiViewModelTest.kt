package com.example.geminiapp.feature.cloud

import androidx.lifecycle.SavedStateHandle
import com.example.geminiapp.R
import com.example.geminiapp.data.AiException
import com.example.geminiapp.data.CloudAiRepository
import com.example.geminiapp.testing.MainDispatcherRule
import com.example.geminiapp.ui.R as UiR
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CloudAiViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = mockk<CloudAiRepository>()

    private fun createViewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) =
        CloudAiViewModel(repository, savedStateHandle, initialPrompt = "default prompt")

    @Test
    fun `starts with the default prompt and first image`() {
        assertEquals(CloudAiUiState(prompt = "default prompt"), createViewModel().uiState)
    }

    @Test
    fun `sends the selected image and prompt, then shows the text`() {
        coEvery { repository.generateText(any(), any()) } returns "recipe"
        val viewModel = createViewModel()

        viewModel.onImageSelect(1)
        viewModel.onPromptChange("How to bake?")
        viewModel.sendPrompt()

        assertEquals(CloudAiResult.Success("recipe"), viewModel.uiState.result)
        coVerify(exactly = 1) {
            repository.generateText(R.drawable.baked_goods_2, "How to bake?")
        }
    }

    @Test
    fun `ignores repeated sends while loading`() {
        val response = CompletableDeferred<String>()
        coEvery { repository.generateText(any(), any()) } coAnswers { response.await() }
        val viewModel = createViewModel()

        viewModel.sendPrompt()
        viewModel.sendPrompt()

        assertEquals(CloudAiResult.Loading, viewModel.uiState.result)
        assertFalse(viewModel.uiState.canSend)

        response.complete("recipe")

        assertEquals(CloudAiResult.Success("recipe"), viewModel.uiState.result)
        assertTrue(viewModel.uiState.canSend)
        coVerify(exactly = 1) { repository.generateText(any(), any()) }
    }

    @Test
    fun `keeps input edited while loading`() {
        val response = CompletableDeferred<String>()
        coEvery { repository.generateText(any(), any()) } coAnswers { response.await() }
        val viewModel = createViewModel()

        viewModel.sendPrompt()
        viewModel.onPromptChange("next prompt")
        response.complete("recipe")

        assertEquals("next prompt", viewModel.uiState.prompt)
    }

    @Test
    fun `does not send a blank prompt`() {
        val viewModel = createViewModel()

        viewModel.onPromptChange("  ")
        viewModel.sendPrompt()

        assertEquals(CloudAiResult.Idle, viewModel.uiState.result)
        coVerify(exactly = 0) { repository.generateText(any(), any()) }
    }

    @Test
    fun `shows a message for each error type`() {
        val cause = RuntimeException()
        mapOf(
            AiException.Unavailable("", cause) to R.string.error_cloud_unavailable,
            AiException.RateLimited("", cause) to UiR.string.error_rate_limited,
            AiException.Network("", cause) to UiR.string.error_network,
            AiException.Blocked("", cause) to UiR.string.error_blocked,
            AiException.EmptyResponse() to UiR.string.error_empty_response,
            AiException.Unknown("", cause) to UiR.string.error_unknown,
        ).forEach { (exception, messageRes) ->
            coEvery { repository.generateText(any(), any()) } throws exception
            val viewModel = createViewModel()

            viewModel.sendPrompt()

            assertEquals(CloudAiResult.Error(messageRes), viewModel.uiState.result)
        }
    }

    @Test
    fun `restores prompt and selected image`() {
        val savedStateHandle = SavedStateHandle()
        createViewModel(savedStateHandle).apply {
            onPromptChange("saved prompt")
            onImageSelect(2)
        }

        val restored = createViewModel(savedStateHandle)

        assertEquals("saved prompt", restored.uiState.prompt)
        assertEquals(2, restored.uiState.selectedImageIndex)
    }

    @Test
    fun `restores a successful result`() {
        coEvery { repository.generateText(any(), any()) } returns "answer"
        val savedStateHandle = SavedStateHandle()
        createViewModel(savedStateHandle).apply {
            sendPrompt()
        }

        assertEquals(CloudAiResult.Success("answer"), createViewModel(savedStateHandle).uiState.result)
    }

    @Test
    fun `does not restore an old result while loading or after an error`() {
        val savedStateHandle = SavedStateHandle()
        val viewModel = createViewModel(savedStateHandle)
        coEvery { repository.generateText(any(), any()) } returns "old answer"
        viewModel.sendPrompt()

        val response = CompletableDeferred<String>()
        coEvery { repository.generateText(any(), any()) } coAnswers { response.await() }
        viewModel.sendPrompt()
        assertEquals(CloudAiResult.Idle, createViewModel(savedStateHandle).uiState.result)

        response.completeExceptionally(AiException.EmptyResponse())
        assertEquals(CloudAiResult.Error(UiR.string.error_empty_response), viewModel.uiState.result)
        assertEquals(CloudAiResult.Idle, createViewModel(savedStateHandle).uiState.result)
    }
}
