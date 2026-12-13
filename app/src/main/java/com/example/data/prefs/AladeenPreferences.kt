package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aladeenDataStore by preferencesDataStore(name = "aladeen_prefs")

data class LocalAppPrefs(
    val onboardingCompleted: Boolean = false,
    val offlineModeForced: Boolean = false,
    val requireConfirmationForCallsSms: Boolean = true,
    val voiceRecordingConsentGranted: Boolean = false,
    val smartHomeWebhookBaseUrl: String = "",
    val preferredWeatherCity: String = "Karachi"
)

class AladeenPreferences(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val OFFLINE_MODE_FORCED = booleanPreferencesKey("offline_mode_forced")
        val REQUIRE_CONFIRMATION = booleanPreferencesKey("require_confirmation")
        val VOICE_CONSENT = booleanPreferencesKey("voice_consent")
        val SMART_HOME_BASE_URL = stringPreferencesKey("smart_home_base_url")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
    }

    val prefsFlow: Flow<LocalAppPrefs> = context.aladeenDataStore.data.map { prefs ->
        LocalAppPrefs(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            offlineModeForced = prefs[Keys.OFFLINE_MODE_FORCED] ?: false,
            requireConfirmationForCallsSms = prefs[Keys.REQUIRE_CONFIRMATION] ?: true,
            voiceRecordingConsentGranted = prefs[Keys.VOICE_CONSENT] ?: false,
            smartHomeWebhookBaseUrl = prefs[Keys.SMART_HOME_BASE_URL] ?: "",
            preferredWeatherCity = prefs[Keys.WEATHER_CITY] ?: "Karachi"
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.aladeenDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setOfflineModeForced(forced: Boolean) {
        context.aladeenDataStore.edit { it[Keys.OFFLINE_MODE_FORCED] = forced }
    }

    suspend fun setRequireConfirmation(required: Boolean) {
        context.aladeenDataStore.edit { it[Keys.REQUIRE_CONFIRMATION] = required }
    }

    suspend fun setVoiceRecordingConsent(granted: Boolean) {
        context.aladeenDataStore.edit { it[Keys.VOICE_CONSENT] = granted }
    }

    suspend fun setSmartHomeWebhookBaseUrl(url: String) {
        context.aladeenDataStore.edit { it[Keys.SMART_HOME_BASE_URL] = url.trim() }
    }

    suspend fun setPreferredWeatherCity(city: String) {
        context.aladeenDataStore.edit { it[Keys.WEATHER_CITY] = city.trim().ifEmpty { "Karachi" } }
    }
}
