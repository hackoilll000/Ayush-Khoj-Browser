package com.example.core.di

import android.content.Context
import com.example.core.network.NetworkOptimizationEngine
import com.example.core.preferences.BrowserPreferences
import com.example.core.preferences.PreferencesManager
import com.example.core.security.SecureVault
import com.example.data.local.BrowserDatabase
import com.example.data.repository.BrowserRepositoryHub
import com.example.downloads.DownloadEngine
import com.example.downloads.PrivateExportManager
import com.example.engine.PerformanceAndGamingMonitor
import com.example.privacy.AdBlockerEngine
import com.example.privacy.WebsiteLockController
import okhttp3.Cache
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Lightweight, zero-overhead Service Locator keeping every subsystem modular,
 * testable, and lazily initialized.
 */
object ServiceLocator {
    @Volatile
    private var appContext: Context? = null

    @Volatile
    var latestPreferences: BrowserPreferences = BrowserPreferences()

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

    val networkOptimizationEngine: NetworkOptimizationEngine by lazy {
        NetworkOptimizationEngine(requireContext()) { latestPreferences }
    }

    val okHttpClient: OkHttpClient by lazy {
        val ctx = requireContext()
        val dispatcher = okhttp3.Dispatcher().apply {
            maxRequests = 64
            maxRequestsPerHost = 16
        }
        val cacheDir = File(ctx.cacheDir, "http_cache").apply { if (!exists()) mkdirs() }
        OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .dns(networkOptimizationEngine.dnsResolver)
            .eventListenerFactory(networkOptimizationEngine.eventListenerFactory)
            .cache(Cache(cacheDir, 15L * 1024L * 1024L))
            .connectionPool(okhttp3.ConnectionPool(16, 5, TimeUnit.MINUTES))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    val adBlocker: AdBlockerEngine by lazy {
        AdBlockerEngine()
    }

    val websiteLockController: WebsiteLockController by lazy {
        WebsiteLockController()
    }

    val performanceMonitor: PerformanceAndGamingMonitor by lazy {
        PerformanceAndGamingMonitor(requireContext())
    }

    val downloadEngine: DownloadEngine by lazy {
        DownloadEngine(requireContext(), repositories.downloads, okHttpClient) { latestPreferences }
    }

    val privateExportManager: PrivateExportManager by lazy {
        PrivateExportManager(requireContext())
    }
}
