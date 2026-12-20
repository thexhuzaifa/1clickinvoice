package com.invoice.oneclick.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

class UserPreferences(private val context: Context) {

    companion object {
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode") // "SYSTEM", "LIGHT", "DARK"
        val KEY_INTERSTITIAL_COUNTER = intPreferencesKey("interstitial_export_counter")
        val KEY_REWARDED_UNLOCK_EXPIRY = longPreferencesKey("rewarded_unlock_expiry")
    }

    val isOnboardingCompleted: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ONBOARDING_COMPLETED] ?: false
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    val themeMode: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_THEME_MODE] ?: "SYSTEM"
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_THEME_MODE] = mode
        }
    }

    val interstitialCounter: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[KEY_INTERSTITIAL_COUNTER] ?: 0
    }

    suspend fun incrementInterstitialCounter(): Int {
        var newCount = 0
        context.dataStore.edit { preferences ->
            val current = preferences[KEY_INTERSTITIAL_COUNTER] ?: 0
            newCount = current + 1
            preferences[KEY_INTERSTITIAL_COUNTER] = newCount
        }
        return newCount
    }

    val rewardedUnlockExpiry: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[KEY_REWARDED_UNLOCK_EXPIRY] ?: 0L
    }

    suspend fun setRewardedUnlockExpiry(expiryTimeMillis: Long) {
        context.dataStore.edit { preferences ->
            preferences[KEY_REWARDED_UNLOCK_EXPIRY] = expiryTimeMillis
        }
    }
}
