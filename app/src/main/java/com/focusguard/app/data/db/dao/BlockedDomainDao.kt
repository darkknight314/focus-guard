package com.focusguard.app.data.db.dao

import androidx.room.*
import com.focusguard.app.data.db.entities.BlockedDomain
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedDomainDao {

    @Query("SELECT * FROM blocked_domains ORDER BY domain ASC")
    fun getAllBlockedDomains(): Flow<List<BlockedDomain>>

    @Query("SELECT * FROM blocked_domains WHERE domain = :domain LIMIT 1")
    suspend fun getBlockedDomainByName(domain: String): BlockedDomain?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlockedDomain(domain: BlockedDomain)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBlockedDomains(domains: List<BlockedDomain>)

    @Delete
    suspend fun deleteBlockedDomain(domain: BlockedDomain)

    @Query("DELETE FROM blocked_domains WHERE domain = :domain")
    suspend fun deleteBlockedDomainByName(domain: String)

    @Query("SELECT * FROM blocked_domains")
    suspend fun getAllBlockedDomainsList(): List<BlockedDomain>

    @Query("SELECT hardBlock FROM blocked_domains WHERE domain = :domain LIMIT 1")
    suspend fun isHardBlocked(domain: String): Boolean?
}
