package com.focusguard.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightSquareColor = Color(0xFFF0D9B5)
private val DarkSquareColor = Color(0xFFB58863)
private val SelectedSquareColor = Color(0xFF7FC97F)
private val HighlightColor = Color(0xFFCDD16E)

/**
 * Renders an interactive 8x8 chess board.
 *
 * @param boardState 8x8 array of piece chars ('.' = empty, FEN piece letters for occupied).
 * @param selectedSquare The currently selected square (row, col), highlighted in green.
 * @param highlightSquares Additional squares to highlight (e.g. legal move destinations).
 * @param onSquareTap Callback invoked with (row, col) when the user taps a square.
 */
@Composable
fun ChessBoard(
    boardState: Array<CharArray>,
    selectedSquare: Pair<Int, Int>? = null,
    highlightSquares: Set<Pair<Int, Int>> = emptySet(),
    onSquareTap: (row: Int, col: Int) -> Unit = { _, _ -> }
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
    ) {
        for (row in 0..7) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                for (col in 0..7) {
                    val isSelected = selectedSquare == Pair(row, col)
                    val isHighlighted = highlightSquares.contains(Pair(row, col))
                    val isLightSquare = (row + col) % 2 == 0
                    val bgColor = when {
                        isSelected -> SelectedSquareColor
                        isHighlighted -> HighlightColor
                        isLightSquare -> LightSquareColor
                        else -> DarkSquareColor
                    }
                    val labelColor = if (isLightSquare) DarkSquareColor else LightSquareColor

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(bgColor)
                            .then(
                                if (isSelected)
                                    Modifier.border(2.dp, Color(0xFF4CAF50))
                                else
                                    Modifier
                            )
                            .clickable { onSquareTap(row, col) }
                    ) {
                        // Rank label (1-8) on leftmost column
                        if (col == 0) {
                            Text(
                                text = (8 - row).toString(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = labelColor,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 1.dp, top = 1.dp)
                            )
                        }
                        // File label (a-h) on bottom row
                        if (row == 7) {
                            Text(
                                text = ('a' + col).toString(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = labelColor,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 1.dp, bottom = 1.dp)
                            )
                        }
                        // Chess piece
                        val piece = boardState[row][col]
                        if (piece != '.' && piece != ' ') {
                            Text(
                                text = chessPieceUnicode(piece),
                                fontSize = 26.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Convenience overload: parses a FEN string and renders the resulting position.
 * The caller manages selection and tap logic externally via [onSquareTap].
 */
@Composable
fun ChessBoardFromFen(
    fen: String,
    selectedSquare: Pair<Int, Int>? = null,
    highlightSquares: Set<Pair<Int, Int>> = emptySet(),
    onSquareTap: (row: Int, col: Int) -> Unit = { _, _ -> }
) {
    val boardState = parseFenToBoard(fen)
    ChessBoard(
        boardState = boardState,
        selectedSquare = selectedSquare,
        highlightSquares = highlightSquares,
        onSquareTap = onSquareTap
    )
}

fun parseFenToBoard(fen: String): Array<CharArray> {
    val board = Array(8) { CharArray(8) { '.' } }
    val rows = fen.split(" ")[0].split("/")
    for (r in 0 until minOf(8, rows.size)) {
        var c = 0
        for (ch in rows[r]) {
            if (ch.isDigit()) {
                c += ch.digitToInt()
            } else {
                if (c < 8) board[r][c] = ch
                c++
            }
        }
    }
    return board
}

fun applyChessMove(
    board: Array<CharArray>,
    fromRow: Int,
    fromCol: Int,
    toRow: Int,
    toCol: Int
): Array<CharArray> {
    val newBoard = Array(8) { r -> board[r].copyOf() }
    newBoard[toRow][toCol] = newBoard[fromRow][fromCol]
    newBoard[fromRow][fromCol] = '.'
    return newBoard
}

fun squareName(row: Int, col: Int): String = ('a' + col).toString() + (8 - row)

fun chessPieceUnicode(piece: Char): String = when (piece) {
    'K' -> "♔"; 'Q' -> "♕"; 'R' -> "♖"
    'B' -> "♗"; 'N' -> "♘"; 'P' -> "♙"
    'k' -> "♚"; 'q' -> "♛"; 'r' -> "♜"
    'b' -> "♝"; 'n' -> "♞"; 'p' -> "♟"
    else -> ""
}
