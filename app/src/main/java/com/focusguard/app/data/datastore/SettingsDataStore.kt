package com.focusguard.app.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.focusguard.app.domain.model.Difficulty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "focus_guard_settings")

data class Settings(
    val puzzleDifficulty: Difficulty = Difficulty.MEDIUM,
    val puzzleType: String = "MATH",
    val puzzleCount: Int = 3,
    val cooldownMinutes: Int = 30,
    val blockerEnabled: Boolean = true
)

class SettingsDataStore(private val context: Context) {

    companion object {
        val PUZZLE_DIFFICULTY = stringPreferencesKey("puzzle_difficulty")
        val PUZZLE_TYPE = stringPreferencesKey("puzzle_type")
        val PUZZLE_COUNT = intPreferencesKey("puzzle_count")
        val COOLDOWN_MINUTES = intPreferencesKey("cooldown_minutes")
        val BLOCKER_ENABLED = booleanPreferencesKey("blocker_enabled")
    }

    val settingsFlow: Flow<Settings> = context.dataStore.data.map { prefs ->
        Settings(
            puzzleDifficulty = runCatching {
                Difficulty.valueOf(prefs[PUZZLE_DIFFICULTY] ?: "")
            }.getOrDefault(Difficulty.MEDIUM),
            puzzleType = prefs[PUZZLE_TYPE] ?: "MATH",
            puzzleCount = (prefs[PUZZLE_COUNT] ?: 3).coerceIn(1, 5),
            cooldownMinutes = prefs[COOLDOWN_MINUTES] ?: 0,
            blockerEnabled = prefs[BLOCKER_ENABLED] ?: true
        )
    }

    suspend fun updatePuzzleDifficulty(difficulty: Difficulty) {
        context.dataStore.edit { it[PUZZLE_DIFFICULTY] = difficulty.name }
    }

    suspend fun updatePuzzleType(type: String) {
        context.dataStore.edit { it[PUZZLE_TYPE] = type }
    }

    suspend fun updatePuzzleCount(count: Int) {
        context.dataStore.edit { it[PUZZLE_COUNT] = count.coerceIn(1, 5) }
    }

    suspend fun updateCooldownMinutes(minutes: Int) {
        context.dataStore.edit { it[COOLDOWN_MINUTES] = minutes }
    }

    suspend fun updateBlockerEnabled(enabled: Boolean) {
        context.dataStore.edit { it[BLOCKER_ENABLED] = enabled }
    }
}
