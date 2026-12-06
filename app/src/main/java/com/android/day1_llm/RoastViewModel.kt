package com.android.day1_llm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RoastCardResult(
    val code: String,
    val roast: String,
    val fix: String,
    val score: String,
    val rawResponse: String,
)

sealed interface RoastUiState {
    data object Initial : RoastUiState
    data object Loading : RoastUiState
    data class Success(val result: RoastCardResult) : RoastUiState
    data class Error(val message: String) : RoastUiState
}

class RoastViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<RoastUiState>(RoastUiState.Initial)
    val uiState: StateFlow<RoastUiState> = _uiState.asStateFlow()

    fun roastCode(code: String, style: Style) {
        if (code.isBlank()) return
        _uiState.value = RoastUiState.Loading

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val model = modelFor(style)
                val response = model.generateContent(code)
                val replyText = response.text.orEmpty()
                val parsed = parseRoastResponse(code, replyText)
                _uiState.value = RoastUiState.Success(parsed)
            } catch (e: Exception) {
                _uiState.value = RoastUiState.Error(e.localizedMessage ?: "Unknown error occurred")
            }
        }
    }
}

fun parseRoastResponse(code: String, rawText: String): RoastCardResult {
    var roast = ""
    val fixLines = mutableListOf<String>()
    var score = ""

    val lines = rawText.lines()
    var capturingFix = false

    for (line in lines) {
        val trimmed = line.trim()
        when {
            trimmed.startsWith("Roast:", ignoreCase = true) -> {
                roast = trimmed.substringAfter("Roast:").trim()
                capturingFix = false
            }
            trimmed.startsWith("Fix:", ignoreCase = true) -> {
                val content = trimmed.substringAfter("Fix:").trim()
                if (content.isNotEmpty()) fixLines.add(content)
                capturingFix = true
            }
            trimmed.startsWith("Score:", ignoreCase = true) -> {
                score = trimmed.substringAfter("Score:").trim()
                capturingFix = false
            }
            capturingFix -> {
                if (trimmed.isNotBlank()) {
                    fixLines.add(trimmed)
                }
            }
        }
    }

    if (roast.isBlank()) {
        roast = rawText.trim()
    }

    return RoastCardResult(
        code = code,
        roast = roast,
        fix = fixLines.joinToString("\n").trim(),
        score = score.ifBlank { "Score: N/A" },
        rawResponse = rawText,
    )
}
