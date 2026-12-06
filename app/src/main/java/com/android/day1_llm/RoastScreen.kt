package com.android.day1_llm

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@Composable
fun RoastScreen(
    modifier: Modifier = Modifier,
    viewModel: RoastViewModel = viewModel(),
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()

    var codeInput by rememberSaveable {
        mutableStateOf(
            """fun loadUsers() {
    Thread.sleep(5000) // wait for the API
    textView.text = users!!.toString()
}"""
        )
    }

    var selectedStyle by remember { mutableStateOf(Style.EXAMPLES) }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "🔥 Roast My Code",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )

            Text(
                text = "Select Persona Style:",
                style = MaterialTheme.typography.titleMedium,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedStyle == Style.PLAIN,
                    onClick = { selectedStyle = Style.PLAIN },
                    label = { Text("Plain") },
                )
                FilterChip(
                    selected = selectedStyle == Style.PERSONA,
                    onClick = { selectedStyle = Style.PERSONA },
                    label = { Text("Persona") },
                )
                FilterChip(
                    selected = selectedStyle == Style.EXAMPLES,
                    onClick = { selectedStyle = Style.EXAMPLES },
                    label = { Text("Persona + examples") },
                )
            }

            OutlinedTextField(
                value = codeInput,
                onValueChange = { codeInput = it },
                label = { Text("Paste your Kotlin code here") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                maxLines = 10,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace
                ),
            )

            Button(
                onClick = {
                    if (codeInput.isNotBlank()) {
                        viewModel.roastCode(codeInput, selectedStyle)
                    }
                },
                enabled = (codeInput.isNotBlank()) && (uiState !is RoastUiState.Streaming),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (uiState is RoastUiState.Streaming) "Roasting..." else "Roast me 🔥"
                )
            }

            when (val state = uiState) {
                is RoastUiState.Initial -> {}

                is RoastUiState.Streaming -> {
                    val parsed = state.parsed
                    if (parsed.rawText.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        RoastCardContainer(
                            parsed = parsed,
                            context = context,
                            coroutineScope = coroutineScope,
                            isStreaming = true,
                        )
                    }
                }

                is RoastUiState.Success -> {
                    RoastCardContainer(
                        parsed = state.parsed,
                        context = context,
                        coroutineScope = coroutineScope,
                        isStreaming = false,
                    )
                }

                is RoastUiState.Error -> {
                    Text(
                        text = "Error: ${state.message}",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun RoastCardContainer(
    parsed: ParsedRoast,
    context: android.content.Context,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    isStreaming: Boolean,
) {
    val graphicsLayer = rememberGraphicsLayer()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoastCard(
            parsed = parsed,
            graphicsLayer = graphicsLayer,
        )

        OutlinedButton(
            onClick = {
                coroutineScope.launch {
                    try {
                        val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                        val imagesDir = File(context.cacheDir, "images").apply { mkdirs() }
                        val imageFile = File(imagesDir, "roast_card.png")
                        FileOutputStream(imageFile).use { out ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                        val contentUri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            imageFile
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, contentUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Roast Card"))
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            },
            enabled = !isStreaming,
            modifier = Modifier.align(Alignment.End),
        ) {
            Text("Share Card 🚀")
        }
    }
}

@Composable
fun RoastCard(
    parsed: ParsedRoast,
    graphicsLayer: androidx.compose.ui.graphics.layer.GraphicsLayer,
    modifier: Modifier = Modifier,
) {
    val animatedScore by animateIntAsState(
        targetValue = parsed.score ?: 0,
        animationSpec = tween(durationMillis = 1000),
        label = "scoreAnimation",
    )

    val scoreColor = when (animatedScore) {
        in 0..4 -> Color(0xFFE53935)
        in 5..7 -> Color(0xFFFFA000)
        else -> Color(0xFF4CAF50)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .drawWithContent {
                graphicsLayer.record {
                    this@drawWithContent.drawContent()
                }
                drawContent()
            },
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E1E1E)
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = parsed.code,
                fontFamily = FontFamily.Monospace,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
                color = Color(0xFFD4D4D4),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF2D2D2D))
                    .padding(12.dp),
            )

            if (parsed.isParsed) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = parsed.roast,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                    )

                    if (parsed.score != null) {
                        Text(
                            text = "$animatedScore/10",
                            fontSize = 44.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scoreColor,
                        )
                    }
                }

                if (parsed.fix.isNotBlank()) {
                    Text(
                        text = "Fix:",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF81E6D9),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF2D3748))
                            .padding(12.dp),
                    ) {
                        Text(
                            text = parsed.fix,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF81E6D9),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            } else {
                Text(
                    text = parsed.rawText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Roasted by my own AI app · #31DaysOfAndroidAI",
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
            )
        }
    }
}

@Preview(showSystemUi = true)
@Composable
fun RoastScreenPreview() {
    RoastScreen()
}
