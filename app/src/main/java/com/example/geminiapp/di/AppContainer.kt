package com.example.geminiapp.di

import android.content.Context
import com.example.geminiapp.data.CloudAiRepository
import com.example.geminiapp.data.FirebaseCloudAiRepository
import com.example.geminiapp.data.MlKitOnDeviceAiRepository
import com.example.geminiapp.data.OnDeviceAiRepository

/** アプリ全体で共有する依存関係を組み立てる。 */
class AppContainer(context: Context) {
    val onDeviceAiRepository: OnDeviceAiRepository by lazy { MlKitOnDeviceAiRepository() }
    val cloudAiRepository: CloudAiRepository by lazy {
        FirebaseCloudAiRepository(context.resources)
    }
}
