package com.example.geminiapp.data

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.ContentBlockedException
import com.google.firebase.ai.type.FinishReason
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.UnsupportedUserLocationException
import com.google.firebase.ai.type.content
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FirebaseCloudAiRepository internal constructor(
    private val resources: Resources,
    private val ioDispatcher: CoroutineDispatcher,
    modelProvider: () -> GenerativeModel,
) : CloudAiRepository {

    constructor(resources: Resources) : this(resources, Dispatchers.IO, ::createModel)

    private val model by lazy(modelProvider)

    override suspend fun generateText(imageRes: Int, prompt: String): String =
        withContext(ioDispatcher) {
            val response = try {
                val bitmap = checkNotNull(BitmapFactory.decodeResource(resources, imageRes)) {
                    "Failed to decode image resource"
                }
                model.generateContent(
                    content {
                        image(bitmap)
                        text(prompt)
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to generate content", e)
                throw e.toAiException()
            }
            response.text?.takeIf { it.isNotBlank() } ?: throw AiException.EmptyResponse()
        }
}

private const val TAG = "CloudAiRepository"

// 公式ドキュメントで非推奨の -latest は使わず、版を固定する
private const val MODEL_NAME = "gemini-3.8-flash"

// SDK の初期値は180秒と長いため、短くする
private const val REQUEST_TIMEOUT_MILLIS = 60_000L

// useLimitedUseAppCheckTokens: App Check の使用回数制限付きトークンを使う
private fun createModel(): GenerativeModel =
    Firebase.ai(
        backend = GenerativeBackend.googleAI(),
        useLimitedUseAppCheckTokens = true,
    ).generativeModel(
        modelName = MODEL_NAME,
        requestOptions = RequestOptions(timeoutInMillis = REQUEST_TIMEOUT_MILLIS),
    )

private val BLOCKED_FINISH_REASONS = setOf(
    FinishReason.SAFETY,
    FinishReason.PROHIBITED_CONTENT,
    FinishReason.BLOCKLIST,
    FinishReason.SPII,
    FinishReason.RECITATION,
)

// ResponseStoppedException は文字数の上限などでも発生するため、停止理由で判定する
private val ResponseStoppedException.isBlocked: Boolean
    get() = response.candidates.any { it.finishReason in BLOCKED_FINISH_REASONS }

// サーバー側の時間切れには専用の例外がないため、メッセージで判定する
private val ServerException.isDeadlineExpired: Boolean
    get() = message.orEmpty().contains("Deadline expired", ignoreCase = true)

private fun Exception.toAiException(): AiException = when {
    this is QuotaExceededException -> AiException.RateLimited(displayMessage, this)

    this is PromptBlockedException ||
        this is ContentBlockedException ||
        (this is ResponseStoppedException && isBlocked) ->
        AiException.Blocked(displayMessage, this)

    this is APINotConfiguredException ||
        this is InvalidAPIKeyException ||
        this is ServiceDisabledException ||
        this is UnsupportedUserLocationException ->
        AiException.Unavailable(displayMessage, this)

    // SDK が通信エラーを別の例外で包む場合があるため、原因もたどる
    this is RequestTimeoutException ||
        (this is ServerException && isDeadlineExpired) ||
        generateSequence<Throwable>(this) { it.cause }.any { it is IOException } ->
        AiException.Network(displayMessage, this)

    else -> AiException.Unknown(displayMessage, this)
}
