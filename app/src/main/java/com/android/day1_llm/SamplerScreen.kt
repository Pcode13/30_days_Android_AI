package com.android.day1_llm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SamplerScreen(
    modifier: Modifier = Modifier,
    viewModel: SamplerViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "The best thing about Android is that it's ___",
            style = MaterialTheme.typography.titleMedium,
        )

        LabeledSlider(
            label = "Temperature",
            valueText = String.format(Locale.US, "%.1f", uiState.temperature),
            value = uiState.temperature,
            range = 0.1f..2.0f,
            steps = 18
        ) {
            viewModel.setTemperature(it)
        }

        LabeledSlider(
            label = "Top-K",
            valueText = uiState.topK.toString(),
            value = uiState.topK.toFloat(),
            range = 1.0f..6.0f,
            steps = 4
        ) {
            viewModel.setTopK(it.roundToInt())
        }

        LabeledSlider(
            label = "Top-P",
            valueText = String.format(Locale.US, "%.2f", uiState.topP),
            value = uiState.topP,
            range = 0.1f..1.0f,
            steps = 17
        ) {
            viewModel.setTopP(it)
        }

        Spacer(Modifier.height(8.dp))

        uiState.wordProbabilities.forEach { item ->
            val prob = item.finalProbability ?: item.rawProbability
            WordBar(
                word = item.word,
                probability = prob,
                isKept = item.isKept
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { viewModel.pick20Words() }) {
                Text("Pick 20 words")
            }
            OutlinedButton(onClick = { viewModel.reset() }) {
                Text("Reset")
            }
        }

        if (uiState.pickCounts.isNotEmpty()) {
            Text("20 picks:", style = MaterialTheme.typography.titleSmall)
            uiState.pickCounts.forEach { (word, count) ->
                Text("$word × $count")
            }
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(label, Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps
        )
    }
}

@Composable
fun WordBar(
    word: String,
    probability: Double,
    isKept: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = word,
            modifier = Modifier.width(100.dp),
            color = if (isKept) Color.Unspecified else Color.Gray,
            textDecoration = if (isKept) null else TextDecoration.LineThrough,
        )
        LinearProgressIndicator(
            progress = { probability.toFloat() },
            modifier = Modifier
                .weight(1f)
                .height(12.dp),
            color = if (isKept) MaterialTheme.colorScheme.primary else Color.LightGray,
        )
        Text(
            text = if (isKept) "${(probability * 100).roundToInt()}%" else "cut",
            modifier = Modifier.width(56.dp),
            textAlign = TextAlign.End,
        )
    }
}

@Preview(showSystemUi = true)
@Composable
fun SamplerScreenPreview() {
    SamplerScreen()
}
