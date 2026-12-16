package com.example.marle.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.marle.core.common.LanguageMode
import com.example.marle.core.common.ThemeMode
import com.example.marle.core.common.Currency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val CURRENCY = stringPreferencesKey("currency")
        val PRIVACY_HIDE_ENABLED = booleanPreferencesKey("privacy_hide_enabled")
        val PRIVACY_HINT_NEVER = booleanPreferencesKey("privacy_hint_never")
        val IDLE_REMINDERS_ENABLED = booleanPreferencesKey("idle_reminders_enabled")
        val BACKUP_REMINDERS_ENABLED = booleanPreferencesKey("backup_reminders_enabled")
        val IDLE_THRESHOLD_DAYS = intPreferencesKey("idle_threshold_days")
        val BACKUP_THRESHOLD_DAYS = intPreferencesKey("backup_threshold_days")
        val FIRST_INSTALL_AT = longPreferencesKey("first_install_at")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val IDLE_SHOWN_FOR = longPreferencesKey("idle_shown_for")
        val EMPTY_REMINDER_SHOWN = booleanPreferencesKey("empty_reminder_shown")
        val BACKUP_SHOWN_AT = longPreferencesKey("backup_shown_at")
        val BACKUP_INCLUDE_IMAGES = booleanPreferencesKey("backup_include_images")

        /** Работы авто-журнала → день последнего показа: строки вида `"engine_oil=20431"`. */
        val CAR_REMINDER_SHOWN_AT = stringSetPreferencesKey("car_reminder_shown_at")
    }

    val themeMode: Flow<ThemeMode> = dataStore.data.map { preferences ->
        preferences[Keys.THEME_MODE]?.let { stored ->
            ThemeMode.entries.firstOrNull { it.name == stored }
        } ?: ThemeMode.SYSTEM
    }

    val languageMode: Flow<LanguageMode> = dataStore.data.map { preferences ->
        preferences[Keys.LANGUAGE_MODE]?.let { stored ->
            LanguageMode.entries.firstOrNull { it.name == stored }
        } ?: LanguageMode.SYSTEM
    }

    val currency: Flow<Currency> = dataStore.data.map { preferences ->
        val stored = preferences[Keys.CURRENCY]
        // Enum-значение UAH переименовали в BYN, но у старых пользователей в
        // настройках сохранена прежняя строка: без алиаса она не находит пары и
        // выбор тихо сбрасывается в DEFAULT.
        val name = if (stored == LEGACY_CURRENCY_UAH) Currency.BYN.name else stored
        name?.let { value -> Currency.entries.firstOrNull { it.name == value } } ?: Currency.DEFAULT
    }

    val privacyHideEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[Keys.PRIVACY_HIDE_ENABLED] ?: false
    }

    val privacyHintNever: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[Keys.PRIVACY_HINT_NEVER] ?: false
    }

    val idleRemindersEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[Keys.IDLE_REMINDERS_ENABLED] ?: false
    }

    val backupRemindersEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[Keys.BACKUP_REMINDERS_ENABLED] ?: false
    }

    val idleThresholdDays: Flow<Int> = dataStore.data.map { preferences ->
        preferences[Keys.IDLE_THRESHOLD_DAYS] ?: 7
    }

    val backupThresholdDays: Flow<Int> = dataStore.data.map { preferences ->
        preferences[Keys.BACKUP_THRESHOLD_DAYS] ?: 14
    }

    val firstInstallAtEpochDay: Flow<Long> = dataStore.data.map { preferences ->
        preferences[Keys.FIRST_INSTALL_AT] ?: -1L
    }

    val lastBackupAtEpochDay: Flow<Long> = dataStore.data.map { preferences ->
        preferences[Keys.LAST_BACKUP_AT] ?: -1L
    }

    val idleShownForEpochDay: Flow<Long> = dataStore.data.map { preferences ->
        preferences[Keys.IDLE_SHOWN_FOR] ?: -1L
    }

    val emptyReminderShown: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[Keys.EMPTY_REMINDER_SHOWN] ?: false
    }

    val backupShownAtEpochDay: Flow<Long> = dataStore.data.map { preferences ->
        preferences[Keys.BACKUP_SHOWN_AT] ?: -1L
    }

    /** Фото категорий и банков попадают в бэкап только по выбору пользователя. */
    val backupIncludeImages: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[Keys.BACKUP_INCLUDE_IMAGES] ?: true
    }

    /**
     * Когда по каждой работе авто-журнала последний раз показывали уведомление.
     * Набор строк `"key=epochDay"`: так метки живут в одном ключе DataStore, а
     * работа без метки просто отсутствует в словаре.
     */
    val carReminderShownAt: Flow<Map<String, Long>> = dataStore.data.map { preferences ->
        preferences[Keys.CAR_REMINDER_SHOWN_AT].orEmpty()
            .mapNotNull { entry ->
                val separator = entry.lastIndexOf('=')
                if (separator <= 0) return@mapNotNull null
                val day = entry.substring(separator + 1).toLongOrNull() ?: return@mapNotNull null
                entry.substring(0, separator) to day
            }
            .toMap()
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        dataStore.edit { preferences ->
            preferences[Keys.LANGUAGE_MODE] = mode.name
        }
    }

    suspend fun setCurrency(currency: Currency) {
        dataStore.edit { preferences ->
            preferences[Keys.CURRENCY] = currency.name
        }
    }

    suspend fun setPrivacyHideEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.PRIVACY_HIDE_ENABLED] = enabled
        }
    }

    suspend fun setPrivacyHintNever() {
        dataStore.edit { preferences ->
            preferences[Keys.PRIVACY_HINT_NEVER] = true
        }
    }

    suspend fun setIdleRemindersEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.IDLE_REMINDERS_ENABLED] = enabled
        }
    }

    suspend fun setBackupRemindersEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.BACKUP_REMINDERS_ENABLED] = enabled
        }
    }

    suspend fun setIdleThresholdDays(days: Int) {
        dataStore.edit { preferences ->
            preferences[Keys.IDLE_THRESHOLD_DAYS] = days
        }
    }

    suspend fun setBackupThresholdDays(days: Int) {
        dataStore.edit { preferences ->
            preferences[Keys.BACKUP_THRESHOLD_DAYS] = days
        }
    }

    suspend fun setLastBackupAtEpochDay(epochDay: Long) {
        dataStore.edit { preferences ->
            preferences[Keys.LAST_BACKUP_AT] = epochDay
        }
    }

    suspend fun setBackupIncludeImages(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.BACKUP_INCLUDE_IMAGES] = enabled
        }
    }

    /** Пишет метки показа авто-напоминаний; работы без метки из набора исчезают. */
    suspend fun setCarReminderShownAt(shownAt: Map<String, Long>) {
        dataStore.edit { preferences ->
            preferences[Keys.CAR_REMINDER_SHOWN_AT] =
                shownAt.map { (key, day) -> "$key=$day" }.toSet()
        }
    }

    suspend fun getOrInitFirstInstallAt(): Long {
        val current = firstInstallAtEpochDay.first()
        if (current != -1L) return current
        val now = LocalDate.now().toEpochDay()
        dataStore.edit { preferences ->
            preferences[Keys.FIRST_INSTALL_AT] = now
        }
        return now
    }

    suspend fun updateReminderFlags(
        idleShownForEpochDay: Long,
        emptyReminderShown: Boolean,
        backupShownAtEpochDay: Long
    ) {
        dataStore.edit { preferences ->
            preferences[Keys.IDLE_SHOWN_FOR] = idleShownForEpochDay
            preferences[Keys.EMPTY_REMINDER_SHOWN] = emptyReminderShown
            preferences[Keys.BACKUP_SHOWN_AT] = backupShownAtEpochDay
        }
    }
}

/** Прежнее значение валюты, заменённое на [Currency.BYN]. */
private const val LEGACY_CURRENCY_UAH = "UAH"
