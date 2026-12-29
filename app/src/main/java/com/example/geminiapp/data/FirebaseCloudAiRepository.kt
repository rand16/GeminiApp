package com.example.geminiapp.data

import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.ContentBlockedException
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.UnsupportedUserLocationException
import com.google.firebase.ai.type.content
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FirebaseCloudAiRepository(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CloudAiRepository {

    // useLimitedUseAppCheckTokens: App Check の使用回数制限付きトークンを使う
    private val model by lazy {
        Firebase.ai(
            backend = GenerativeBackend.googleAI(),
            useLimitedUseAppCheckTokens = true,
        ).generativeModel(modelName = "gemini-flash-latest")
    }

    override suspend fun generateText(image: Bitmap, prompt: String): String =
        withContext(ioDispatcher) {
            val response = try {
                model.generateContent(
                    content {
                        image(image)
                        text(prompt)
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw e.toAiException()
            }
            response.text?.takeIf { it.isNotBlank() } ?: throw AiException.EmptyResponse()
        }
}

private fun Exception.toAiException(): AiException = when {
    this is QuotaExceededException -> AiException.RateLimited(displayMessage, this)

    this is PromptBlockedException || this is ContentBlockedException ->
        AiException.Blocked(displayMessage, this)

    this is APINotConfiguredException ||
        this is InvalidAPIKeyException ||
        this is ServiceDisabledException ||
        this is UnsupportedUserLocationException ->
        AiException.Unavailable(displayMessage, this)

    // SDK が通信エラーを別の例外で包む場合があるため、原因もたどる
    this is RequestTimeoutException ||
        generateSequence<Throwable>(this) { it.cause }.any { it is IOException } ->
        AiException.Network(displayMessage, this)

    else -> AiException.Unknown(displayMessage, this)
}
