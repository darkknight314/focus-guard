package com.focusguard.app.data.repository

import com.focusguard.app.data.datastore.Settings
import com.focusguard.app.data.datastore.SettingsDataStore
import com.focusguard.app.domain.model.Difficulty
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val dataStore: SettingsDataStore) {

    val settings: Flow<Settings> = dataStore.settingsFlow

    suspend fun setPuzzleDifficulty(difficulty: Difficulty) =
        dataStore.updatePuzzleDifficulty(difficulty)

    suspend fun setPuzzleType(type: String) =
        dataStore.updatePuzzleType(type)

    suspend fun setPuzzleCount(count: Int) =
        dataStore.updatePuzzleCount(count)

    suspend fun setCooldownMinutes(minutes: Int) =
        dataStore.updateCooldownMinutes(minutes)

    suspend fun setBlockerEnabled(enabled: Boolean) =
        dataStore.updateBlockerEnabled(enabled)
}
