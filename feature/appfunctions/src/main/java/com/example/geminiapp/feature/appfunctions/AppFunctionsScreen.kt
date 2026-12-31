package com.example.geminiapp.feature.appfunctions

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.geminiapp.ui.theme.GeminiAppTheme

@Composable
fun AppFunctionsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "AppFunctions",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Text(
            text = "This app exposes a 'greet' function to the Android system using AppFunctions.\n\n" +
                    "AI Agents (like Gemini) can discover and execute this function to interact with the app in the background.",
            style = MaterialTheme.typography.bodyLarge
        )

        Text(
            text = "\nService: MyGeneratedAppFunctionService\nMethod: greet(name: String)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AppFunctionsScreenPreview() {
    GeminiAppTheme { AppFunctionsScreen() }
}
