package com.example.financetrackercompose

import android.app.Application
import com.example.financetrackercompose.utils.AppLocaleManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.runBlocking

@HiltAndroidApp
class FinanceTrackerApplication : Application() {

    @Inject
    lateinit var localeManager: AppLocaleManager

    override fun onCreate() {
        super.onCreate()
        runBlocking { localeManager.initFromPreferences() }
    }
}