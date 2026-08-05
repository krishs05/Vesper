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
        val GPU_LAYERS = intPreferencesKey("gpu_layers")
        val ACTIVE_PERSONA_ID = stringPreferencesKey("active_persona_id")
        val LAST_LOADED_MODEL_FILENAME = stringPreferencesKey("last_loaded_model_filename")
        val DEFAULT_THREAD_COUNT = 4
        val DEFAULT_CONTEXT_LENGTH = 2048
        val DEFAULT_GPU_LAYERS = 0
        val DEFAULT_PERSONA_ID = "default"
    }

    val threadCount: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[THREAD_COUNT] ?: DEFAULT_THREAD_COUNT
        }

    val contextLength: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[CONTEXT_LENGTH] ?: DEFAULT_CONTEXT_LENGTH
        }

    val gpuLayers: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[GPU_LAYERS] ?: DEFAULT_GPU_LAYERS
        }

    val activePersonaId: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[ACTIVE_PERSONA_ID] ?: DEFAULT_PERSONA_ID
        }

    val lastLoadedModelFilename: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[LAST_LOADED_MODEL_FILENAME]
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

    suspend fun setGpuLayers(count: Int) {
        context.dataStore.edit { preferences ->
            preferences[GPU_LAYERS] = count
        }
    }

    suspend fun setPersonaId(personaId: String) {
        context.dataStore.edit { preferences ->
            preferences[ACTIVE_PERSONA_ID] = personaId
        }
    }

    suspend fun setLastLoadedModelFilename(filename: String?) {
        context.dataStore.edit { preferences ->
            if (filename == null) {
                preferences.remove(LAST_LOADED_MODEL_FILENAME)
            } else {
                preferences[LAST_LOADED_MODEL_FILENAME] = filename
            }
        }
    }
}

