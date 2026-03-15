package com.focusguard.app.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "blocked_domains")
data class BlockedDomain(
    @PrimaryKey
    val domain: String,
    val dateAdded: Long = System.currentTimeMillis(),
    val hardBlock: Boolean = false  // true = no puzzle, permanently blocked
)
