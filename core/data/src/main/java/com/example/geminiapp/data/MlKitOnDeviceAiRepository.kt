package com.example.geminiapp.data

import android.util.Log
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.common.GenAiException.ErrorCode
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import kotlinx.coroutines.CancellationException

class MlKitOnDeviceAiRepository internal constructor(
    modelProvider: () -> GenerativeModel,
) : OnDeviceAiRepository {

    constructor() : this({ Generation.getClient() })

    private val model by lazy(modelProvider)

    override suspend fun generateText(prompt: String): String {
        val response = try {
            model.generateContent(prompt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to generate content", e)
            throw e.toAiException()
        }
        return response.candidates.firstOrNull()?.text?.takeIf { it.isNotBlank() }
            ?: throw AiException.EmptyResponse()
    }
}

private const val TAG = "OnDeviceAiRepository"

private fun Exception.toAiException(): AiException =
    when ((this as? GenAiException)?.errorCode) {
        ErrorCode.NOT_AVAILABLE,
        ErrorCode.NOT_SUPPORTED,
        ErrorCode.NOT_ENOUGH_DISK_SPACE,
        ErrorCode.NEEDS_SYSTEM_UPDATE,
        ErrorCode.AICORE_INCOMPATIBLE -> AiException.Unavailable(displayMessage, this)

        ErrorCode.BUSY,
        ErrorCode.PER_APP_BATTERY_USE_QUOTA_EXCEEDED ->
            AiException.RateLimited(displayMessage, this)

        // いずれも、入力または応答がポリシーチェックを通らなかったことを示す
        ErrorCode.REQUEST_PROCESSING_ERROR,
        ErrorCode.RESPONSE_PROCESSING_ERROR,
        ErrorCode.RESPONSE_GENERATION_ERROR ->
            AiException.Blocked(displayMessage, this)

        else -> AiException.Unknown(displayMessage, this)
    }
