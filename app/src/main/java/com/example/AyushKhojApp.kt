package com.example

import android.app.Application
import com.example.core.di.ServiceLocator
import com.example.core.notifications.BrowserNotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Ayush Khoj Browser (AetherBrowse) Application Entry Point.
 * Keeps cold start under 300ms by seeding Room & initializing non-critical subsystems on IO.
 */
class AyushKhojApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
        BrowserNotificationChannels.registerAll(this)

        applicationScope.launch {
            ServiceLocator.database.seedIfEmpty()
        }
    }
}
