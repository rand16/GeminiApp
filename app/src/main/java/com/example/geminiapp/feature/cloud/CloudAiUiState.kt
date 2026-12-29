package com.example.geminiapp.feature.cloud

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.geminiapp.R

data class CloudAiUiState(
    val prompt: String,
    val selectedImageIndex: Int = 0,
    val result: CloudAiResult = CloudAiResult.Idle,
) {
    val canSend: Boolean
        get() = prompt.isNotBlank() && result !is CloudAiResult.Loading
}

sealed interface CloudAiResult {
    data object Idle : CloudAiResult
    data object Loading : CloudAiResult
    data class Success(val text: String) : CloudAiResult
    data class Error(@param:StringRes val messageRes: Int) : CloudAiResult
}

data class SampleImage(
    @param:DrawableRes val imageRes: Int,
    @param:StringRes val descriptionRes: Int,
)

val sampleImages = listOf(
    SampleImage(R.drawable.baked_goods_1, R.string.image1_description),
    SampleImage(R.drawable.baked_goods_2, R.string.image2_description),
    SampleImage(R.drawable.baked_goods_3, R.string.image3_description),
)
