package com.focusguard.app.domain.puzzle

import androidx.compose.runtime.Composable
import com.focusguard.app.domain.model.Difficulty
import com.focusguard.app.domain.model.Puzzle

enum class PuzzleType { CHESS, MATH, RANDOM }

class PuzzleManager {

    private val mathProvider = MathPuzzleProvider()
    private val chessProvider = ChessPuzzleProvider()

    fun getProvider(type: PuzzleType): PuzzleProvider = when (type) {
        PuzzleType.CHESS -> chessProvider
        PuzzleType.MATH -> mathProvider
        PuzzleType.RANDOM -> if ((0..1).random() == 0) mathProvider else chessProvider
    }

    fun generatePuzzle(type: PuzzleType, difficulty: Difficulty): Puzzle {
        return getProvider(type).generatePuzzle(difficulty)
    }

    fun checkAnswer(puzzle: Puzzle, answer: String): Boolean {
        val provider = when (puzzle.type) {
            "CHESS" -> chessProvider
            "MATH" -> mathProvider
            else -> mathProvider
        }
        return provider.checkAnswer(puzzle, answer)
    }

    @Composable
    fun PuzzleUI(puzzle: Puzzle, onSolved: () -> Unit) {
        val provider: PuzzleProvider = when (puzzle.type) {
            "CHESS" -> chessProvider
            "MATH" -> mathProvider
            else -> mathProvider
        }
        provider.PuzzleUI(puzzle = puzzle, onSolved = onSolved)
    }
}
