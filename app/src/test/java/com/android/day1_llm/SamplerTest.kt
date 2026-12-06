package com.android.day1_llm

import org.junit.Assert.assertEquals
import org.junit.Test

class SamplerTest {

    @Test
    fun probabilities_addUpToOne() {
        val temperatures = listOf(0.1, 0.5, 1.0, 1.5, 2.0)
        for (temp in temperatures) {
            val probs = probabilities(scores, temp)
            val sum = probs.sumOf { it.second }
            assertEquals(1.0, sum, 1e-6)
        }
    }

    @Test
    fun topK1_alwaysPicksFlexible() {
        val allWords = probabilities(scores, temperature = 1.0)
        val kept = shortlist(allWords, topK = 1, topP = 1.0)

        assertEquals(1, kept.size)
        assertEquals("flexible", kept.first().first)

        repeat(100) {
            val pickedWord = pick(kept)
            assertEquals("flexible", pickedWord)
        }
    }
}
