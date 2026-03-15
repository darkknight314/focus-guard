package com.focusguard.app.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "puzzle_stats")
data class PuzzleStat(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String,
    val puzzleType: String,
    val solved: Boolean,
    val timeMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)
