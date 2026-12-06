package com.android.day1_llm

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class WordProbability(
    val word: String,
    val rawProbability: Double,
    val finalProbability: Double?,
    val isKept: Boolean
)

data class SamplerUiState(
    val temperature: Float = 1.0f,
    val topK: Int = 6,
    val topP: Float = 1.0f,
    val wordProbabilities: List<WordProbability> = emptyList(),
    val pickCounts: Map<String, Int> = emptyMap()
)

class SamplerViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SamplerUiState())
    val uiState: StateFlow<SamplerUiState> = _uiState.asStateFlow()

    init {
        recalculate()
    }

    fun setTemperature(temp: Float) {
        _uiState.update { it.copy(temperature = temp) }
        recalculate()
    }

    fun setTopK(k: Int) {
        _uiState.update { it.copy(topK = k) }
        recalculate()
    }

    fun setTopP(p: Float) {
        _uiState.update { it.copy(topP = p) }
        recalculate()
    }

    fun pick20Words() {
        val currentState = _uiState.value
        val allWords = probabilities(scores, currentState.temperature.toDouble())
        val kept = shortlist(allWords, currentState.topK, currentState.topP.toDouble())

        val picks = List(20) { pick(kept) }
        val counts = picks.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }
            .associate { it.key to it.value }

        _uiState.update { it.copy(pickCounts = counts) }
    }

    fun reset() {
        _uiState.value = SamplerUiState()
        recalculate()
    }

    private fun recalculate() {
        _uiState.update { currentState ->
            val allWords = probabilities(scores, currentState.temperature.toDouble())
            val kept = shortlist(allWords, currentState.topK, currentState.topP.toDouble())
            val keptMap = kept.toMap()

            val wordProbs = allWords.map { (word, rawP) ->
                val finalP = keptMap[word]
                WordProbability(
                    word = word,
                    rawProbability = rawP,
                    finalProbability = finalP,
                    isKept = finalP != null
                )
            }

            currentState.copy(wordProbabilities = wordProbs)
        }
    }
}
