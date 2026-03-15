package com.focusguard.app.domain.model

import com.focusguard.app.data.db.entities.BlockedDomain as BlockedDomainEntity

data class BlockedDomain(
    val domain: String,
    val dateAdded: Long = System.currentTimeMillis()
)

fun BlockedDomainEntity.toDomain() = BlockedDomain(
    domain = domain,
    dateAdded = dateAdded
)

fun BlockedDomain.toEntity() = BlockedDomainEntity(
    domain = domain,
    dateAdded = dateAdded
)
