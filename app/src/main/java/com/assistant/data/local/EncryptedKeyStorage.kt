package com.assistant.data.local

import android.content.Context
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Secure encrypted key storage using Android MasterKey and EncryptedSharedPreferences.
 * Prevents plain-text API key leaks on device storage.
 */
@Singleton
class EncryptedKeyStorage @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "EncryptedKeyStorage"
        private const val PREF_NAME = "vesper_encrypted_api_keys"
    }

    private val sharedPreferences by lazy {
        try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            EncryptedSharedPreferences.create(
                context,
                PREF_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize EncryptedSharedPreferences, falling back to standard private prefs", e)
            context.getSharedPreferences("${PREF_NAME}_fallback", Context.MODE_PRIVATE)
        }
    }

    fun saveApiKey(providerId: String, apiKey: String) {
        sharedPreferences.edit().putString("key_$providerId", apiKey).apply()
        Log.d(TAG, "Saved API key securely for provider: $providerId")
    }

    fun getApiKey(providerId: String): String? {
        return sharedPreferences.getString("key_$providerId", null)
    }

    fun removeApiKey(providerId: String) {
        sharedPreferences.edit().remove("key_$providerId").apply()
        Log.d(TAG, "Removed API key for provider: $providerId")
    }

    fun hasApiKey(providerId: String): Boolean {
        return !getApiKey(providerId).isNullOrBlank()
    }
}
