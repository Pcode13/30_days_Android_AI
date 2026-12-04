package com.android.day1_llm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.TimeSource

class BakingViewModel : ViewModel() {
    private val _uiState: MutableStateFlow<UiState> = MutableStateFlow(UiState.Initial)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val model = Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel("gemini-3.5-flash-lite")

    private var streamingJob: Job? = null

    fun sendPrompt(prompt: String) {
        if (prompt.isBlank()) return
        if (streamingJob?.isActive == true) return

        streamingJob = viewModelScope.launch(Dispatchers.IO) {
            var reply = ""
            var ttft: Duration? = null
            var total: Duration = Duration.ZERO
            var tokenCount = 0

            try {
                try {
                    tokenCount = model.countTokens(prompt).totalTokens
                } catch (_: Exception) {
                    tokenCount = 0
                }

                val start = TimeSource.Monotonic.markNow()

                _uiState.value = UiState.Loading(
                    reply = "",
                    tokenCount = tokenCount,
                    ttftMs = null,
                    totalMs = 0L
                )

                model.generateContentStream(prompt).collect { chunk ->
                    if (ttft == null) {
                        ttft = start.elapsedNow()
                    }
                    reply += chunk.text.orEmpty()
                    total = start.elapsedNow()

                    _uiState.value = UiState.Loading(
                        reply = reply,
                        tokenCount = tokenCount,
                        ttftMs = ttft?.inWholeMilliseconds,
                        totalMs = total.inWholeMilliseconds
                    )
                }

                total = start.elapsedNow()
                _uiState.value = UiState.Success(
                    reply = reply,
                    tokenCount = tokenCount,
                    ttftMs = ttft?.inWholeMilliseconds ?: total.inWholeMilliseconds,
                    totalMs = total.inWholeMilliseconds,
                    cancelled = false
                )
            } catch (e: CancellationException) {
                _uiState.value = UiState.Success(
                    reply = reply,
                    tokenCount = tokenCount,
                    ttftMs = ttft?.inWholeMilliseconds ?: 0L,
                    totalMs = total.inWholeMilliseconds,
                    cancelled = true
                )
                throw e
            } catch (e: Exception) {
                _uiState.value = UiState.Error(
                    message = e.localizedMessage ?: "Unknown error occurred",
                    reply = reply
                )
            }
        }
    }

    fun cancelGeneration() {
        streamingJob?.cancel()
        streamingJob = null
    }
}
