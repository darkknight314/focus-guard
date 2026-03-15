package com.focusguard.app.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "block_records")
data class BlockRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val packageName: String? = null,
    val domain: String? = null,
    val puzzlesSolved: Int = 0,
    val blockType: String = "APP"
)
