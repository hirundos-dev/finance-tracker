package com.example.marle.feature.backup

import com.example.marle.core.common.Currency
import com.example.marle.core.common.LanguageMode
import com.example.marle.core.common.ThemeMode

/**
 * Переносимые настройки для JSON-бэкапа. Все поля `null` означают «в файле поля не
 * было»: при восстановлении такие значения не применяются и не сбрасывают текущие.
 *
 * Сюда намеренно не входят служебные отметки (`firstInstallAt`, `lastBackupAt`,
 * `privacyHintNever` и флаги показа напоминаний) — они описывают это устройство,
 * а не пользователя.
 */
data class BackupSettings(
    val themeMode: ThemeMode? = null,
    val languageMode: LanguageMode? = null,
    val currency: Currency? = null,
    val privacyHideEnabled: Boolean? = null,
    val idleRemindersEnabled: Boolean? = null,
    val backupRemindersEnabled: Boolean? = null,
    val idleThresholdDays: Int? = null,
    val backupThresholdDays: Int? = null
)
