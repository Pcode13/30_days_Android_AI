package com.android.day1_llm

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale

@Composable
fun BakingScreen(
    bakingViewModel: BakingViewModel = viewModel(),
) {
    var prompt by rememberSaveable { mutableStateOf("") }
    val uiState by bakingViewModel.uiState.collectAsState()
    var showModal by rememberSaveable { mutableStateOf(false) }

    val isStreaming = uiState is UiState.Loading

    LaunchedEffect(uiState) {
        if (uiState is UiState.Success) {
            showModal = true
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(16.dp),
        ) {
            Text(
                text = stringResource(R.string.baking_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text(stringResource(R.string.label_prompt)) },
                    placeholder = { Text(stringResource(R.string.prompt_placeholder)) },
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    maxLines = 3,
                    enabled = !isStreaming,
                )

                if (isStreaming) {
                    Button(
                        onClick = { bakingViewModel.cancelGeneration() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        ),
                    ) {
                        Text(text = stringResource(R.string.action_cancel))
                    }
                } else {
                    Button(
                        onClick = {
                            if (prompt.isNotBlank()) {
                                bakingViewModel.sendPrompt(prompt)
                            }
                        },
                        enabled = prompt.isNotBlank(),
                    ) {
                        Text(text = stringResource(R.string.action_send))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.Start,
            ) {
                when (val state = uiState) {
                    is UiState.Initial -> {
                        Text(
                            text = stringResource(R.string.results_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 16.dp),
                        )
                    }

                    is UiState.Loading -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (state.tokenCount > 0) {
                                Text(
                                    text = "(${state.tokenCount} tokens)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                            if (state.reply.isNotEmpty()) {
                                Text(
                                    text = state.reply,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }

                            val ttftText = state.ttftMs?.let { "$it ms" } ?: "Waiting..."
                            val totalSec = String.format(Locale.US, "%.2f", state.totalMs / 1000.0)
                            Text(
                                text = "TTFT: $ttftText · Total: $totalSec s",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )

                            CircularProgressIndicator(
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }

                    is UiState.Success -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { showModal = true },
                                modifier = Modifier.padding(bottom = 16.dp)
                            ) {
                                Text(text = stringResource(R.string.action_view_modal))
                            }
                            if (state.tokenCount > 0) {
                                Text(
                                    text = "(${state.tokenCount} tokens)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                            Text(
                                text = state.reply,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )

                            val totalSec = String.format(Locale.US, "%.2f", state.totalMs / 1000.0)
                            Text(
                                text = "TTFT: ${state.ttftMs} ms · Total: $totalSec s",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )

                            if (state.cancelled) {
                                Text(
                                    text = "Generation cancelled",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }

                    is UiState.Error -> {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        if (showModal && uiState is UiState.Success) {
            val successState = uiState as UiState.Success
            AlertDialog(
                onDismissRequest = { showModal = false },
                title = {
                    Text(
                        text = stringResource(R.string.modal_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (successState.tokenCount > 0) {
                            Text(
                                text = "(${successState.tokenCount} tokens)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        Text(
                            text = successState.reply,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        val totalSec = String.format(Locale.US, "%.2f", successState.totalMs / 1000.0)
                        Text(
                            text = "TTFT: ${successState.ttftMs} ms · Total: $totalSec s",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showModal = false }) {
                        Text(text = stringResource(R.string.action_close))
                    }
                }
            )
        }
    }
}

@Preview(showSystemUi = true)
@Composable
fun BakingScreenPreview() {
    BakingScreen()
}
