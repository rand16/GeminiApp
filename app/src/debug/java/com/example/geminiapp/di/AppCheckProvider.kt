package com.example.geminiapp.di

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * 開発端末から Firebase AI を使えるように、App Check のデバッグ用プロバイダを設定する。
 *
 * 初回の利用時にログへ出力されるデバッグトークンを、Firebase コンソールに登録して使う。
 * トークンは秘密情報なので、リポジトリには含めないこと。
 */
fun installAppCheckProvider() {
    Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}
