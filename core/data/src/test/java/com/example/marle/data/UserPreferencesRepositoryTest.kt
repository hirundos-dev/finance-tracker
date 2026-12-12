package com.example.marle.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesFileSerializer
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.core.DataStore
import androidx.datastore.core.FileStorage
import androidx.datastore.core.Storage
import androidx.datastore.core.StorageConnection
import androidx.datastore.core.WriteScope
import app.cash.turbine.test
import com.example.marle.core.common.LanguageMode
import com.example.marle.core.common.ThemeMode
import com.example.marle.core.common.Currency
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class UserPreferencesRepositoryTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun createRepository(scope: CoroutineScope): Pair<DataStore<Preferences>, UserPreferencesRepository> {
        val dataStore = newDataStore(File(temporaryFolder.root, "test.preferences_pb"), scope)
        return dataStore to UserPreferencesRepository(dataStore)
    }

    private fun newDataStore(file: File, scope: CoroutineScope): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(storage = WindowsFileStorage(file), scope = scope)

    @Test
    fun `themeMode defaults to SYSTEM`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.themeMode.test {
            awaitItem() shouldBe ThemeMode.SYSTEM
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setThemeMode persists and emits selected mode`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.themeMode.test {
            awaitItem() shouldBe ThemeMode.SYSTEM

            repository.setThemeMode(ThemeMode.DARK)
            val emitted = awaitItem()
            emitted shouldBe ThemeMode.DARK
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setThemeMode overwrites previous selection`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.themeMode.test {
            awaitItem() shouldBe ThemeMode.SYSTEM

            repository.setThemeMode(ThemeMode.DARK)
            awaitItem() shouldBe ThemeMode.DARK

            repository.setThemeMode(ThemeMode.LIGHT)
            awaitItem() shouldBe ThemeMode.LIGHT
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `persisted value survives re-creation of repository`() = runTest {
        val file = File(temporaryFolder.root, "test.preferences_pb")

        val firstScope = CoroutineScope(UnconfinedTestDispatcher())
        val first = UserPreferencesRepository(newDataStore(file, firstScope))
        first.setThemeMode(ThemeMode.DARK)
        firstScope.cancel()

        // New repository backed by the same file
        val second = UserPreferencesRepository(newDataStore(file, backgroundScope))
        second.themeMode.test {
            awaitItem() shouldBe ThemeMode.DARK
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `languageMode defaults to SYSTEM`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.languageMode.test {
            awaitItem() shouldBe LanguageMode.SYSTEM
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setLanguageMode persists and emits selected mode`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.languageMode.test {
            awaitItem() shouldBe LanguageMode.SYSTEM

            repository.setLanguageMode(LanguageMode.EN)
            val emitted = awaitItem()
            emitted shouldBe LanguageMode.EN
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setLanguageMode overwrites previous selection`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.languageMode.test {
            awaitItem() shouldBe LanguageMode.SYSTEM

            repository.setLanguageMode(LanguageMode.EN)
            awaitItem() shouldBe LanguageMode.EN

            repository.setLanguageMode(LanguageMode.RU)
            awaitItem() shouldBe LanguageMode.RU
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `languageMode survives re-creation of repository`() = runTest {
        val file = File(temporaryFolder.root, "test.preferences_pb")

        val firstScope = CoroutineScope(UnconfinedTestDispatcher())
        val first = UserPreferencesRepository(newDataStore(file, firstScope))
        first.setLanguageMode(LanguageMode.EN)
        firstScope.cancel()

        // New repository backed by the same file
        val second = UserPreferencesRepository(newDataStore(file, backgroundScope))
        second.languageMode.test {
            awaitItem() shouldBe LanguageMode.EN
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `currency defaults to RUB`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.currency.test {
            awaitItem() shouldBe Currency.RUB
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `legacy UAH currency is read as BYN`() = runTest {
        val (dataStore, repository) = createRepository(backgroundScope)
        dataStore.edit { it[stringPreferencesKey("currency")] = "UAH" }

        repository.currency.test {
            awaitItem() shouldBe Currency.BYN
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setCurrency persists and emits selected currency`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.currency.test {
            awaitItem() shouldBe Currency.RUB

            repository.setCurrency(Currency.USD)
            awaitItem() shouldBe Currency.USD

            repository.setCurrency(Currency.EUR)
            awaitItem() shouldBe Currency.EUR
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `currency survives re-creation of repository`() = runTest {
        val file = File(temporaryFolder.root, "test.preferences_pb")

        val firstScope = CoroutineScope(UnconfinedTestDispatcher())
        val first = UserPreferencesRepository(newDataStore(file, firstScope))
        first.setCurrency(Currency.GBP)
        firstScope.cancel()

        // New repository backed by the same file
        val second = UserPreferencesRepository(newDataStore(file, backgroundScope))
        second.currency.test {
            awaitItem() shouldBe Currency.GBP
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `privacy flags default to disabled`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.privacyHideEnabled.test {
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
        repository.privacyHintNever.test {
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setPrivacyHideEnabled persists and emits value`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.privacyHideEnabled.test {
            awaitItem() shouldBe false

            repository.setPrivacyHideEnabled(true)
            awaitItem() shouldBe true

            repository.setPrivacyHideEnabled(false)
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setPrivacyHintNever persists and emits true`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.privacyHintNever.test {
            awaitItem() shouldBe false

            repository.setPrivacyHintNever()
            awaitItem() shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `privacy flags survive re-creation of repository`() = runTest {
        val file = File(temporaryFolder.root, "test.preferences_pb")

        val firstScope = CoroutineScope(UnconfinedTestDispatcher())
        val first = UserPreferencesRepository(newDataStore(file, firstScope))
        first.setPrivacyHideEnabled(true)
        first.setPrivacyHintNever()
        firstScope.cancel()

        val second = UserPreferencesRepository(newDataStore(file, backgroundScope))
        second.privacyHideEnabled.test {
            awaitItem() shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
        second.privacyHintNever.test {
            awaitItem() shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `reminder flags default to disabled`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.idleRemindersEnabled.test {
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
        repository.backupRemindersEnabled.test {
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
        repository.emptyReminderShown.test {
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `reminder thresholds default to 7 and 14 days`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.idleThresholdDays.test {
            awaitItem() shouldBe 7
            cancelAndIgnoreRemainingEvents()
        }
        repository.backupThresholdDays.test {
            awaitItem() shouldBe 14
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `epoch day fields default to -1`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.firstInstallAtEpochDay.test {
            awaitItem() shouldBe -1L
            cancelAndIgnoreRemainingEvents()
        }
        repository.lastBackupAtEpochDay.test {
            awaitItem() shouldBe -1L
            cancelAndIgnoreRemainingEvents()
        }
        repository.idleShownForEpochDay.test {
            awaitItem() shouldBe -1L
            cancelAndIgnoreRemainingEvents()
        }
        repository.backupShownAtEpochDay.test {
            awaitItem() shouldBe -1L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setIdleRemindersEnabled persists and emits value`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.idleRemindersEnabled.test {
            awaitItem() shouldBe false
            repository.setIdleRemindersEnabled(true)
            awaitItem() shouldBe true
            repository.setIdleRemindersEnabled(false)
            awaitItem() shouldBe false
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setBackupRemindersEnabled persists and emits value`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.backupRemindersEnabled.test {
            awaitItem() shouldBe false
            repository.setBackupRemindersEnabled(true)
            awaitItem() shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setIdleThresholdDays persists and emits value`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.idleThresholdDays.test {
            awaitItem() shouldBe 7
            repository.setIdleThresholdDays(3)
            awaitItem() shouldBe 3
            repository.setIdleThresholdDays(14)
            awaitItem() shouldBe 14
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setBackupThresholdDays persists and emits value`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.backupThresholdDays.test {
            awaitItem() shouldBe 14
            repository.setBackupThresholdDays(60)
            awaitItem() shouldBe 60
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `getOrInitFirstInstallAt sets and then reuses the value`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        val first = repository.getOrInitFirstInstallAt()
        val second = repository.getOrInitFirstInstallAt()
        first shouldBe second
        first shouldBe LocalDate.now().toEpochDay()
    }

    @Test
    fun `setLastBackupAtEpochDay persists and emits value`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.lastBackupAtEpochDay.test {
            awaitItem() shouldBe -1L
            repository.setLastBackupAtEpochDay(20000L)
            awaitItem() shouldBe 20000L
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `updateReminderFlags persists all three values`() = runTest {
        val (_, repository) = createRepository(backgroundScope)
        repository.updateReminderFlags(idleShownForEpochDay = 19993L, emptyReminderShown = true, backupShownAtEpochDay = 19985L)
        repository.idleShownForEpochDay.test {
            awaitItem() shouldBe 19993L
            cancelAndIgnoreRemainingEvents()
        }
        repository.emptyReminderShown.test {
            awaitItem() shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
        repository.backupShownAtEpochDay.test {
            awaitItem() shouldBe 19985L
            cancelAndIgnoreRemainingEvents()
        }
    }
}

/**
 * `FileStorage` публикует запись переименованием `.tmp` поверх основного файла. На Android это
 * `Files.move(REPLACE_EXISTING)`, но в локальных JVM-тестах `Build.VERSION.SDK_INT` равен 0, и
 * DataStore откатывается на `File.renameTo`, который на Windows не заменяет существующий файл:
 * любая вторая запись в тот же DataStore падает с `IOException` про «multiple instances».
 * Обёртка удаляет цель перед записью — это и есть семантика POSIX-переименования, которую
 * DataStore ожидает от платформы. Сериализация, блокировки и чтение остаются настоящими:
 * внутри работает не подделка, а `FileStorage`.
 */
private class WindowsFileStorage(private val file: File) : Storage<Preferences> {

    private val delegate = FileStorage(PreferencesFileSerializer, produceFile = { file })

    override fun createConnection(): StorageConnection<Preferences> {
        val connection = delegate.createConnection()
        return object : StorageConnection<Preferences> by connection {
            override suspend fun writeScope(block: suspend WriteScope<Preferences>.() -> Unit) {
                file.delete()
                connection.writeScope(block)
            }
        }
    }
}
