package com.example.geminiapp.data

interface OnDeviceAiRepository {
    /**
     * 指示文を端末内のモデルに渡し、応答のテキストを返す。
     *
     * @throws AiException 応答を得られなかった場合
     */
    suspend fun generateText(prompt: String): String
}
