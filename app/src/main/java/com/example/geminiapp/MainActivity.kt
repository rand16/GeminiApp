package com.example.geminiapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.example.geminiapp.di.AppViewModelProvider
import com.example.geminiapp.feature.appfunctions.AppFunctionsScreen
import com.example.geminiapp.feature.cloud.CloudAiScreen
import com.example.geminiapp.feature.ondevice.OnDeviceAiScreen
import com.example.geminiapp.navigation.AppFunctionsRoute
import com.example.geminiapp.navigation.CloudAiRoute
import com.example.geminiapp.navigation.OnDeviceAiRoute
import com.example.geminiapp.navigation.TOP_LEVEL_ROUTES
import com.example.geminiapp.navigation.rememberNavigationState
import com.example.geminiapp.ui.theme.GeminiAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GeminiAppTheme {
                val navigationState = rememberNavigationState(OnDeviceAiRoute, TOP_LEVEL_ROUTES)

                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            TOP_LEVEL_ROUTES.forEach { route ->
                                val isSelected = route == navigationState.currentTopLevelRoute
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { navigationState.selectTopLevel(route) },
                                    label = { Text(route.label) },
                                    icon = {
                                        Icon(
                                            imageVector = route.icon,
                                            contentDescription = route.label
                                        )
                                    }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavDisplay(
                        entries = navigationState.rememberEntries(entryProvider<NavKey> {
                            entry<OnDeviceAiRoute> {
                                OnDeviceAiScreen(viewModel(factory = AppViewModelProvider.Factory))
                            }
                            entry<CloudAiRoute> {
                                CloudAiScreen(viewModel(factory = AppViewModelProvider.Factory))
                            }
                            entry<AppFunctionsRoute> {
                                AppFunctionsScreen()
                            }
                        }),
                        onBack = navigationState::goBack,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}
