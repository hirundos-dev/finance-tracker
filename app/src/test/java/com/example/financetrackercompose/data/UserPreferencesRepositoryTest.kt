package com.example.financetrackercompose.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.core.DataStore
import app.cash.turbine.test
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
}
