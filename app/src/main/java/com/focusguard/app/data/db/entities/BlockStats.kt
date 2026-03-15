package com.focusguard.app.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "block_stats")
data class BlockStats(
    @PrimaryKey
    val date: String,           // "YYYY-MM-DD"
    val blocksCount: Int = 0,
    val puzzlesSolved: Int = 0
)
