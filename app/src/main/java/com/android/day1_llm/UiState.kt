package com.android.day1_llm

sealed interface UiState {
    data object Initial : UiState
    data object Loading : UiState
    data class Success(val reply: String, val tokenCount: Int) : UiState
    data class Error(val errorMessage: String) : UiState
}
