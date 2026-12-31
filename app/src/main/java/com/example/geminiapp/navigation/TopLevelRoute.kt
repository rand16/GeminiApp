package com.example.geminiapp.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

sealed interface TopLevelRoute : NavKey {
    val icon: ImageVector
    val label: String
}

@Serializable
data object OnDeviceAiRoute : TopLevelRoute {
    override val icon get() = Icons.Default.AutoAwesome
    override val label get() = "On-Device AI"
}

@Serializable
data object CloudAiRoute : TopLevelRoute {
    override val icon get() = Icons.Default.Cloud
    override val label get() = "Cloud AI"
}

@Serializable
data object AppFunctionsRoute : TopLevelRoute {
    override val icon get() = Icons.Default.SettingsSuggest
    override val label get() = "AppFunctions"
}

val TOP_LEVEL_ROUTES: List<TopLevelRoute> = listOf(OnDeviceAiRoute, CloudAiRoute, AppFunctionsRoute)
