package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.FocusRepository
import com.example.data.InstalledAppsProvider
import com.example.data.PreferencesManager
import com.example.system.NotificationHelper

class FocusLockApp : Application() {
    lateinit var repository: FocusRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        val db = AppDatabase.getInstance(this)
        val prefs = PreferencesManager(this)
        val appsProvider = InstalledAppsProvider(this)
        repository = FocusRepository(
            context = this,
            database = db,
            preferences = prefs,
            installedAppsProvider = appsProvider
        )
    }
}
