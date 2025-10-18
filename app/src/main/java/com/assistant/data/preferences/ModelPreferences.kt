package com.assistant.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "model_preferences")

@Singleton
class ModelPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val THREAD_COUNT = intPreferencesKey("thread_count")
        val CONTEXT_LENGTH = intPreferencesKey("context_length")
        val DEFAULT_THREAD_COUNT = 1
        val DEFAULT_CONTEXT_LENGTH = 2048
    }

    val threadCount: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[THREAD_COUNT] ?: DEFAULT_THREAD_COUNT
        }

    val contextLength: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[CONTEXT_LENGTH] ?: DEFAULT_CONTEXT_LENGTH
        }

    suspend fun setThreadCount(count: Int) {
        context.dataStore.edit { preferences ->
            preferences[THREAD_COUNT] = count
        }
    }

    suspend fun setContextLength(length: Int) {
        context.dataStore.edit { preferences ->
            preferences[CONTEXT_LENGTH] = length
        }
    }
}
