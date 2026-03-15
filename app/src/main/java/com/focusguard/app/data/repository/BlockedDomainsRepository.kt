package com.focusguard.app.data.repository

import com.focusguard.app.data.db.dao.BlockedDomainDao
import com.focusguard.app.data.db.entities.BlockedDomain
import kotlinx.coroutines.flow.Flow

class BlockedDomainsRepository(private val dao: BlockedDomainDao) {

    fun getAllBlockedDomains(): Flow<List<BlockedDomain>> = dao.getAllBlockedDomains()

    suspend fun addBlockedDomain(domain: BlockedDomain) = dao.insertBlockedDomain(domain)

    suspend fun addBlockedDomains(domains: List<BlockedDomain>) = dao.insertBlockedDomains(domains)

    suspend fun removeBlockedDomain(domain: String) = dao.deleteBlockedDomainByName(domain)

    suspend fun isDomainBlocked(domain: String): Boolean =
        dao.getBlockedDomainByName(domain) != null

    suspend fun getAllBlockedDomainsList(): List<BlockedDomain> = dao.getAllBlockedDomainsList()

    suspend fun isHardBlocked(domain: String): Boolean = dao.isHardBlocked(domain) ?: false
}
