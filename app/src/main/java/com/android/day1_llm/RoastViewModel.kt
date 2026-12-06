package com.android.day1_llm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.ai.GenerativeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ParsedRoast(
    val code: String = "",
    val roast: String = "",
    val fix: String = "",
    val score: Int? = null,
    val isParsed: Boolean = false,
    val rawText: String = "",
)

sealed interface RoastUiState {
    data object Initial : RoastUiState
    data class Streaming(val parsed: ParsedRoast) : RoastUiState
    data class Success(val parsed: ParsedRoast) : RoastUiState
    data class Error(val message: String) : RoastUiState
}

class RoastViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<RoastUiState>(RoastUiState.Initial)
    val uiState: StateFlow<RoastUiState> = _uiState.asStateFlow()

    private val plainModel by lazy { modelFor(Style.PLAIN) }
    private val personaModel by lazy { modelFor(Style.PERSONA) }
    private val examplesModel by lazy { modelFor(Style.EXAMPLES) }

    private var streamingJob: Job? = null

    private fun getModel(style: Style): GenerativeModel = when (style) {
        Style.PLAIN -> plainModel
        Style.PERSONA -> personaModel
        Style.EXAMPLES -> examplesModel
    }

    fun roastCode(code: String, style: Style) {
        if (code.isBlank()) return
        streamingJob?.cancel()

        streamingJob = viewModelScope.launch(Dispatchers.IO) {
            var accumulatedText = ""
            try {
                _uiState.value = RoastUiState.Streaming(
                    ParsedRoast(code = code, rawText = ""),
                )

                val model = getModel(style)
                model.generateContentStream(code).collect { chunk ->
                    accumulatedText += chunk.text.orEmpty()
                    val parsed = parseRoastStream(code, accumulatedText)
                    _uiState.value = RoastUiState.Streaming(parsed)
                }

                val finalParsed = parseRoastStream(code, accumulatedText)
                _uiState.value = RoastUiState.Success(finalParsed)
            } catch (e: Exception) {
                _uiState.value = RoastUiState.Error(
                    e.localizedMessage ?: "An error occurred while roasting code",
                )
            }
        }
    }
}

fun parseRoastStream(code: String, rawText: String): ParsedRoast {
    var roast = ""
    val fixLines = mutableListOf<String>()
    var scoreInt: Int? = null
    var hasLabels = false

    val lines = rawText.lines()
    var capturingFix = false

    for (line in lines) {
        val trimmed = line.trim()
        when {
            trimmed.startsWith("Roast:", ignoreCase = true) -> {
                hasLabels = true
                roast = trimmed.substringAfter("Roast:").trim()
                capturingFix = false
            }
            trimmed.startsWith("Fix:", ignoreCase = true) -> {
                hasLabels = true
                val content = trimmed.substringAfter("Fix:").trim()
                if (content.isNotEmpty()) fixLines.add(content)
                capturingFix = true
            }
            trimmed.startsWith("Score:", ignoreCase = true) -> {
                hasLabels = true
                val scoreStr = trimmed.substringAfter("Score:").trim()
                Regex("""(\d+)""").find(scoreStr)?.let { match ->
                    scoreInt = match.groupValues[1].toIntOrNull()?.coerceIn(0, 10)
                }
                capturingFix = false
            }
            capturingFix -> {
                if (trimmed.isNotBlank()) {
                    fixLines.add(line)
                }
            }
        }
    }

    if (!hasLabels) {
        return ParsedRoast(
            code = code,
            rawText = rawText,
            isParsed = false,
        )
    }

    return ParsedRoast(
        code = code,
        roast = roast.ifBlank { rawText },
        fix = fixLines.joinToString("\n").trim(),
        score = scoreInt,
        isParsed = true,
        rawText = rawText,
    )
}
