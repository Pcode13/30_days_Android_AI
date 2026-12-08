package com.android.day1_llm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

class InterviewViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(MockInterviewerUiState())
    val uiState: StateFlow<MockInterviewerUiState> = _uiState.asStateFlow()

    private var interviewInstance: Interview? = null
    private var activeTopic: String = "Compose"
    private var activeLevel: String = "Mid"

    fun onTopicToggle(topic: String) {
        _uiState.update { state ->
            val updated = if (state.selectedTopics.contains(topic)) {
                if (state.selectedTopics.size > 1) state.selectedTopics - topic else state.selectedTopics
            } else {
                state.selectedTopics + topic
            }
            state.copy(selectedTopics = updated)
        }
    }

    fun onLevelSelect(level: String) {
        _uiState.update { state ->
            state.copy(selectedLevel = level)
        }
    }

    fun onInputChange(text: String) {
        _uiState.update { it.copy(answerInputText = text) }
    }

    fun startInterview() {
        val selectedTopic = _uiState.value.selectedTopics.firstOrNull() ?: "Compose"
        val selectedLevel = _uiState.value.selectedLevel
        activeTopic = selectedTopic
        activeLevel = selectedLevel

        val model = modelFor(selectedTopic, selectedLevel)
        interviewInstance = Interview(model)

        _uiState.update {
            it.copy(
                currentScreen = Screen.Interview,
                currentQuestionIndex = 1,
                messages = emptyList(),
                tokenMeterBars = emptyList(),
                totalInputTokens = 0,
                totalOutputTokens = 0,
                totalUsd = 0.0,
                tokenUsageText = "0 tokens · $0.0000",
                isWaitingForResponse = true,
                hasError = false,
                errorMessage = null,
                answerInputText = ""
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val interview = interviewInstance ?: return@launch
                val response = interview.ask("I'm ready. Ask question 1.", Memory.FULL)
                interview.remember("I'm ready. Ask question 1.", response)

                val usage = response.usage()
                val q1Content = response.text.orEmpty()
                val q1Message = ChatMessage(
                    id = System.currentTimeMillis().toString(),
                    sender = MessageSender.INTERVIEWER,
                    content = q1Content
                )

                _uiState.update { state ->
                    val (newTotalIn, newTotalOut, newUsd, newText, newBars) = processUsage(state, usage)
                    state.copy(
                        messages = state.messages + q1Message,
                        totalInputTokens = newTotalIn,
                        totalOutputTokens = newTotalOut,
                        totalUsd = newUsd,
                        tokenUsageText = newText,
                        tokenMeterBars = newBars,
                        isWaitingForResponse = false,
                        hasError = false
                    )
                }
            } catch (e: Throwable) {
                if (e is CancellationException && e !is TimeoutCancellationException) throw e
                _uiState.update { state ->
                    state.copy(
                        isWaitingForResponse = false,
                        hasError = true,
                        errorMessage = e.localizedMessage ?: "Header/API timed out or failed to connect. Please retry."
                    )
                }
            }
        }
    }

    fun submitAnswer() {
        val answer = _uiState.value.answerInputText.trim()
        if (answer.isBlank()) return

        val currentQ = _uiState.value.currentQuestionIndex
        val userMsg = ChatMessage(
            id = System.currentTimeMillis().toString(),
            sender = MessageSender.USER,
            content = answer
        )

        _uiState.update { state ->
            state.copy(
                messages = state.messages + userMsg,
                answerInputText = "",
                isWaitingForResponse = true,
                hasError = false,
                errorMessage = null
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            val interview = interviewInstance ?: return@launch
            if (currentQ < 5) {
                val promptText = "Answer $currentQ of 5: $answer"
                try {
                    val response = interview.ask(promptText, Memory.FULL)
                    // Call remember() ONLY on success
                    interview.remember(promptText, response)

                    val usage = response.usage()
                    val replyContent = response.text.orEmpty()
                    val replyMsg = ChatMessage(
                        id = System.currentTimeMillis().toString(),
                        sender = MessageSender.INTERVIEWER,
                        content = replyContent
                    )

                    _uiState.update { state ->
                        val (newTotalIn, newTotalOut, newUsd, newText, newBars) = processUsage(state, usage)
                        state.copy(
                            currentQuestionIndex = currentQ + 1,
                            messages = state.messages + replyMsg,
                            totalInputTokens = newTotalIn,
                            totalOutputTokens = newTotalOut,
                            totalUsd = newUsd,
                            tokenUsageText = newText,
                            tokenMeterBars = newBars,
                            isWaitingForResponse = false,
                            hasError = false
                        )
                    }
                } catch (e: Throwable) {
                    if (e is CancellationException && e !is TimeoutCancellationException) throw e
                    // On error: keep typed answer for retry and do NOT call remember()
                    _uiState.update { state ->
                        state.copy(
                            isWaitingForResponse = false,
                            hasError = true,
                            errorMessage = e.localizedMessage ?: "Header/API request timed out. Please retry.",
                            answerInputText = answer
                        )
                    }
                }
            } else {
                // Final answer (Answer 5 of 5): Ask twice with FULL and LAST_3, do NOT call remember() on either
                val promptText = "Answer 5 of 5: $answer"
                try {
                    val fullResponse = interview.ask(promptText, Memory.FULL)
                    val shortResponse = interview.ask(promptText, Memory.LAST_3)

                    val fullUsage = fullResponse.usage()
                    val shortUsage = shortResponse.usage()

                    val parsedFull = parseScorecard(fullResponse.text.orEmpty())
                    val parsedShort = parseScorecard(shortResponse.text.orEmpty())

                    val fullTokensText = "${fullUsage.input} tokens · $${formatUsd(fullUsage.usd)}"
                    val shortTokensText = "${shortUsage.input} tokens · $${formatUsd(shortUsage.usd)}"

                    val scorecard = ScorecardData(
                        score = parsedFull.score,
                        maxScore = 10,
                        strongestAnswerTitle = "Strongest answer",
                        strongestAnswerText = parsedFull.strongestText,
                        weakestAnswerTitle = "Weakest answer",
                        weakestAnswerText = parsedFull.weakestText,
                        studyNextTitle = "Study next",
                        studyNextText = parsedFull.studyNextText,
                        fullMemoryScore = "${parsedFull.score}/10",
                        fullMemoryTokens = fullTokensText,
                        last3TurnsScore = "${parsedShort.score}/10",
                        last3TurnsTokens = shortTokensText,
                        rawText = fullResponse.text.orEmpty()
                    )

                    _uiState.update { state ->
                        val (in1, out1, usd1, text1, bars1) = processUsage(state, fullUsage)
                        val (in2, out2, usd2, text2, bars2) = processUsage(
                            state.copy(
                                totalInputTokens = in1,
                                totalOutputTokens = out1,
                                totalUsd = usd1,
                                tokenUsageText = text1,
                                tokenMeterBars = bars1
                            ),
                            shortUsage
                        )

                        state.copy(
                            currentScreen = Screen.Scorecard,
                            scorecardData = scorecard,
                            totalInputTokens = in2,
                            totalOutputTokens = out2,
                            totalUsd = usd2,
                            tokenUsageText = text2,
                            tokenMeterBars = bars2,
                            isWaitingForResponse = false,
                            hasError = false
                        )
                    }
                } catch (e: Throwable) {
                    if (e is CancellationException && e !is TimeoutCancellationException) throw e
                    _uiState.update { state ->
                        state.copy(
                            isWaitingForResponse = false,
                            hasError = true,
                            errorMessage = e.localizedMessage ?: "Header/API request timed out. Please retry.",
                            answerInputText = answer
                        )
                    }
                }
            }
        }
    }

    fun retry() {
        if (_uiState.value.messages.isEmpty() || (_uiState.value.messages.size == 1 && _uiState.value.messages.first().sender == MessageSender.USER)) {
            startInterview()
        } else {
            submitAnswer()
        }
    }

    fun resetToSetup() {
        _uiState.update {
            it.copy(
                currentScreen = Screen.Setup,
                messages = emptyList(),
                answerInputText = "",
                isWaitingForResponse = false,
                hasError = false,
                errorMessage = null
            )
        }
    }

    private fun processUsage(
        state: MockInterviewerUiState,
        usage: Usage
    ): TupleUsage {
        val newIn = state.totalInputTokens + usage.input
        val newOut = state.totalOutputTokens + usage.output
        val newUsd = state.totalUsd + usage.usd
        val text = "$newIn tokens · $${formatUsd(newUsd)}"

        val newBarSize = if (usage.input > 0) (usage.input / 2000f).coerceIn(0.2f, 1.0f) else 0.2f
        val newBars = (state.tokenMeterBars + newBarSize).takeLast(6)

        return TupleUsage(newIn, newOut, newUsd, text, newBars)
    }

    private fun formatUsd(amount: Double): String {
        return String.format(Locale.US, "%.4f", amount)
    }

    private fun parseScorecard(rawText: String): ParsedScoreResult {
        var score = 7
        var strongest = ""
        var weakest = ""
        var studyNext = ""

        for (line in rawText.lines()) {
            val trimmed = line.trim()
            when {
                trimmed.startsWith("Score:", ignoreCase = true) -> {
                    val str = trimmed.substringAfter("Score:").trim()
                    Regex("""(\d+)""").find(str)?.let { match ->
                        score = match.groupValues[1].toIntOrNull()?.coerceIn(0, 10) ?: 7
                    }
                }
                trimmed.startsWith("Strongest:", ignoreCase = true) -> {
                    strongest = trimmed.substringAfter("Strongest:").trim()
                }
                trimmed.startsWith("Weakest:", ignoreCase = true) -> {
                    weakest = trimmed.substringAfter("Weakest:").trim()
                }
                trimmed.startsWith("Study next:", ignoreCase = true) -> {
                    studyNext = trimmed.substringAfter("Study next:").trim()
                }
            }
        }

        if (strongest.isBlank()) strongest = rawText.ifBlank { "Clear explanations throughout the session." }
        if (weakest.isBlank()) weakest = "Could provide deeper architectural trade-off details."
        if (studyNext.isBlank()) studyNext = "Kotlin Coroutines & Jetpack Compose State Management"

        return ParsedScoreResult(
            score = score,
            strongestText = strongest,
            weakestText = weakest,
            studyNextText = studyNext
        )
    }

    private data class TupleUsage(
        val totalIn: Int,
        val totalOut: Int,
        val usd: Double,
        val text: String,
        val bars: List<Float>
    )

    private data class ParsedScoreResult(
        val score: Int,
        val strongestText: String,
        val weakestText: String,
        val studyNextText: String
    )
}
