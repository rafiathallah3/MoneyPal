package com.anonymous.MoneyPal.data.local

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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "moneypal_settings"
)

data class CurrencyOption(
    val symbol: String,
    val name: String
)

data class LanguageOption(
    val code: String,
    val label: String,
    val flag: String
)

data class UserSettings(
    val themeMode: String = "sistem",
    val currencySymbol: String = "$",
    val languageCode: String = "en",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val lastDriveSyncMillis: Long = 0L,
    val hasLaunched: Boolean = false,
    val pin: String = "",
    val pinHint: String = ""
)

val CURRENCIES: List<CurrencyOption> = listOf(
    CurrencyOption("$", "US Dollar"),
    CurrencyOption("€", "Euro"),
    CurrencyOption("£", "British Pound"),
    CurrencyOption("¥", "Japanese Yen"),
    CurrencyOption("Rp", "Indonesian Rupiah"),
    CurrencyOption("₹", "Indian Rupee"),
    CurrencyOption("K", "Myanmar Kyat")
)

val LANGUAGES: List<LanguageOption> = listOf(
    LanguageOption("en", "English", "🇺🇸"),
    LanguageOption("id", "Indonesia", "🇮🇩"),
    LanguageOption("ja", "日本語", "🇯🇵"),
    LanguageOption("zh", "中文", "🇨🇳"),
    LanguageOption("tl", "Timor-Leste", "🇹🇱"),
    LanguageOption("mm", "Myanmar", "🇲🇲"),
    LanguageOption("jv", "Basa Jawa", "🇮🇩"),
    LanguageOption("sn", "Basa Sunda", "🇮🇩")
)

fun findCurrencyBySymbol(symbol: String): CurrencyOption {
    return CURRENCIES.firstOrNull { it.symbol == symbol } ?: CURRENCIES.first()
}

class SettingsStore(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val LAST_DRIVE_SYNC_MILLIS = longPreferencesKey("last_drive_sync_millis")
        val HAS_LAUNCHED = booleanPreferencesKey("has_launched")
        val PIN = stringPreferencesKey("app_pin")
        val PIN_HINT = stringPreferencesKey("app_pin_hint")
        val LEGACY_V1_MIGRATED = booleanPreferencesKey("legacy_v1_migrated")
    }

    val settings: Flow<UserSettings> = dataStore.data.map { prefs ->
        UserSettings(
            themeMode = prefs[Keys.THEME_MODE] ?: "sistem",
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "$",
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            lastDriveSyncMillis = prefs[Keys.LAST_DRIVE_SYNC_MILLIS] ?: 0L,
            hasLaunched = prefs[Keys.HAS_LAUNCHED] ?: false,
            pin = prefs[Keys.PIN] ?: "",
            pinHint = prefs[Keys.PIN_HINT] ?: ""
        )
    }

    suspend fun getCurrentSettings(): UserSettings = settings.first()

    suspend fun setThemeMode(mode: String) {
        dataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        dataStore.edit { it[Keys.CURRENCY_SYMBOL] = symbol }
    }

    suspend fun setLanguageCode(code: String) {
        dataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        dataStore.edit {
            it[Keys.REMINDER_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour
            it[Keys.REMINDER_MINUTE] = minute
        }
    }

    suspend fun setLastDriveSyncMillis(timestampMillis: Long) {
        dataStore.edit { it[Keys.LAST_DRIVE_SYNC_MILLIS] = timestampMillis }
    }

    suspend fun setHasLaunched(hasLaunched: Boolean) {
        dataStore.edit { it[Keys.HAS_LAUNCHED] = hasLaunched }
    }

    suspend fun setPin(pin: String, hint: String) {
        dataStore.edit {
            it[Keys.PIN] = pin
            it[Keys.PIN_HINT] = hint.trim()
        }
    }

    suspend fun clearPin() {
        dataStore.edit {
            it[Keys.PIN] = ""
            it[Keys.PIN_HINT] = ""
        }
    }

    suspend fun isLegacyV1Migrated(): Boolean {
        return dataStore.data.first()[Keys.LEGACY_V1_MIGRATED] ?: false
    }

    suspend fun setLegacyV1Migrated(migrated: Boolean) {
        dataStore.edit { it[Keys.LEGACY_V1_MIGRATED] = migrated }
    }
}
