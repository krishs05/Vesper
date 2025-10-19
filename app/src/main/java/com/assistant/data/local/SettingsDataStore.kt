package com.assistant.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.assistant.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val dispatcher: CoroutineDispatcher
) {

    private object Keys {
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val ENABLE_CALENDAR = booleanPreferencesKey("enable_calendar")
        val ENABLE_CONTACTS = booleanPreferencesKey("enable_contacts")
        val ENABLE_NOTES = booleanPreferencesKey("enable_notes")
        val CONVERSATION_HISTORY_SIZE = intPreferencesKey("conversation_history_size")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    suspend fun setSpeechRate(rate: Float) = withContext(dispatcher) {
        context.dataStore.edit { it[Keys.SPEECH_RATE] = rate }
    }

    suspend fun setTemperature(temperature: Float) = withContext(dispatcher) {
        context.dataStore.edit { it[Keys.TEMPERATURE] = temperature }
    }

    suspend fun setAutoSpeak(enabled: Boolean) = withContext(dispatcher) {
        context.dataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setEnableCalendar(enabled: Boolean) = withContext(dispatcher) {
        context.dataStore.edit { it[Keys.ENABLE_CALENDAR] = enabled }
    }

    suspend fun setEnableContacts(enabled: Boolean) = withContext(dispatcher) {
        context.dataStore.edit { it[Keys.ENABLE_CONTACTS] = enabled }
    }

    suspend fun setEnableNotes(enabled: Boolean) = withContext(dispatcher) {
        context.dataStore.edit { it[Keys.ENABLE_NOTES] = enabled }
    }

    suspend fun setConversationHistorySize(size: Int) = withContext(dispatcher) {
        context.dataStore.edit { it[Keys.CONVERSATION_HISTORY_SIZE] = size }
    }

    fun getSpeechRate(): Flow<Float> {
        return context.dataStore.data.map { it[Keys.SPEECH_RATE] ?: 1.0f }
    }

    fun getTemperature(): Flow<Float> {
        return context.dataStore.data.map { it[Keys.TEMPERATURE] ?: 0.7f }
    }

    fun getAutoSpeak(): Flow<Boolean> {
        return context.dataStore.data.map { it[Keys.AUTO_SPEAK] ?: true }
    }

    fun getEnableCalendar(): Flow<Boolean> {
        return context.dataStore.data.map { it[Keys.ENABLE_CALENDAR] ?: true }
    }

    fun getEnableContacts(): Flow<Boolean> {
        return context.dataStore.data.map { it[Keys.ENABLE_CONTACTS] ?: true }
    }

    fun getEnableNotes(): Flow<Boolean> {
        return context.dataStore.data.map { it[Keys.ENABLE_NOTES] ?: true }
    }

    fun getConversationHistorySize(): Flow<Int> {
        return context.dataStore.data.map { it[Keys.CONVERSATION_HISTORY_SIZE] ?: 10 }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) = withContext(dispatcher) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    fun getOnboardingCompleted(): Flow<Boolean> {
        return context.dataStore.data.map { it[Keys.ONBOARDING_COMPLETED] ?: false }
    }
}
