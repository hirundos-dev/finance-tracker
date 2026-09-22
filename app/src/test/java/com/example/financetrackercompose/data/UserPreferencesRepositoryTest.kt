package com.example.financetrackercompose.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.core.DataStore
import app.cash.turbine.test
import com.example.financetrackercompose.ui.theme.LanguageMode
import com.example.financetrackercompose.ui.theme.ThemeMode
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

@OptIn(ExperimentalCoroutinesApi::class)
class UserPreferencesRepositoryTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun createRepository(scope: CoroutineScope): Pair<DataStore<Preferences>, UserPreferencesRepository> {
        val file = File(temporaryFolder.root, "test.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file }
        )
        return dataStore to UserPreferencesRepository(dataStore)
    }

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
        val first = UserPreferencesRepository(
            PreferenceDataStoreFactory.create(
                scope = firstScope,
                produceFile = { file }
            )
        )
        first.setThemeMode(ThemeMode.DARK)
        firstScope.cancel()

        // New repository backed by the same file
        val second = UserPreferencesRepository(
            PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file }
            )
        )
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
        val first = UserPreferencesRepository(
            PreferenceDataStoreFactory.create(
                scope = firstScope,
                produceFile = { file }
            )
        )
        first.setLanguageMode(LanguageMode.EN)
        firstScope.cancel()

        // New repository backed by the same file
        val second = UserPreferencesRepository(
            PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file }
            )
        )
        second.languageMode.test {
            awaitItem() shouldBe LanguageMode.EN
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
        val first = UserPreferencesRepository(
            PreferenceDataStoreFactory.create(
                scope = firstScope,
                produceFile = { file }
            )
        )
        first.setPrivacyHideEnabled(true)
        first.setPrivacyHintNever()
        firstScope.cancel()

        val second = UserPreferencesRepository(
            PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { file }
            )
        )
        second.privacyHideEnabled.test {
            awaitItem() shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
        second.privacyHintNever.test {
            awaitItem() shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }
}
