package com.example.core.di

import android.content.Context
import com.example.core.preferences.PreferencesManager
import com.example.core.security.SecureVault
import com.example.data.local.BrowserDatabase
import com.example.data.repository.BrowserRepositoryHub
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Lightweight, zero-overhead Service Locator avoiding KAPT/Hilt annotation overhead
 * while keeping every subsystem modular, testable, and lazily initialized.
 */
object ServiceLocator {
    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private fun requireContext(): Context =
        appContext ?: error("ServiceLocator.init(context) must be called in AyushKhojApp.onCreate()")

    val database: BrowserDatabase by lazy {
        BrowserDatabase.getInstance(requireContext())
    }

    val repositories: BrowserRepositoryHub by lazy {
        BrowserRepositoryHub(database)
    }

    val preferences: PreferencesManager by lazy {
        PreferencesManager(requireContext())
    }

    val secureVault: SecureVault by lazy {
        SecureVault(requireContext())
    }

    val okHttpClient: OkHttpClient by lazy {
        val dispatcher = okhttp3.Dispatcher().apply {
            maxRequests = 64
            maxRequestsPerHost = 16
        }
        OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectionPool(okhttp3.ConnectionPool(16, 5, TimeUnit.MINUTES))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    val adBlocker: com.example.privacy.AdBlockerEngine by lazy {
        com.example.privacy.AdBlockerEngine()
    }

    val downloadEngine: com.example.downloads.DownloadEngine by lazy {
        com.example.downloads.DownloadEngine(requireContext(), repositories.downloads, okHttpClient)
    }
}
