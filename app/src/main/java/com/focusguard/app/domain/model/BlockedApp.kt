package com.focusguard.app.domain.model

import com.focusguard.app.data.db.entities.BlockedApp as BlockedAppEntity

data class BlockedApp(
    val packageName: String,
    val appName: String,
    val dateAdded: Long = System.currentTimeMillis()
)

fun BlockedAppEntity.toDomain() = BlockedApp(
    packageName = packageName,
    appName = appName,
    dateAdded = dateAdded
)

fun BlockedApp.toEntity() = BlockedAppEntity(
    packageName = packageName,
    appName = appName,
    dateAdded = dateAdded
)
