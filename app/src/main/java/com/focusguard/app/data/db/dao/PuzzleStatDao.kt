package com.focusguard.app.data.db.dao

import androidx.room.*
import com.focusguard.app.data.db.entities.PuzzleStat
import kotlinx.coroutines.flow.Flow

@Dao
interface PuzzleStatDao {

    @Insert
    suspend fun insertPuzzleStat(stat: PuzzleStat): Long

    @Query("SELECT * FROM puzzle_stats ORDER BY timestamp DESC")
    fun getAllPuzzleStats(): Flow<List<PuzzleStat>>

    @Query("SELECT * FROM puzzle_stats WHERE date = :date")
    suspend fun getPuzzleStatsByDate(date: String): List<PuzzleStat>

    @Query("SELECT COUNT(*) FROM puzzle_stats WHERE date = :date AND solved = 1")
    suspend fun getSolvedCountForDate(date: String): Int

    @Query("SELECT COUNT(*) FROM puzzle_stats WHERE date = :date AND solved = 1")
    fun getSolvedCountForDateFlow(date: String): Flow<Int>

    @Query("SELECT AVG(timeMs) FROM puzzle_stats WHERE puzzleType = :type AND solved = 1")
    suspend fun getAverageTimeForType(type: String): Double?

    @Query("DELETE FROM puzzle_stats WHERE timestamp < :olderThan")
    suspend fun deleteOldStats(olderThan: Long)
}
