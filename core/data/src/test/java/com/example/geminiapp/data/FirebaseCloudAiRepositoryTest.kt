package com.example.geminiapp.data

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.geminiapp.testing.MockAndroidLogRule
import com.example.geminiapp.testing.assertThrowsSuspend
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ContentBlockedException
import com.google.firebase.ai.type.FinishReason
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.UnsupportedUserLocationException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class FirebaseCloudAiRepositoryTest {
    @get:Rule
    val logRule = MockAndroidLogRule()

    private val bitmap = mockk<Bitmap>()
    private val model = mockk<GenerativeModel>()

    @Before
    fun setUp() {
        mockkStatic(BitmapFactory::class)
        every { BitmapFactory.decodeResource(any(), IMAGE_RES) } returns bitmap
    }

    @After
    fun tearDown() = unmockkStatic(BitmapFactory::class)

    private fun TestScope.createRepository() = FirebaseCloudAiRepository(
        resources = mockk<Resources>(),
        ioDispatcher = StandardTestDispatcher(testScheduler),
        modelProvider = { model },
    )

    private fun serverError(text: String) = mockk<ServerException>(relaxed = true) {
        every { message } returns text
        every { cause } returns null
    }

    private fun responseOf(value: String?) = mockk<GenerateContentResponse> {
        every { text } returns value
    }

    @Test
    fun `sends the image and prompt, then returns the text`() = runTest {
        val request = slot<Content>()
        coEvery { model.generateContent(capture(request)) } returns responseOf("recipe")

        assertEquals("recipe", createRepository().generateText(IMAGE_RES, "How to bake?"))

        val (image, text) = request.captured.parts
        assertSame(bitmap, (image as ImagePart).image)
        assertEquals("How to bake?", (text as TextPart).text)
    }

    @Test
    fun `reports a missing or blank text as an empty response`() = runTest {
        listOf(null, " ").forEach { value ->
            coEvery { model.generateContent(any<Content>()) } returns responseOf(value)

            assertThrowsSuspend<AiException.EmptyResponse> {
                createRepository().generateText(IMAGE_RES, "prompt")
            }
        }
    }

    @Test
    fun `maps SDK exceptions`() = runTest {
        mapOf(
            mockk<QuotaExceededException>(relaxed = true) to AiException.RateLimited::class,
            mockk<PromptBlockedException>(relaxed = true) to AiException.Blocked::class,
            mockk<ContentBlockedException>(relaxed = true) to AiException.Blocked::class,
            mockk<APINotConfiguredException>(relaxed = true) to AiException.Unavailable::class,
            mockk<InvalidAPIKeyException>(relaxed = true) to AiException.Unavailable::class,
            mockk<ServiceDisabledException>(relaxed = true) to AiException.Unavailable::class,
            mockk<UnsupportedUserLocationException>(relaxed = true) to AiException.Unavailable::class,
            mockk<RequestTimeoutException>(relaxed = true) to AiException.Network::class,
            serverError("Deadline expired before operation could complete.") to AiException.Network::class,
            serverError("Internal error") to AiException.Unknown::class,
            RuntimeException("wrapped", IOException()) to AiException.Network::class,
            RuntimeException("other") to AiException.Unknown::class,
        ).forEach { (sdkError, expected) ->
            coEvery { model.generateContent(any<Content>()) } throws sdkError

            val error = assertThrowsSuspend<AiException> {
                createRepository().generateText(IMAGE_RES, "prompt")
            }

            assertEquals("$sdkError", expected, error::class)
        }
    }

    @Test
    fun `treats a stopped response as blocked only for policy reasons`() = runTest {
        mapOf(
            FinishReason.SAFETY to AiException.Blocked::class,
            FinishReason.PROHIBITED_CONTENT to AiException.Blocked::class,
            FinishReason.BLOCKLIST to AiException.Blocked::class,
            FinishReason.SPII to AiException.Blocked::class,
            FinishReason.RECITATION to AiException.Blocked::class,
            FinishReason.MAX_TOKENS to AiException.Unknown::class,
            FinishReason.OTHER to AiException.Unknown::class,
        ).forEach { (reason, expected) ->
            val sdkError = mockk<ResponseStoppedException>(relaxed = true) {
                every { cause } returns null
                every { response.candidates } returns listOf(
                    mockk { every { finishReason } returns reason }
                )
            }
            coEvery { model.generateContent(any<Content>()) } throws sdkError

            val error = assertThrowsSuspend<AiException> {
                createRepository().generateText(IMAGE_RES, "prompt")
            }

            assertEquals(reason.name, expected, error::class)
            // withContext をまたぐと例外がコピーされることがあるため、原因をたどって確認する
            assertTrue(generateSequence<Throwable>(error) { it.cause }.any { it === sdkError })
        }
    }

    @Test
    fun `reports an unreadable image without calling the model`() = runTest {
        every { BitmapFactory.decodeResource(any(), IMAGE_RES) } returns null

        assertThrowsSuspend<AiException.Unknown> {
            createRepository().generateText(IMAGE_RES, "prompt")
        }
        coVerify(exactly = 0) { model.generateContent(any<Content>()) }
    }

    @Test
    fun `does not convert cancellation`() = runTest {
        coEvery { model.generateContent(any<Content>()) } throws CancellationException()

        assertThrowsSuspend<CancellationException> {
            createRepository().generateText(IMAGE_RES, "prompt")
        }
    }

    private companion object {
        const val IMAGE_RES = 1
    }
}
