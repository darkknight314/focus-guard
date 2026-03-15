package com.focusguard.app.data.db.dao

import androidx.room.*
import com.focusguard.app.data.db.entities.BlockRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockRecordDao {

    @Insert
    suspend fun insertBlockRecord(record: BlockRecord): Long

    @Query("SELECT * FROM block_records ORDER BY timestamp DESC")
    fun getAllBlockRecords(): Flow<List<BlockRecord>>

    @Query("SELECT COUNT(*) FROM block_records WHERE timestamp >= :startOfDay")
    suspend fun getBlockCountSince(startOfDay: Long): Int

    @Query("SELECT COUNT(*) FROM block_records WHERE timestamp >= :startOfDay")
    fun getBlockCountSinceFlow(startOfDay: Long): Flow<Int>

    @Query("SELECT SUM(puzzlesSolved) FROM block_records WHERE timestamp >= :startOfDay")
    suspend fun getPuzzlesSolvedSince(startOfDay: Long): Int?

    @Query("SELECT SUM(puzzlesSolved) FROM block_records WHERE timestamp >= :startOfDay")
    fun getPuzzlesSolvedSinceFlow(startOfDay: Long): Flow<Int?>

    @Query("SELECT DISTINCT date(timestamp/1000,'unixepoch') as day FROM block_records ORDER BY day DESC")
    suspend fun getDistinctDaysWithBlocks(): List<String>

    @Query("DELETE FROM block_records WHERE timestamp < :olderThan")
    suspend fun deleteOldRecords(olderThan: Long)
}
