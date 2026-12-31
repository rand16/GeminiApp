package com.example.geminiapp.data

/** AI の SDK ごとに異なる例外を、アプリ共通の種類にまとめたもの。 */
sealed class AiException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {

    /** 端末やアカウントの条件により、AI を利用できない。 */
    class Unavailable(message: String, cause: Throwable) : AiException(message, cause)

    /** 利用上限に達した、または混雑している。 */
    class RateLimited(message: String, cause: Throwable) : AiException(message, cause)

    /** 通信エラーまたはタイムアウト。 */
    class Network(message: String, cause: Throwable) : AiException(message, cause)

    /** 安全性や無断引用などの理由で、入力または応答がブロックされた。 */
    class Blocked(message: String, cause: Throwable) : AiException(message, cause)

    /** 応答にテキストが含まれていない。 */
    class EmptyResponse : AiException("No text generated")

    class Unknown(message: String, cause: Throwable) : AiException(message, cause)
}

internal val Throwable.displayMessage: String
    get() = localizedMessage ?: "Unknown error"
