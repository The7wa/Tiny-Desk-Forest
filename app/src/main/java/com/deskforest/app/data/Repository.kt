package com.deskforest.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "deskforest")
private val KEY_STATE = stringPreferencesKey("app_state_json")
private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

class Repository(private val context: Context) {

    fun loadFlow() = context.dataStore.data.map { prefs ->
        prefs[KEY_STATE]?.let {
            try { json.decodeFromString<AppState>(it) } catch (e: Exception) { null }
        } ?: defaultState()
    }

    suspend fun loadOnce(): AppState = loadFlow().first()

    suspend fun save(state: AppState) {
        context.dataStore.edit { it[KEY_STATE] = json.encodeToString(state) }
    }

    suspend fun exportJson(state: AppState): String = json.encodeToString(state)

    suspend fun importJson(text: String): AppState? = try {
        json.decodeFromString<AppState>(text.trim())
    } catch (e: Exception) {
        null
    }

    companion object {
        fun defaultState(): AppState {
            val uid = "DF${(System.currentTimeMillis() % 89999999L) + 10000000L}"
            return AppState(
                userId = uid,
                createdAt = System.currentTimeMillis(),
                plots = initialPlots(),
                friends = Bots.defaultFriends(),
                dailyResetDate = todayString(),
                weeklyResetKey = weekKey(),
                seasonResetKey = seasonKey()
            )
        }
    }
}
