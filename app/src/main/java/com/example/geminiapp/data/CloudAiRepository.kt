package com.example.geminiapp.data

import androidx.annotation.DrawableRes

interface CloudAiRepository {
    /**
     * 画像リソースと指示文をクラウドのモデルに送り、応答のテキストを返す。
     *
     * @throws AiException 応答を得られなかった場合
     */
    suspend fun generateText(@DrawableRes imageRes: Int, prompt: String): String
}
