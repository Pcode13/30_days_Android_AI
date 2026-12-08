package com.android.day1_llm

object FakeInterview {
    val topics = listOf("Compose", "Coroutines", "Architecture", "Performance", "Testing")
    val levels = listOf("Junior", "Mid", "Senior")

    val sampleTokenMeterBars = listOf(0.25f, 0.45f, 0.70f, 0.55f, 0.85f)
    val totalTokensText = "1,240 tokens · $0.0009"

    val initialMessages = listOf(
        ChatMessage(
            id = "1",
            sender = MessageSender.INTERVIEWER,
            content = "Welcome to your Android interview! Let's start with state management in Jetpack Compose. Can you explain the difference between `remember` and `rememberSaveable`?",
            timestamp = "10:00 AM"
        ),
        ChatMessage(
            id = "2",
            sender = MessageSender.USER,
            content = "`remember` retains state across recompositions, while `rememberSaveable` also survives configuration changes like screen rotations by saving state to a Bundle.",
            timestamp = "10:01 AM"
        ),
        ChatMessage(
            id = "3",
            sender = MessageSender.INTERVIEWER,
            content = "Great answer! Next, how do Kotlin Coroutines handle structured concurrency when a child coroutine fails?",
            timestamp = "10:02 AM"
        ),
        ChatMessage(
            id = "4",
            sender = MessageSender.USER,
            content = "In structured concurrency, if a child coroutine fails with an exception other than CancellationException, it cancels its parent, which in turn cancels all other children in that CoroutineScope.",
            timestamp = "10:03 AM"
        ),
        ChatMessage(
            id = "5",
            sender = MessageSender.INTERVIEWER,
            content = "Question 3 of 5: How do you optimize LazyColumn recompositions when displaying a large list of dynamic items?",
            timestamp = "10:04 AM"
        )
    )

    val defaultScorecard = ScorecardData(
        score = 7,
        maxScore = 10,
        strongestAnswerTitle = "Strongest answer",
        strongestAnswerText = "Clear explanation of remember and rememberSaveable.",
        weakestAnswerTitle = "Weakest answer",
        weakestAnswerText = "Could detail custom Saver implementations.",
        studyNextTitle = "Study next",
        studyNextText = "Flow operators (flatMapLatest, combine).",
        fullMemoryScore = "7/10",
        fullMemoryTokens = "1,240 tokens · $0.0009",
        last3TurnsScore = "8/10",
        last3TurnsTokens = "520 tokens · $0.0004"
    )
}
