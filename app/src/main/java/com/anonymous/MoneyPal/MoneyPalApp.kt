package com.anonymous.MoneyPal

import android.app.Application
import com.anonymous.MoneyPal.data.LocalizationManager
import com.anonymous.MoneyPal.data.MoneyPalRepository
import com.anonymous.MoneyPal.data.local.AppDatabase
import com.anonymous.MoneyPal.data.local.SettingsStore
import com.anonymous.MoneyPal.data.remote.DriveSyncManager
import com.anonymous.MoneyPal.platform.DailyReminderScheduler

class MoneyPalApp : Application() {

    lateinit var localizationManager: LocalizationManager
        private set

    lateinit var repository: MoneyPalRepository
        private set

    override fun onCreate() {
        super.onCreate()
        DailyReminderScheduler.createNotificationChannel(this)

        val database = AppDatabase.getInstance(this)
        val settingsStore = SettingsStore(this)
        localizationManager = LocalizationManager(this)
        repository = MoneyPalRepository(
            context = this,
            database = database,
            settingsStore = settingsStore,
            localizationManager = localizationManager,
            driveSyncManager = DriveSyncManager()
        )
    }
}
