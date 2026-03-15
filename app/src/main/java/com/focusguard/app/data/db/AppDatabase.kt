package com.focusguard.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.focusguard.app.data.db.dao.*
import com.focusguard.app.data.db.entities.*

@Database(
    entities = [
        BlockedApp::class,
        BlockedDomain::class,
        BlockRecord::class,
        PuzzleStat::class,
        BlockStats::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun blockedAppDao(): BlockedAppDao
    abstract fun blockedDomainDao(): BlockedDomainDao
    abstract fun blockRecordDao(): BlockRecordDao
    abstract fun puzzleStatDao(): PuzzleStatDao
    abstract fun blockStatsDao(): BlockStatsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "focus_guard_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
