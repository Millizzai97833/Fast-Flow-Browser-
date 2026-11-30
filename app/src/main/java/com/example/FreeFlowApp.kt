package com.example

import android.app.Application
import com.example.data.BrowserRepository
import com.example.data.local.FreeFlowDatabase
import com.example.data.local.SettingsPreferences
import com.example.network.MultiThreadDownloadManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FreeFlowApp : Application() {
    lateinit var repository: BrowserRepository
        private set
    lateinit var downloadManager: MultiThreadDownloadManager
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val db = FreeFlowDatabase.getInstance(this)
        val prefs = SettingsPreferences(this)
        repository = BrowserRepository(db, prefs)
        downloadManager = MultiThreadDownloadManager(this, repository)

        appScope.launch {
            repository.ensureSeeded()
        }
    }
}
