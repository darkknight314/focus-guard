package com.focusguard.app

import android.app.Application
import com.focusguard.app.data.datastore.SettingsDataStore
import com.focusguard.app.data.db.AppDatabase
import com.focusguard.app.data.repository.BlockedAppsRepository
import com.focusguard.app.data.repository.BlockedDomainsRepository
import com.focusguard.app.data.repository.SettingsRepository
import com.focusguard.app.data.repository.StatsRepository

class FocusGuardApp : Application() {

    val database by lazy { AppDatabase.getInstance(this) }

    val settingsDataStore by lazy { SettingsDataStore(this) }

    val blockedAppsRepository by lazy {
        BlockedAppsRepository(database.blockedAppDao())
    }

    val blockedDomainsRepository by lazy {
        BlockedDomainsRepository(database.blockedDomainDao())
    }

    val statsRepository by lazy {
        StatsRepository(database.blockStatsDao())
    }

    val settingsRepository by lazy {
        SettingsRepository(settingsDataStore)
    }
}
