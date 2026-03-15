package com.focusguard.app.data.repository

import com.focusguard.app.data.db.dao.BlockStatsDao
import com.focusguard.app.data.db.entities.BlockStats
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class StatsRepository(private val dao: BlockStatsDao) {

    fun getAllStats(): Flow<List<BlockStats>> = dao.getAllStats()

    suspend fun getStatsForToday(): BlockStats? {
        val today = LocalDate.now().toString()
        return dao.getStatsByDate(today)
    }

    suspend fun recordBlock() {
        val today = LocalDate.now().toString()
        val existing = dao.getStatsByDate(today)
        if (existing == null) {
            dao.insertOrReplace(BlockStats(date = today, blocksCount = 1, puzzlesSolved = 0))
        } else {
            dao.incrementBlocksCount(today)
        }
    }

    suspend fun recordPuzzleSolved() {
        val today = LocalDate.now().toString()
        val existing = dao.getStatsByDate(today)
        if (existing == null) {
            dao.insertOrReplace(BlockStats(date = today, blocksCount = 0, puzzlesSolved = 1))
        } else {
            dao.incrementPuzzlesSolved(today)
        }
    }

    suspend fun getRecentStats(days: Int = 7): List<BlockStats> = dao.getRecentStats(days)
}
