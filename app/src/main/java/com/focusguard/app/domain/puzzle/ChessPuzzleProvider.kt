package com.focusguard.app.domain.puzzle

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusguard.app.domain.model.Difficulty
import com.focusguard.app.domain.model.Puzzle
import com.focusguard.app.ui.components.ChessBoard
import com.focusguard.app.ui.components.applyChessMove
import com.focusguard.app.ui.components.parseFenToBoard
import com.focusguard.app.ui.components.squareName
import java.util.UUID

class ChessPuzzleProvider : PuzzleProvider {

    override val name = "Chess Puzzle"
    override val description = "Solve a chess puzzle to proceed"

    private val staticPuzzles = listOf(
        Triple(
            "r1bqkb1r/pppp1ppp/2n2n2/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4",
            listOf("f3g5"),
            Difficulty.EASY
        ),
        Triple(
            "rnbqkbnr/ppp2ppp/8/3pp3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq d6 0 3",
            listOf("f1b5"),
            Difficulty.MEDIUM
        ),
        Triple(
            "r2qkb1r/ppp2ppp/2np1n2/1B2p3/3PP3/2N2N2/PPP2PPP/R1BQK2R b KQkq - 0 6",
            listOf("a7a6", "b5a4"),
            Difficulty.HARD
        )
    )

    override fun generatePuzzle(difficulty: Difficulty): Puzzle {
        val puzzleOptions = staticPuzzles.filter { it.third == difficulty }
        val selected = puzzleOptions.randomOrNull() ?: staticPuzzles.first()
        return Puzzle(
            id = UUID.randomUUID().toString(),
            type = "CHESS",
            data = mapOf(
                "fen" to selected.first,
                "solution" to selected.second,
                "currentMoveIndex" to 0
            ),
            difficulty = selected.third
        )
    }

    override fun checkAnswer(puzzle: Puzzle, answer: String): Boolean {
        @Suppress("UNCHECKED_CAST")
        val solution = puzzle.data["solution"] as? List<String> ?: return false
        val moveIndex = puzzle.data["currentMoveIndex"] as? Int ?: 0
        return moveIndex < solution.size && solution[moveIndex] == answer
    }

    @Composable
    override fun PuzzleUI(puzzle: Puzzle, onSolved: () -> Unit) {
        val fen = puzzle.data["fen"] as? String ?: return
        @Suppress("UNCHECKED_CAST")
        val solution = puzzle.data["solution"] as? List<String> ?: return

        var boardState by remember { mutableStateOf(parseFenToBoard(fen)) }
        var selectedSquare by remember { mutableStateOf<Pair<Int, Int>?>(null) }
        var currentMoveIndex by remember { mutableStateOf(0) }
        var statusMessage by remember { mutableStateOf("Find the best move!") }
        var isWrongMove by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Chess Puzzle",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            Text(
                text = statusMessage,
                fontSize = 14.sp,
                color = if (isWrongMove) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            ChessBoard(
                boardState = boardState,
                selectedSquare = selectedSquare,
                onSquareTap = { row, col ->
                    val piece = boardState[row][col]
                    if (selectedSquare == null) {
                        // First tap: select a piece
                        if (piece != '.' && piece != ' ') {
                            selectedSquare = Pair(row, col)
                            isWrongMove = false
                            statusMessage = "Selected ${squareName(row, col)} — tap destination"
                        }
                    } else {
                        val from = selectedSquare!!
                        if (from == Pair(row, col)) {
                            // Tapped the same square: deselect
                            selectedSquare = null
                            statusMessage = "Find the best move!"
                        } else {
                            val move = squareName(from.first, from.second) + squareName(row, col)
                            if (currentMoveIndex < solution.size && solution[currentMoveIndex] == move) {
                                // Correct player move
                                boardState = applyChessMove(boardState, from.first, from.second, row, col)
                                currentMoveIndex++
                                selectedSquare = null

                                if (currentMoveIndex >= solution.size) {
                                    statusMessage = "Correct! Puzzle solved!"
                                    onSolved()
                                } else {
                                    statusMessage = "Good move! Opponent responds..."
                                    // Apply opponent's forced reply
                                    val oppMove = solution[currentMoveIndex]
                                    if (oppMove.length >= 4) {
                                        val fromR = 7 - (oppMove[1].digitToInt() - 1)
                                        val fromC = oppMove[0] - 'a'
                                        val toR = 7 - (oppMove[3].digitToInt() - 1)
                                        val toC = oppMove[2] - 'a'
                                        boardState = applyChessMove(boardState, fromR, fromC, toR, toC)
                                        currentMoveIndex++
                                        if (currentMoveIndex >= solution.size) {
                                            statusMessage = "Correct! Puzzle solved!"
                                            onSolved()
                                        } else {
                                            statusMessage = "Find the next best move!"
                                        }
                                    }
                                }
                            } else {
                                isWrongMove = true
                                statusMessage = "Wrong move — try again"
                                selectedSquare = null
                            }
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Tap a piece, then tap its destination square",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
