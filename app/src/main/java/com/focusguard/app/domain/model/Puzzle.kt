package com.focusguard.app.domain.model

data class Puzzle(
    val id: String,
    val type: String,
    val data: Map<String, Any>,
    val difficulty: Difficulty
)
