package com.android.day1_llm

enum class MessageSender {
    INTERVIEWER,
    USER
}

data class ChatMessage(
    val id: String,
    val sender: MessageSender,
    val content: String,
    val timestamp: String = ""
)

sealed interface Screen {
    data object Setup : Screen
    data object Interview : Screen
    data object Scorecard : Screen
}

data class ScorecardData(
    val score: Int = 7,
    val maxScore: Int = 10,
    val strongestAnswerTitle: String = "Strongest answer",
    val strongestAnswerText: String = "Clear explanation of remember and rememberSaveable.",
    val weakestAnswerTitle: String = "Weakest answer",
    val weakestAnswerText: String = "Could detail custom Saver implementations.",
    val studyNextTitle: String = "Study next",
    val studyNextText: String = "Flow operators (flatMapLatest, combine).",
    val fullMemoryScore: String = "7/10",
    val fullMemoryTokens: String = "1,240 tokens · $0.0009",
    val last3TurnsScore: String = "8/10",
    val last3TurnsTokens: String = "520 tokens · $0.0004",
    val rawText: String? = null
)

data class MockInterviewerUiState(
    val currentScreen: Screen = Screen.Setup,
    val availableTopics: List<String> = FakeInterview.topics,
    val availableLevels: List<String> = FakeInterview.levels,
    val selectedTopics: Set<String> = setOf("Compose"),
    val selectedLevel: String = "Mid",
    val currentQuestionIndex: Int = 3,
    val totalQuestions: Int = 5,
    val tokenMeterBars: List<Float> = FakeInterview.sampleTokenMeterBars,
    val totalInputTokens: Int = 1240,
    val totalOutputTokens: Int = 350,
    val totalUsd: Double = 0.0009,
    val tokenUsageText: String = FakeInterview.totalTokensText,
    val messages: List<ChatMessage> = FakeInterview.initialMessages,
    val answerInputText: String = "",
    val isWaitingForResponse: Boolean = true,
    val hasError: Boolean = false,
    val errorMessage: String? = null,
    val scorecardData: ScorecardData = FakeInterview.defaultScorecard
)
