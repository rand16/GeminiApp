package com.example.geminiapp.data

import android.graphics.Bitmap

interface CloudAiRepository {
    /**
     * 画像と指示文をクラウドのモデルに送り、応答のテキストを返す。
     *
     * @throws AiException 応答を得られなかった場合
     */
    suspend fun generateText(image: Bitmap, prompt: String): String
}
