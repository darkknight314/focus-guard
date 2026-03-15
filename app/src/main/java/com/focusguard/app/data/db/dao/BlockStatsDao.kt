package com.focusguard.app.data.db.dao

import androidx.room.*
import com.focusguard.app.data.db.entities.BlockStats
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockStatsDao {

    @Query("SELECT * FROM block_stats ORDER BY date DESC")
    fun getAllStats(): Flow<List<BlockStats>>

    @Query("SELECT * FROM block_stats WHERE date = :date LIMIT 1")
    suspend fun getStatsByDate(date: String): BlockStats?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(stats: BlockStats)

    @Query("UPDATE block_stats SET blocksCount = blocksCount + 1 WHERE date = :date")
    suspend fun incrementBlocksCount(date: String)

    @Query("UPDATE block_stats SET puzzlesSolved = puzzlesSolved + 1 WHERE date = :date")
    suspend fun incrementPuzzlesSolved(date: String)

    @Query("SELECT * FROM block_stats ORDER BY date DESC LIMIT :limit")
    suspend fun getRecentStats(limit: Int): List<BlockStats>
}
