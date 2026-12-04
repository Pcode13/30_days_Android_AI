package com.android.day1_llm

sealed interface UiState {
    data object Initial : UiState

    data class Loading(
        val reply: String = "",
        val tokenCount: Int = 0,
        val ttftMs: Long? = null,
        val totalMs: Long = 0L
    ) : UiState

    data class Success(
        val reply: String,
        val tokenCount: Int = 0,
        val ttftMs: Long = 0L,
        val totalMs: Long = 0L,
        val cancelled: Boolean = false
    ) : UiState

    data class Error(
        val message: String,
        val reply: String = ""
    ) : UiState
}
