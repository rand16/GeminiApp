package com.example.geminiapp.feature.cloud

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.geminiapp.R
import com.example.geminiapp.di.AppViewModelProvider
import com.example.geminiapp.ui.theme.GeminiAppTheme

@Composable
fun CloudAiScreen(
    viewModel: CloudAiViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    CloudAiContent(
        uiState = viewModel.uiState,
        onPromptChange = viewModel::onPromptChange,
        onImageSelect = viewModel::onImageSelect,
        onSend = viewModel::sendPrompt,
    )
}

@Composable
private fun CloudAiContent(
    uiState: CloudAiUiState,
    onPromptChange: (String) -> Unit,
    onImageSelect: (Int) -> Unit,
    onSend: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Cloud AI (Gemini Flash)",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(16.dp)
        )

        LazyRow(modifier = Modifier.fillMaxWidth()) {
            itemsIndexed(sampleImages) { index, image ->
                val isSelected = index == uiState.selectedImageIndex
                Image(
                    painter = painterResource(image.imageRes),
                    contentDescription = stringResource(image.descriptionRes),
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .requiredSize(200.dp)
                        .clickable { onImageSelect(index) }
                        .border(
                            width = 4.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Transparent
                            }
                        )
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            TextField(
                value = uiState.prompt,
                label = { Text(stringResource(R.string.label_prompt)) },
                onValueChange = onPromptChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp)
            )
            Button(onClick = onSend, enabled = uiState.canSend) {
                Text(text = stringResource(R.string.action_go))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            when (val result = uiState.result) {
                CloudAiResult.Idle -> Text(stringResource(R.string.results_placeholder))
                CloudAiResult.Loading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                is CloudAiResult.Success -> Text(result.text)
                is CloudAiResult.Error -> Text(
                    text = stringResource(result.messageRes),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CloudAiContentPreview() {
    GeminiAppTheme {
        CloudAiContent(
            uiState = CloudAiUiState(
                prompt = "Provide a recipe",
                result = CloudAiResult.Success("Mix flour, sugar and butter."),
            ),
            onPromptChange = {},
            onImageSelect = {},
            onSend = {},
        )
    }
}
