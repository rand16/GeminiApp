package com.example.geminiapp.data

import com.example.geminiapp.testing.MockAndroidLogRule
import com.example.geminiapp.testing.assertThrowsSuspend
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.common.GenAiException.ErrorCode
import com.google.mlkit.genai.prompt.GenerativeModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test

class MlKitOnDeviceAiRepositoryTest {
    @get:Rule
    val logRule = MockAndroidLogRule()

    private val model = mockk<GenerativeModel>()
    private val repository = MlKitOnDeviceAiRepository { model }

    @Test
    fun `returns the text of the first candidate`() = runTest {
        coEvery { model.generateContent("Hello") } returns mockk {
            every { candidates } returns listOf(mockk { every { text } returns "Hi!" })
        }

        assertEquals("Hi!", repository.generateText("Hello"))
    }

    @Test
    fun `reports a missing or blank text as an empty response`() = runTest {
        listOf(emptyList(), listOf(" ")).forEach { texts ->
            coEvery { model.generateContent("Hello") } returns mockk {
                every { candidates } returns texts.map { value ->
                    mockk { every { text } returns value }
                }
            }

            assertThrowsSuspend<AiException.EmptyResponse> { repository.generateText("Hello") }
        }
    }

    @Test
    fun `maps SDK error codes`() = runTest {
        mapOf(
            ErrorCode.NOT_AVAILABLE to AiException.Unavailable::class,
            ErrorCode.NOT_SUPPORTED to AiException.Unavailable::class,
            ErrorCode.NOT_ENOUGH_DISK_SPACE to AiException.Unavailable::class,
            ErrorCode.NEEDS_SYSTEM_UPDATE to AiException.Unavailable::class,
            ErrorCode.AICORE_INCOMPATIBLE to AiException.Unavailable::class,
            ErrorCode.BUSY to AiException.RateLimited::class,
            ErrorCode.PER_APP_BATTERY_USE_QUOTA_EXCEEDED to AiException.RateLimited::class,
            ErrorCode.REQUEST_PROCESSING_ERROR to AiException.Blocked::class,
            ErrorCode.RESPONSE_PROCESSING_ERROR to AiException.Blocked::class,
            ErrorCode.RESPONSE_GENERATION_ERROR to AiException.Blocked::class,
            ErrorCode.REQUEST_TOO_LARGE to AiException.Unknown::class,
        ).forEach { (code, expected) ->
            val sdkError = mockk<GenAiException>(relaxed = true) { every { errorCode } returns code }
            coEvery { model.generateContent("Hello") } throws sdkError

            val error = assertThrowsSuspend<AiException> { repository.generateText("Hello") }

            assertEquals("error code $code", expected, error::class)
            assertSame(sdkError, error.cause)
        }
    }

    @Test
    fun `does not convert cancellation`() = runTest {
        coEvery { model.generateContent("Hello") } throws CancellationException()

        assertThrowsSuspend<CancellationException> { repository.generateText("Hello") }
    }
}
