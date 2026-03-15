package com.focusguard.app.domain.puzzle

import androidx.compose.runtime.Composable
import com.focusguard.app.domain.model.Difficulty
import com.focusguard.app.domain.model.Puzzle

interface PuzzleProvider {
    val name: String
    val description: String
    fun generatePuzzle(difficulty: Difficulty): Puzzle
    fun checkAnswer(puzzle: Puzzle, answer: String): Boolean

    @Composable
    fun PuzzleUI(puzzle: Puzzle, onSolved: () -> Unit)
}
