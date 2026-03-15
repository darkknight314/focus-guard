package com.focusguard.app.domain.model

data class Stats(
    val blocksToday: Int = 0,
    val puzzlesSolvedToday: Int = 0,
    val currentStreakDays: Int = 0,
    val totalBlocksAllTime: Int = 0,
    val totalPuzzlesSolved: Int = 0
)
