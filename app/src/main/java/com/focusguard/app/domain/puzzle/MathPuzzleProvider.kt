package com.focusguard.app.domain.puzzle

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusguard.app.domain.model.Difficulty
import com.focusguard.app.domain.model.Puzzle
import java.util.UUID

class MathPuzzleProvider : PuzzleProvider {

    override val name = "Math Puzzle"
    override val description = "Solve arithmetic problems to proceed"

    override fun generatePuzzle(difficulty: Difficulty): Puzzle {
        return when (difficulty) {
            Difficulty.EASY -> generateEasyPuzzle()
            Difficulty.MEDIUM -> generateMediumPuzzle()
            Difficulty.HARD -> generateHardPuzzle()
        }
    }

    private fun generateEasyPuzzle(): Puzzle {
        val ops = listOf("+", "-")
        val op = ops.random()
        val a = (1..20).random()
        val b = (1..20).random()
        val (question, answer) = when (op) {
            "+" -> Pair("$a + $b = ?", a + b)
            "-" -> {
                val bigger = maxOf(a, b)
                val smaller = minOf(a, b)
                Pair("$bigger - $smaller = ?", bigger - smaller)
            }
            else -> Pair("$a + $b = ?", a + b)
        }
        return Puzzle(
            id = UUID.randomUUID().toString(),
            type = "MATH",
            data = mapOf("question" to question, "answer" to answer),
            difficulty = Difficulty.EASY
        )
    }

    private fun generateMediumPuzzle(): Puzzle {
        val ops = listOf("*", "/")
        val op = ops.random()
        return when (op) {
            "*" -> {
                val a = (2..12).random()
                val b = (2..12).random()
                val answer = a * b
                Puzzle(
                    id = UUID.randomUUID().toString(),
                    type = "MATH",
                    data = mapOf("question" to "$a × $b = ?", "answer" to answer),
                    difficulty = Difficulty.MEDIUM
                )
            }
            "/" -> {
                val b = (2..12).random()
                val answer = (2..12).random()
                val a = b * answer
                Puzzle(
                    id = UUID.randomUUID().toString(),
                    type = "MATH",
                    data = mapOf("question" to "$a ÷ $b = ?", "answer" to answer),
                    difficulty = Difficulty.MEDIUM
                )
            }
            else -> generateEasyPuzzle().copy(difficulty = Difficulty.MEDIUM)
        }
    }

    private fun generateHardPuzzle(): Puzzle {
        return when ((1..3).random()) {
            1 -> {
                val a = (2..9).random()
                val x = (1..20).random()
                val b = (1..30).random()
                val c = a * x + b
                Puzzle(
                    id = UUID.randomUUID().toString(),
                    type = "MATH",
                    data = mapOf("question" to "${a}x + $b = $c, solve for x", "answer" to x),
                    difficulty = Difficulty.HARD
                )
            }
            2 -> {
                val a = (5..20).random()
                val b = (5..20).random()
                val c = (2..8).random()
                Puzzle(
                    id = UUID.randomUUID().toString(),
                    type = "MATH",
                    data = mapOf("question" to "($a + $b) × $c = ?", "answer" to (a + b) * c),
                    difficulty = Difficulty.HARD
                )
            }
            else -> {
                val a = (5..15).random()
                val b = (1..a - 1).random()
                Puzzle(
                    id = UUID.randomUUID().toString(),
                    type = "MATH",
                    data = mapOf("question" to "$a² - $b² = ?", "answer" to (a * a - b * b)),
                    difficulty = Difficulty.HARD
                )
            }
        }
    }

    override fun checkAnswer(puzzle: Puzzle, answer: String): Boolean {
        val correctAnswer = puzzle.data["answer"] as? Int ?: return false
        return answer.trim().toIntOrNull() == correctAnswer
    }

    @Composable
    override fun PuzzleUI(puzzle: Puzzle, onSolved: () -> Unit) {
        var userAnswer by remember { mutableStateOf("") }
        var showError by remember { mutableStateOf(false) }
        var attempts by remember { mutableStateOf(0) }

        val question = puzzle.data["question"] as? String ?: ""

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Math Challenge",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = question,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (attempts > 0) {
                Text(
                    text = "Attempts: $attempts",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = userAnswer,
                onValueChange = {
                    userAnswer = it
                    showError = false
                },
                label = { Text("Your Answer") },
                isError = showError,
                supportingText = if (showError) {
                    { Text("Incorrect, try again") }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (checkAnswer(puzzle, userAnswer)) {
                            onSolved()
                        } else {
                            showError = true
                            attempts++
                            userAnswer = ""
                        }
                    }
                ),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Button(
                onClick = {
                    if (checkAnswer(puzzle, userAnswer)) {
                        onSolved()
                    } else {
                        showError = true
                        attempts++
                        userAnswer = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = userAnswer.isNotBlank()
            ) {
                Text("Check Answer")
            }
        }
    }
}
