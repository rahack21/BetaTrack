package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.PackageInspector
import com.example.data.PreferencesRepository
import com.example.data.TrackedAppRepository

class AppContainer(application: Application) {
    private val database = AppDatabase.getInstance(application)
    val packageInspector = PackageInspector(application)
    val trackedAppRepository = TrackedAppRepository(
        dao = database.trackedAppDao(),
        packageInspector = packageInspector
    )
    val preferencesRepository = PreferencesRepository(application)
}

class BetaTrackApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
