package com.example.financetrackercompose

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.financetrackercompose.data.UserPreferencesRepository
import com.example.financetrackercompose.notifications.ReminderScheduler
import com.example.financetrackercompose.utils.AppLocaleManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.runBlocking

@HiltAndroidApp
class FinanceTrackerApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var localeManager: AppLocaleManager

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var reminderScheduler: ReminderScheduler

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        runBlocking {
            localeManager.initFromPreferences()
            userPreferencesRepository.getOrInitFirstInstallAt()
        }
        reminderScheduler.schedulePeriodic()
    }
}
