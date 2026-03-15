package com.focusguard.app.data.repository

import com.focusguard.app.data.db.dao.BlockedAppDao
import com.focusguard.app.data.db.entities.BlockedApp
import kotlinx.coroutines.flow.Flow

class BlockedAppsRepository(private val dao: BlockedAppDao) {

    fun getAllBlockedApps(): Flow<List<BlockedApp>> = dao.getAllBlockedApps()

    suspend fun addBlockedApp(app: BlockedApp) = dao.insertBlockedApp(app)

    suspend fun removeBlockedApp(packageName: String) = dao.deleteBlockedAppByPackage(packageName)

    suspend fun isAppBlocked(packageName: String): Boolean =
        dao.getBlockedAppByPackage(packageName) != null

    suspend fun getAllBlockedAppsList(): List<BlockedApp> = dao.getAllBlockedAppsList()
}
