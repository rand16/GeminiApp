package com.example.geminiapp.feature.ondevice

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.geminiapp.di.AppViewModelProvider
import com.example.geminiapp.ui.theme.GeminiAppTheme

@Composable
fun OnDeviceAiScreen(
    viewModel: OnDeviceAiViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    OnDeviceAiContent(
        uiState = viewModel.uiState,
        onPromptChange = viewModel::onPromptChange,
        onSend = viewModel::sendPrompt,
    )
}

@Composable
private fun OnDeviceAiContent(
    uiState: OnDeviceAiUiState,
    onPromptChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "On-Device AI (Gemini Nano)",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(16.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
        ) {
            TextField(
                value = uiState.prompt,
                onValueChange = onPromptChange,
                label = { Text("Enter prompt for Gemini Nano") },
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onSend,
                enabled = uiState.canSend,
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text("Run")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            when (val result = uiState.result) {
                OnDeviceAiResult.Idle -> Text("Try asking something to the on-device model.")
                OnDeviceAiResult.Loading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                is OnDeviceAiResult.Success -> Text(
                    text = result.text,
                    style = MaterialTheme.typography.bodyLarge
                )
                is OnDeviceAiResult.Error -> Text(
                    text = stringResource(result.messageRes),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OnDeviceAiContentPreview() {
    GeminiAppTheme {
        OnDeviceAiContent(
            uiState = OnDeviceAiUiState(
                prompt = "Hello",
                result = OnDeviceAiResult.Success("Hi! How can I help you?"),
            ),
            onPromptChange = {},
            onSend = {},
        )
    }
}
