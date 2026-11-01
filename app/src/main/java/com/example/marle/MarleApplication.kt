package com.example.marle

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.marle.core.common.AndroidLogger
import com.example.marle.core.common.Level
import com.example.marle.data.UserPreferencesRepository
import com.example.marle.feature.reminders.ReminderScheduler
import com.example.marle.data.AppLocaleManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

@HiltAndroidApp
class MarleApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var localeManager: AppLocaleManager

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var reminderScheduler: ReminderScheduler

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val logger = AndroidLogger.getLogger(MarleApplication::class.java.name)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()

        // Локаль остаётся блокирующей осознанно: `MainActivity.attachBaseContext` берёт
        // `cachedLocale` до первого кадра, и асинхронное чтение означало бы запуск
        // интерфейса на системном языке с исправлением только при следующем создании
        // Activity. Это одно чтение маленького файла настроек.
        runBlocking {
            localeManager.initFromPreferences()
        }

        // Инициализация первой установки не нужна ни до первого кадра, ни для локали
        // (её читают только напоминания), а может включать запись в DataStore —
        // поэтому уходит с главного потока. Отказ DataStore логируем: это фоновая
        // инициализация, из-за неё процесс падать не должен (дата создастся позже
        // тем же вызовом из ReminderWorker/scheduler).
        applicationScope.launch {
            try {
                userPreferencesRepository.getOrInitFirstInstallAt()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.log(Level.WARNING, "Не удалось инициализировать дату первой установки", e)
            }
        }

        reminderScheduler.schedulePeriodic()
    }
}
