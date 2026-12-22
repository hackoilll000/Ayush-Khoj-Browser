package com.example.ui.browser

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.BrowserSound
import com.example.core.audio.BrowserSoundEngine
import com.example.core.audio.VoiceGuideManager
import com.example.core.backup.EncryptedBackupManager
import com.example.core.config.AnimationSpeedPreset
import com.example.core.config.BackgroundStyle
import com.example.core.config.BrowserFontPreset
import com.example.core.config.ColorSurfaceMode
import com.example.core.config.DesignStylePreset
import com.example.core.config.DohProvider
import com.example.core.config.HomeUiStyle
import com.example.core.config.NetworkProfileMode
import com.example.core.config.PerformanceProfileMode
import com.example.core.config.SoundPack
import com.example.core.config.TabSwitcherStyle
import com.example.core.config.ThemePreset
import com.example.core.config.ToolbarDensity
import com.example.core.config.ToolbarLayoutMode
import com.example.core.config.UiDensityMode
import com.example.core.config.UserAgentPreset
import com.example.core.config.UserProfileMode
import com.example.core.config.WebsiteLockPolicy
import com.example.core.di.ServiceLocator
import com.example.core.preferences.BrowserPreferences
import com.example.core.preferences.PrefKeys
import com.example.core.preferences.ThemeConfigJson
import com.example.core.utils.BookmarkHtmlCodec
import com.example.core.utils.PageActionHelper
import com.example.data.local.entity.AdFilterListEntity
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.DownloadEntity
import com.example.data.local.entity.HistoryEntity
import com.example.data.local.entity.SearchEngineEntity
import com.example.data.local.entity.UserscriptEntity
import com.example.data.local.entity.WebsiteExceptionEntity
import com.example.data.local.entity.WorkspaceEntity
import com.example.downloads.DetectedMediaInfo
import com.example.downloads.MediaDetectionEngine
import com.example.engine.BrowserTab
import com.example.engine.ConsoleLogEntry
import com.example.engine.FullscreenController
import com.example.engine.InstantAnswer
import com.example.engine.NetworkLogEntry
import com.example.engine.OmniboxIntelligence
import com.example.engine.PageSummarizer
import com.example.engine.PerformanceProfileManager
import com.example.engine.ReaderArticle
import com.example.engine.ResolvedOmniboxInput
import com.example.engine.WebEngineCallbacks
import com.example.engine.WebViewEngine
import com.example.mcp.BrowserMcpServer
import com.example.mcp.McpBrowserBridge
import com.example.core.security.IntegrityCheckResult
import com.example.core.security.RuntimeIntegrityGuard
import com.example.privacy.AdultContentProtectionEngine
import com.example.privacy.BurnVaultController
import com.example.privacy.NavigationDecision
import com.example.privacy.PrivacyScripts
import com.example.privacy.StealthOnionController
import com.example.privacy.StealthRoutingStatus
import com.example.privacy.ThreatShieldEngine
import com.example.privacy.WebsiteLockController
import com.example.update.GitHubOtaUpdater
import com.example.update.OtaCheckResult
import com.example.update.OtaDownloadProgress
import com.example.update.OtaInstallLaunchResult
import com.example.update.OtaReleaseCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.lang.ref.WeakReference
import java.util.ArrayDeque
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

enum class BrowserOverlay {
    NONE,
    OMNIBOX,
    TABS,
    MENU,
    BOOKMARKS,
    HISTORY,
    DOWNLOADS,
    SHIELD,
    SSL_INFO,
    SEARCH_ENGINES,
    USERSCRIPTS,
    DEVTOOLS,
    SETTINGS,
    CUSTOMIZATION,
    READER,
    FIND_IN_PAGE,
    VIDEO_SPEED,
    BACKUP,
    QR_CODE,
    ABOUT_CREATOR,
    MCP_HUB,
    PASSWORD_VAULT,
    PERFORMANCE_CENTER,
    ADULT_PROTECTION,
    ARCADE
}

data class ExternalNavPromptState(
    val tabId: String,
    val destinationUrl: String,
    val destinationDomain: String,
    val reason: String,
    val isWebsiteLock: Boolean,
    val isExternalAsk: Boolean = false
)

data class HarmfulSitePromptState(
    val tabId: String,
    val url: String,
    val domain: String,
    val reason: String,
    val isDangerousDownload: Boolean = false,
    val mimeType: String = ""
)

data class BrowserUiState(
    val preferences: BrowserPreferences = BrowserPreferences(),
    val tabs: List<BrowserTab> = emptyList(),
    val activeTabId: String = "",
    val secondaryTabId: String? = null,
    val isSplitScreen: Boolean = false,
    val isGhostModeView: Boolean = false,
    val activeOverlay: BrowserOverlay = BrowserOverlay.NONE,
    val omniboxQuery: String = "",
    val omniboxSuggestions: List<String> = emptyList(),
    val instantAnswer: InstantAnswer? = null,
    val workspaces: List<WorkspaceEntity> = emptyList(),
    val searchEngines: List<SearchEngineEntity> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val speedDial: List<BookmarkEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val downloads: List<DownloadEntity> = emptyList(),
    val userscripts: List<UserscriptEntity> = emptyList(),
    val filterLists: List<AdFilterListEntity> = emptyList(),
    val websiteExceptions: List<WebsiteExceptionEntity> = emptyList(),
    val consoleLogs: List<ConsoleLogEntry> = emptyList(),
    val networkLogs: List<NetworkLogEntry> = emptyList(),
    val pageSource: String = "",
    val storageDump: String = "",
    val domSummary: String = "",
    val readerArticle: ReaderArticle? = null,
    val summaryBullets: List<String> = emptyList(),
    val lastClosedTab: BrowserTab? = null,
    val isToolbarHidden: Boolean = false,
    val isBurning: Boolean = false,
    val statusBanner: String? = null,
    val stealthStatus: StealthRoutingStatus = StealthRoutingStatus(),
    val isBootReady: Boolean = false,
    val isFullscreenVideo: Boolean = false,
    val exportedBackupJson: String = "",
    val pendingMediaMenu: DetectedMediaInfo? = null,
    val pendingExternalNavPrompt: ExternalNavPromptState? = null,
    val pendingHarmfulSitePrompt: HarmfulSitePromptState? = null,
    val websiteLockBannerText: String? = null,
    val viewerDownloadTarget: DownloadEntity? = null,
    val safExportCandidate: DownloadEntity? = null,
    val showAdultPinPrompt: Boolean = false,
    val privateStorageBytes: Long = 0L,
    val downloadCacheBytes: Long = 0L,
    val integrityStatus: IntegrityCheckResult? = null,
    val otaCandidate: OtaReleaseCandidate? = null,
    val isOtaDialogVisible: Boolean = false,
    val otaDownloadProgress: OtaDownloadProgress? = null,
    val otaError: String? = null,
    val otaCheckInProgress: Boolean = false,
    val otaStatusNote: String? = null,
    val otaNeedsInstallPermission: Boolean = false
) {
    val activeTab: BrowserTab?
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()

    val secondaryTab: BrowserTab?
        get() = secondaryTabId?.let { id -> tabs.firstOrNull { it.id == id } }

    val defaultNormalEngine: SearchEngineEntity
        get() = searchEngines.firstOrNull { it.isDefaultNormal }
            ?: searchEngines.firstOrNull()
            ?: SearchEngineEntity(
                name = "Google",
                searchUrlTemplate = "https://www.google.com/search?q=%s",
                shortcutKeyword = "g",
                bangCommand = "!g",
                isBuiltIn = true,
                isDefaultNormal = true
            )

    val defaultGhostEngine: SearchEngineEntity
        get() = searchEngines.firstOrNull { it.isDefaultGhost }
            ?: searchEngines.firstOrNull { it.shortcutKeyword == "ddg" }
            ?: defaultNormalEngine

    val activeSearchEngine: SearchEngineEntity
        get() = if (activeTab?.isGhost == true || isGhostModeView) defaultGhostEngine else defaultNormalEngine

    val visibleTabs: List<BrowserTab>
        get() = tabs.filter { tab ->
            tab.isGhost == isGhostModeView &&
                (isGhostModeView || tab.workspaceId == preferences.activeWorkspaceId)
        }
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsManager = ServiceLocator.preferences
    private val repos = ServiceLocator.repositories
    private val adBlocker = ServiceLocator.adBlocker
    private val downloadEngine = ServiceLocator.downloadEngine
    private val websiteLockController = ServiceLocator.websiteLockController
    private val networkEngine = ServiceLocator.networkOptimizationEngine
    val performanceMonitor = ServiceLocator.performanceMonitor
    private val privateExportManager = ServiceLocator.privateExportManager
    val fullscreenController = FullscreenController()
    val voiceGuide: VoiceGuideManager = VoiceGuideManager(application)

    val mcpServer: BrowserMcpServer = BrowserMcpServer(
        secureVault = ServiceLocator.secureVault,
        bridgeProvider = { createMcpBridge() }
    )

    private val engines = ConcurrentHashMap<String, WebViewEngine>()
    private var hostContextRef: WeakReference<Context?> = WeakReference(null)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _localState = MutableStateFlow(BrowserUiState())
    private var latestPrefs = BrowserPreferences()
    private var latestUserscripts: List<UserscriptEntity> = emptyList()
    private var suggestionJob: Job? = null
    private var bannerJob: Job? = null
    private var routingJob: Job? = null
    private var mediaResolveJob: Job? = null
    private var metricsFlushJob: Job? = null

    private val routingEpoch = AtomicLong(0L)
    @Volatile
    private var pendingStealthTarget: Boolean? = null

    private var lastRoutingSignature: StealthRoutingSignature? = null
    private var lastEngineSettingsSignature: EngineSettingsSignature? = null

    private val pendingAds = AtomicLong(0L)
    private val pendingTrackers = AtomicLong(0L)
    private val pendingBytes = AtomicLong(0L)
    private val pendingAiBlocks = AtomicLong(0L)
    private val pendingAdultBlocks = AtomicLong(0L)

    // Lock-free bounded ring buffers for DevTools so background network/console events never trigger per-request Compose recompositions!
    private val networkBuffer = ArrayDeque<NetworkLogEntry>(140)
    private val consoleBuffer = ArrayDeque<ConsoleLogEntry>(140)
    private val logLock = Any()

    val uiState: StateFlow<BrowserUiState> = _localState.asStateFlow()
    val networkDiagnostics = networkEngine.diagnostics
    val performanceTelemetry = performanceMonitor.telemetry
    val liveDownloadMetrics = downloadEngine.liveMetrics

    val preferencesFlow: StateFlow<BrowserPreferences> = prefsManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BrowserPreferences())

    private var pendingOtaApkFile: java.io.File? = null
    private var otaMonitorJob: Job? = null

    init {
        verifyAppIntegrity()
        createInitialTab()
        observeDataSources()
        refreshStorageStats()
        startAutoUpdateMonitor()
    }

    private val isLowRamDevice: Boolean by lazy {
        runCatching {
            val am = getApplication<Application>().getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            am?.isLowRamDevice == true
        }.getOrDefault(false)
    }

    fun attachHostContext(context: Context) {
        val act = context as? android.app.Activity
        if (act != null && (act.isFinishing || act.isDestroyed)) return
        hostContextRef = WeakReference(context)
        engines.values.forEach { it.attachActivityContext(context) }
    }

    private fun createInitialTab() {
        val tabId = UUID.randomUUID().toString()
        val homeTab = BrowserTab(id = tabId, workspaceId = 1L, title = "New Tab", isHome = true)
        _localState.update { it.copy(tabs = listOf(homeTab), activeTabId = tabId) }
    }

    private fun queueBlockedMetrics(
        ads: Long = 0L,
        trackers: Long = 0L,
        bytesSaved: Long = 0L,
        aiBlocks: Long = 0L,
        adultBlocks: Long = 0L
    ) {
        if (ads > 0L) pendingAds.addAndGet(ads)
        if (trackers > 0L) pendingTrackers.addAndGet(trackers)
        if (bytesSaved > 0L) pendingBytes.addAndGet(bytesSaved)
        if (aiBlocks > 0L) pendingAiBlocks.addAndGet(aiBlocks)
        if (adultBlocks > 0L) pendingAdultBlocks.addAndGet(adultBlocks)

        if (metricsFlushJob?.isActive != true) {
            metricsFlushJob = viewModelScope.launch {
                delay(650L)
                flushPendingMetrics()
            }
        }
    }

    private suspend fun flushPendingMetrics() {
        val ads = pendingAds.getAndSet(0L)
        val trackers = pendingTrackers.getAndSet(0L)
        val bytes = pendingBytes.getAndSet(0L)
        val ai = pendingAiBlocks.getAndSet(0L)
        val adult = pendingAdultBlocks.getAndSet(0L)
        if (ads > 0L || trackers > 0L || bytes > 0L || ai > 0L || adult > 0L) {
            runCatching {
                prefsManager.recordBlockedMetrics(
                    ads = ads,
                    trackers = trackers,
                    bytesSaved = bytes,
                    aiBlocks = ai,
                    adultBlocks = adult
                )
            }
        }
    }

    private fun observeDataSources() {
        viewModelScope.launch {
            prefsManager.preferencesFlow
                .catch { emit(BrowserPreferences()) }
                .collect { rawPrefs ->
                val targetOverride = pendingStealthTarget
                val prefs = if (targetOverride != null) {
                    if (rawPrefs.stealthOnionModeEnabled == targetOverride) {
                        pendingStealthTarget = null
                    }
                    rawPrefs.copy(stealthOnionModeEnabled = targetOverride)
                } else {
                    rawPrefs
                }
                latestPrefs = prefs
                ServiceLocator.latestPreferences = prefs
                voiceGuide.setEnabled(prefs.ttsGuideEnabled)
                _localState.update { it.copy(preferences = prefs, isBootReady = true) }

                val routingSig = StealthRoutingSignature(
                    stealthEnabled = prefs.stealthOnionModeEnabled,
                    proxyType = prefs.proxyType,
                    proxyHost = prefs.proxyHost,
                    proxyPort = prefs.proxyPort
                )
                if (routingSig != lastRoutingSignature) {
                    lastRoutingSignature = routingSig
                    val epoch = routingEpoch.incrementAndGet()
                    routingJob?.cancel()
                    routingJob = viewModelScope.launch(Dispatchers.IO) {
                        val routing = StealthOnionController.applyRouting(
                            stealthEnabled = prefs.stealthOnionModeEnabled,
                            proxyType = prefs.proxyType,
                            proxyHost = prefs.proxyHost,
                            proxyPort = prefs.proxyPort
                        )
                        if (isActive && routingEpoch.get() == epoch) {
                            _localState.update { it.copy(stealthStatus = routing) }
                        }
                    }
                }

                val engineSig = EngineSettingsSignature.from(prefs)
                if (engineSig != lastEngineSettingsSignature) {
                    lastEngineSettingsSignature = engineSig
                    val activeId = _localState.value.activeTabId
                    engines.forEach { (id, eng) -> eng.configureSettings(prefs, isActiveTab = (id == activeId)) }
                }

                if (prefs.mcpEnabled && !mcpServer.status.value.isRunning) {
                    mcpServer.start(prefs.mcpPort)
                } else if (!prefs.mcpEnabled && mcpServer.status.value.isRunning) {
                    mcpServer.stop()
                }
            }
        }
        viewModelScope.launch {
            combine(
                repos.workspaces.workspaces,
                repos.searchEngines.allEngines,
                repos.bookmarks.allBookmarks,
                repos.bookmarks.speedDial
            ) { workspaces, enginesList, bookmarks, speedDial ->
                Quad(workspaces, enginesList, bookmarks, speedDial)
            }.catch { }.collect { (workspaces, enginesList, bookmarks, speedDial) ->
                _localState.update {
                    it.copy(
                        workspaces = workspaces,
                        searchEngines = enginesList,
                        bookmarks = bookmarks,
                        speedDial = speedDial
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(
                repos.history.recent(300),
                repos.downloads.allDownloads,
                repos.userscripts.allScripts,
                repos.adFilterLists.allFilterLists
            ) { history, downloads, scripts, filters ->
                latestUserscripts = scripts.filter { it.isEnabled }
                Quad(history, downloads, scripts, filters)
            }.catch { }.collect { (history, downloads, scripts, filters) ->
                _localState.update {
                    it.copy(
                        history = history,
                        downloads = downloads,
                        userscripts = scripts,
                        filterLists = filters
                    )
                }
                refreshStorageStats()
            }
        }
        viewModelScope.launch {
            repos.websiteExceptions.allExceptions
                .catch { emit(emptyList()) }
                .collect { list ->
                    websiteLockController.updateExceptions(list)
                    _localState.update { it.copy(websiteExceptions = list) }
                }
        }
        viewModelScope.launch {
            repos.sitePermissions.allPermissions
                .catch { emit(emptyList()) }
                .collect { perms ->
                    val whitelisted = perms.filter { !it.adBlockerEnabled }.map { it.domain }
                    adBlocker.syncWhitelistedDomains(whitelisted)
                }
        }
    }

    // ---- Onboarding ----
    fun selectUserProfileMode(mode: UserProfileMode, showToast: Boolean = false) {
        viewModelScope.launch {
            runCatching {
                prefsManager.update { prefs ->
                    prefs[androidx.datastore.preferences.core.stringPreferencesKey(PrefKeys.USER_PROFILE_MODE)] = mode.id
                    when {
                        mode.isMinorLocked -> {
                            prefs[androidx.datastore.preferences.core.booleanPreferencesKey(PrefKeys.ADULT_PROTECTION)] = true
                            prefs[androidx.datastore.preferences.core.booleanPreferencesKey(PrefKeys.ADULT_SAFESEARCH)] = true
                        }
                        mode == UserProfileMode.DEFAULT -> {
                            prefs[androidx.datastore.preferences.core.booleanPreferencesKey(PrefKeys.ADULT_PROTECTION)] = false
                            prefs[androidx.datastore.preferences.core.booleanPreferencesKey(PrefKeys.ADULT_SAFESEARCH)] = false
                            prefs[androidx.datastore.preferences.core.floatPreferencesKey(PrefKeys.UI_SCALE)] = 1.0f
                            prefs[androidx.datastore.preferences.core.intPreferencesKey(PrefKeys.WEB_TEXT_ZOOM)] = 100
                        }
                        mode.isSeniorLike -> {
                            prefs[androidx.datastore.preferences.core.floatPreferencesKey(PrefKeys.UI_SCALE)] = 1.15f
                            prefs[androidx.datastore.preferences.core.intPreferencesKey(PrefKeys.WEB_TEXT_ZOOM)] = 130
                            prefs[androidx.datastore.preferences.core.stringPreferencesKey(PrefKeys.TOOLBAR_DENSITY)] = ToolbarDensity.COMFORTABLE.id
                        }
                        mode == UserProfileMode.ADULT -> {
                            prefs[androidx.datastore.preferences.core.floatPreferencesKey(PrefKeys.UI_SCALE)] = 1.0f
                            prefs[androidx.datastore.preferences.core.intPreferencesKey(PrefKeys.WEB_TEXT_ZOOM)] = 100
                        }
                    }
                }
            }
            if (showToast) {
                val msg = when {
                    mode.isMinorLocked -> "Minor Mode ON — 18+ Protection locked ON"
                    mode.isSeniorLike -> "Old / Senior Mode ON — Large text enabled"
                    mode == UserProfileMode.ADULT -> "Adult Mode ON — 18+ filter optional"
                    else -> "Default Mode — Full customization, 18+ filter OFF"
                }
                toast(msg)
            }
        }
    }

    fun completeOnboarding(
        normalEngineId: Long,
        ghostEngineId: Long?,
        homeUiStyle: HomeUiStyle = latestPrefs.homeUiStyle,
        themePreset: ThemePreset = latestPrefs.themePreset,
        soundEffectsEnabled: Boolean = latestPrefs.soundEffectsEnabled,
        ttsGuideEnabled: Boolean = latestPrefs.ttsGuideEnabled,
        userProfileMode: UserProfileMode = latestPrefs.userProfileMode
    ) {
        viewModelScope.launch {
            runCatching { repos.searchEngines.setDefaultNormal(normalEngineId) }
            if (ghostEngineId != null) {
                runCatching { repos.searchEngines.setDefaultGhost(ghostEngineId) }
            }
            runCatching {
                prefsManager.setHomeUiStyle(homeUiStyle)
                prefsManager.setThemePreset(themePreset)
                prefsManager.setBooleanFlag(PrefKeys.SOUND_EFFECTS, soundEffectsEnabled)
                prefsManager.setBooleanFlag(PrefKeys.TTS_GUIDE, ttsGuideEnabled)
            }
            selectUserProfileMode(userProfileMode, showToast = false)
            runCatching { prefsManager.setOnboardingCompleted(true) }
            playSound(BrowserSound.MODE_NORMAL)
            speakIfEnabled("Welcome to Ayush Khoj. Everything is ready for you.")
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            playSound(BrowserSound.TUTORIAL_STEP)
            prefsManager.setOnboardingCompleted(false)
            setOverlay(BrowserOverlay.NONE)
        }
    }

    // ---- Audio & Optional TTS Voice Guide ----
    fun playSound(sound: BrowserSound) {
        BrowserSoundEngine.play(
            sound = sound,
            pack = latestPrefs.soundPack,
            enabled = latestPrefs.soundEffectsEnabled,
            volume = latestPrefs.soundVolume
        )
    }

    fun speakIfEnabled(text: String) {
        if (latestPrefs.ttsGuideEnabled) {
            voiceGuide.speak(text)
        }
    }

    fun setTtsGuideEnabled(enabled: Boolean) {
        voiceGuide.setEnabled(enabled)
        viewModelScope.launch { prefsManager.setBooleanFlag(PrefKeys.TTS_GUIDE, enabled) }
        playSound(if (enabled) BrowserSound.TOGGLE_ON else BrowserSound.TOGGLE_OFF)
        if (enabled) {
            voiceGuide.speak("Voice guide turned on.")
        }
    }

    // ---- WebView Engine Lifecycle & Sleeping Tabs ----
    fun getOrCreateWebEngine(tabId: String, autoLoadInitialUrl: Boolean = true): WebViewEngine? {
        val tab = _localState.value.tabs.firstOrNull { it.id == tabId } ?: return null
        engines[tabId]?.let { existing ->
            hostContextRef.get()?.let { existing.attachActivityContext(it) }
            if (tab.isSleeping) {
                val bundle = tab.savedState
                if (bundle != null) {
                    existing.restoreStateWithFallback(bundle, if (tab.isHome) "" else tab.url)
                } else if (autoLoadInitialUrl && tab.url.isNotBlank() && !tab.isHome) {
                    existing.loadUrl(tab.url)
                }
                updateTab(tabId) { it.copy(isSleeping = false, lastActiveAt = System.currentTimeMillis()) }
            }
            return existing
        }

        val liveContext = hostContextRef.get()?.takeIf { ctx ->
            val act = ctx as? android.app.Activity
            act == null || (!act.isFinishing && !act.isDestroyed)
        } ?: getApplication()

        val engine = runCatching {
            WebViewEngine(
                context = liveContext,
                tabId = tabId,
                isGhost = tab.isGhost,
                adBlocker = adBlocker,
                websiteLockController = websiteLockController,
                networkOptimizationEngine = networkEngine,
                preferencesProvider = { latestPrefs },
                enabledUserscriptsProvider = { latestUserscripts },
                zappedSelectorsProvider = { emptyList() },
                callbacks = createCallbacksForTab(tabId),
                shouldLogNetwork = { _localState.value.activeOverlay == BrowserOverlay.DEVTOOLS },
                isLowRamDevice = isLowRamDevice
            )
        }.onFailure { e ->
            android.util.Log.e("BrowserViewModel", "WebViewEngine creation failed for tab $tabId", e)
            updateTab(tabId) { it.copy(isLoading = false, rendererCrashed = true) }
            toast("Web engine unavailable on this device")
        }.getOrNull() ?: return null

        engines[tabId] = engine
        if (tab.isDesktopMode) {
            engine.setDesktopMode(true, null)
        }
        val savedBundle = tab.savedState
        if (savedBundle != null) {
            engine.restoreStateWithFallback(savedBundle, if (autoLoadInitialUrl && !tab.isHome) tab.url else "")
            updateTab(tabId) { it.copy(isSleeping = false, lastActiveAt = System.currentTimeMillis()) }
        } else if (autoLoadInitialUrl && tab.url.isNotBlank() && !tab.isHome) {
            engine.loadUrl(tab.url)
        }
        enforceSleepingTabBudget()
        return engine
    }

    private fun enforceSleepingTabBudget() {
        val maxLive = latestPrefs.maxLiveWebViews.coerceIn(1, 8)
        val activeId = _localState.value.activeTabId
        val secondaryId = _localState.value.secondaryTabId
        if (engines.size <= maxLive) return

        val candidates = _localState.value.tabs
            .filter { it.id != activeId && it.id != secondaryId && !it.isPinned && !it.isPlayingMedia && engines.containsKey(it.id) }
            .sortedBy { it.lastActiveAt }

        var toSleep = engines.size - maxLive
        for (tab in candidates) {
            if (toSleep <= 0) break
            hibernateTab(tab.id)
            toSleep--
        }
    }

    private fun hibernateTab(tabId: String) {
        val engine = engines.remove(tabId) ?: return
        val bundle = engine.saveStateBundle()
        val thumb = engine.captureThumbnail()
        engine.destroy()
        updateTab(tabId) { it.copy(savedState = bundle, thumbnail = thumb, isSleeping = true) }
    }

    private fun pushNetworkBuffer(entry: NetworkLogEntry) {
        synchronized(logLock) {
            networkBuffer.addFirst(entry)
            while (networkBuffer.size > 120) networkBuffer.removeLast()
        }
        if (_localState.value.activeOverlay == BrowserOverlay.DEVTOOLS) {
            val snapshot = synchronized(logLock) { networkBuffer.toList() }
            _localState.update { it.copy(networkLogs = snapshot) }
        }
    }

    private fun pushConsoleBuffer(msg: ConsoleLogEntry) {
        synchronized(logLock) {
            consoleBuffer.addFirst(msg)
            while (consoleBuffer.size > 120) consoleBuffer.removeLast()
        }
        if (_localState.value.activeOverlay == BrowserOverlay.DEVTOOLS) {
            val snapshot = synchronized(logLock) { consoleBuffer.toList() }
            _localState.update { it.copy(consoleLogs = snapshot) }
        }
    }

    private fun createCallbacksForTab(tabId: String): WebEngineCallbacks = WebEngineCallbacks(
        onPageStarted = { url ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                updateTab(tabId) {
                    it.copy(
                        url = url,
                        isHome = false,
                        isLoading = true,
                        progress = 10,
                        isReaderMode = false,
                        sslErrorHost = null,
                        sslErrorMessage = null,
                        adultBlockedDomain = null,
                        adultBlockedCategory = null,
                        rendererCrashed = false
                    )
                }
            }
        },
        onPageFinished = { url, title ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                val lockState = websiteLockController.getState(tabId)
                updateTab(tabId) {
                    it.copy(
                        url = url,
                        title = title.ifBlank { OmniboxIntelligence.extractHost(url) },
                        isLoading = false,
                        progress = 100,
                        websiteLockVisualState = lockState.visualState,
                        lockedOriginDisplay = lockState.lockedOrigin?.displayOrigin.orEmpty(),
                        websiteLockBlockedCount = lockState.blockedAttempts
                    )
                }
                val tab = _localState.value.tabs.firstOrNull { it.id == tabId }
                if (tab != null && !tab.isGhost && url.startsWith("http")) {
                    runCatching { repos.history.recordVisit(title, url, OmniboxIntelligence.extractHost(url)) }
                }
            }
        },
        onProgressChanged = { progress ->
            updateTab(tabId) { it.copy(progress = progress, isLoading = progress < 100) }
        },
        onTitleChanged = { title ->
            updateTab(tabId) { it.copy(title = title) }
        },
        onHistoryChanged = { canBack, canForward ->
            updateTab(tabId) { it.copy(canGoBack = canBack, canGoForward = canForward) }
        },
        onSslInfoUpdated = { info ->
            updateTab(tabId) { it.copy(sslInfo = info) }
        },
        onSslError = { host, message ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                updateTab(tabId) {
                    it.copy(isLoading = false, sslErrorHost = host, sslErrorMessage = message)
                }
            }
        },
        onBlockedRequest = { entry ->
            pushNetworkBuffer(entry)
            viewModelScope.launch(Dispatchers.Main.immediate) {
                updateTab(tabId) { it.copy(blockedCount = it.blockedCount + 1) }
            }
            val isTracker = entry.reason.contains("Tracker", true)
            queueBlockedMetrics(
                ads = if (isTracker) 0L else 1L,
                trackers = if (isTracker) 1L else 0L,
                bytesSaved = 32_000L
            )
        },
        onAiBlocksRemoved = { count ->
            if (count > 0) {
                queueBlockedMetrics(aiBlocks = count.toLong())
            }
        },
        onNetworkRequest = { entry ->
            pushNetworkBuffer(entry)
        },
        onConsoleMessage = { msg ->
            pushConsoleBuffer(msg)
        },
        onDownloadRequested = { url, mime, _, _ ->
            val activeUrl = _localState.value.tabs.firstOrNull { it.id == tabId }?.url.orEmpty()
            downloadEngine.enqueueAndStart(
                url = url,
                mimeType = mime.ifBlank { "application/octet-stream" },
                sourcePageUrl = activeUrl
            )
            toast("Saving safely in Private Library…")
        },
        onMediaLongPressed = { initialInfo ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                openMediaContextMenu(initialInfo)
            }
        },
        onFindResult = { active, total ->
            updateTab(tabId) { it.copy(findActiveMatch = active, findTotalMatches = total) }
        },
        onScrollDelta = { dy ->
            if (latestPrefs.autoHideToolbarsOnScroll && !_localState.value.isFullscreenVideo) {
                if (dy > 28 && !_localState.value.isToolbarHidden) {
                    _localState.update { it.copy(isToolbarHidden = true) }
                } else if (dy < -22 && _localState.value.isToolbarHidden) {
                    _localState.update { it.copy(isToolbarHidden = false) }
                }
            }
        },
        onWindowOpenRequested = { url, isUserGesture ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                handleWindowOpen(tabId, url, isUserGesture)
            }
        },
        onNavigationBlockedByLock = { destUrl, domain, reason ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                handleWebsiteLockBlock(tabId, destUrl, domain, reason)
            }
        },
        onPopupOrRedirectBlocked = { destUrl, domain, reason, isExternalAsk ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                _localState.update {
                    it.copy(
                        pendingExternalNavPrompt = ExternalNavPromptState(
                            tabId = tabId,
                            destinationUrl = destUrl,
                            destinationDomain = domain,
                            reason = reason,
                            isWebsiteLock = false,
                            isExternalAsk = isExternalAsk
                        )
                    )
                }
                showTemporaryLockBanner("Blocked popup/redirect to $domain")
            }
        },
        onAdultContentBlocked = { _, domain, category ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                updateTab(tabId) {
                    it.copy(
                        isLoading = false,
                        adultBlockedDomain = domain,
                        adultBlockedCategory = category
                    )
                }
                queueBlockedMetrics(adultBlocks = 1L)
                playSound(BrowserSound.SHIELD_LOCK)
            }
        },
        onMaliciousBlocked = { url, domain, reason, isDangerousDownload, mimeType ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                engines[tabId]?.stopLoading()
                updateTab(tabId) { it.copy(isLoading = false) }
                _localState.update {
                    it.copy(
                        pendingHarmfulSitePrompt = HarmfulSitePromptState(
                            tabId = tabId,
                            url = url,
                            domain = domain,
                            reason = reason,
                            isDangerousDownload = isDangerousDownload,
                            mimeType = mimeType
                        )
                    )
                }
                playSound(BrowserSound.SHIELD_LOCK)
            }
        },
        onGraphicsCapabilitiesProbed = { json ->
            performanceMonitor.updateGraphicsFromProbeJson(json)
        },
        onRendererCrashed = { didCrash ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                engines.remove(tabId)?.destroy()
                updateTab(tabId) { it.copy(isLoading = false, rendererCrashed = true) }
                toast(if (didCrash) "Web engine crashed safely — tap Reload to recover" else "Web engine recycled")
            }
        },
        onEnterFullscreen = { view, callback ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                fullscreenController.enterFullscreen(view, callback)
                _localState.update { it.copy(isFullscreenVideo = true, isToolbarHidden = false) }
            }
        },
        onExitFullscreen = {
            viewModelScope.launch(Dispatchers.Main.immediate) {
                fullscreenController.exitFullscreen(notifyWebKit = false)
                _localState.update { it.copy(isFullscreenVideo = false) }
            }
        }
    )

    private fun handleWindowOpen(tabId: String, url: String, isUserGesture: Boolean) {
        val adultCheck = AdultContentProtectionEngine.checkUrl(url, latestPrefs.adultContentProtectionEnabled)
        if (adultCheck.isBlocked) {
            updateTab(tabId) {
                it.copy(isLoading = false, adultBlockedDomain = adultCheck.domain, adultBlockedCategory = adultCheck.category)
            }
            queueBlockedMetrics(adultBlocks = 1L)
            return
        }

        val currentUrl = _localState.value.tabs.firstOrNull { it.id == tabId }?.url.orEmpty()
        val decision = websiteLockController.evaluateTopLevelNavigation(
            tabId = tabId,
            currentUrl = currentUrl,
            destinationUrl = url,
            hasUserGesture = isUserGesture,
            isRedirect = false,
            isNewWindowRequest = true,
            prefs = latestPrefs,
            adBlocker = adBlocker
        )
        when (decision) {
            NavigationDecision.Allow -> openNewTab(url = url, isGhost = _localState.value.isGhostModeView)
            is NavigationDecision.BlockByWebsiteLock -> handleWebsiteLockBlock(tabId, decision.destinationUrl, decision.destinationDomain, decision.reason)
            is NavigationDecision.BlockPopupOrRedirect -> {
                _localState.update {
                    it.copy(
                        pendingExternalNavPrompt = ExternalNavPromptState(
                            tabId = tabId,
                            destinationUrl = decision.destinationUrl,
                            destinationDomain = decision.destinationDomain,
                            reason = decision.reason,
                            isWebsiteLock = false,
                            isExternalAsk = decision.isExternalAsk
                        )
                    )
                }
                showTemporaryLockBanner("Popup blocked: ${decision.destinationDomain}")
            }
            is NavigationDecision.BlockMalicious -> {
                val isDl = decision.isDangerousDownload || ThreatShieldEngine.isLikelyDownloadUrl(decision.destinationUrl)
                _localState.update {
                    it.copy(
                        pendingHarmfulSitePrompt = HarmfulSitePromptState(
                            tabId = tabId,
                            url = decision.destinationUrl,
                            domain = decision.destinationDomain,
                            reason = decision.reason,
                            isDangerousDownload = isDl,
                            mimeType = if (isDl) ThreatShieldEngine.inferMimeTypeForUrl(decision.destinationUrl) else ""
                        )
                    )
                }
                playSound(BrowserSound.SHIELD_LOCK)
            }
        }
    }

    private fun handleWebsiteLockBlock(tabId: String, destUrl: String, domain: String, reason: String) {
        val lockState = websiteLockController.getState(tabId)
        updateTab(tabId) {
            it.copy(
                websiteLockVisualState = lockState.visualState,
                websiteLockBlockedCount = lockState.blockedAttempts
            )
        }
        _localState.update {
            it.copy(
                pendingExternalNavPrompt = ExternalNavPromptState(
                    tabId = tabId,
                    destinationUrl = destUrl,
                    destinationDomain = domain,
                    reason = reason,
                    isWebsiteLock = true
                )
            )
        }
        showTemporaryLockBanner("External navigation blocked — Website Lock is active")
    }

    private fun showTemporaryLockBanner(text: String) {
        _localState.update { it.copy(websiteLockBannerText = text) }
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(4000L)
            _localState.update { it.copy(websiteLockBannerText = null) }
        }
    }

    // ---- Website Lock & Navigation Protection Actions ----
    fun toggleWebsiteLockOnActiveTab() {
        val active = _localState.value.activeTab ?: return
        if (active.isHome || active.url.isBlank()) {
            toast("Open a website first to lock its origin")
            return
        }
        val current = websiteLockController.getState(active.id)
        if (current.isLocked) {
            unlockActiveTab()
        } else {
            val locked = websiteLockController.lockTab(active.id, active.url, latestPrefs.websiteLockDefaultPolicy)
            if (locked != null) {
                updateTab(active.id) {
                    it.copy(
                        websiteLockVisualState = locked.visualState,
                        lockedOriginDisplay = locked.lockedOrigin?.displayOrigin.orEmpty(),
                        websiteLockBlockedCount = 0
                    )
                }
                locked.lockedOrigin?.let { origin ->
                    engines[active.id]?.evaluateJavascript(WebsiteLockController.buildLockedTabDomGuardScript(origin), null)
                }
                playSound(BrowserSound.SHIELD_LOCK)
                toast("Website Lock ON (${locked.lockedOrigin?.host})")
            } else {
                toast("Cannot lock this page scheme")
            }
        }
    }

    fun unlockActiveTab() {
        val active = _localState.value.activeTab ?: return
        val unlocked = websiteLockController.unlockTab(active.id)
        updateTab(active.id) {
            it.copy(
                websiteLockVisualState = unlocked.visualState,
                lockedOriginDisplay = "",
                websiteLockBlockedCount = 0
            )
        }
        _localState.update { it.copy(pendingExternalNavPrompt = null, websiteLockBannerText = null) }
        toast("Website Lock unlocked for this tab")
    }

    fun updateWebsiteLockPolicyOnActiveTab(policy: WebsiteLockPolicy) {
        viewModelScope.launch { prefsManager.setStringValue(PrefKeys.WEBSITE_LOCK_POLICY, policy.id) }
        _localState.value.activeTab?.let { active ->
            websiteLockController.updatePolicy(active.id, policy)
        }
        toast("Lock policy: ${policy.label}")
    }

    fun allowExternalOnce() {
        val prompt = _localState.value.pendingExternalNavPrompt ?: return
        if (prompt.isWebsiteLock) {
            websiteLockController.allowOnce(prompt.tabId, prompt.destinationUrl)
        }
        _localState.update { it.copy(pendingExternalNavPrompt = null) }
        if (prompt.tabId == _localState.value.activeTabId) {
            navigateToUrl(prompt.destinationUrl)
        } else {
            engines[prompt.tabId]?.loadUrl(prompt.destinationUrl)
        }
    }

    fun allowExternalForTab() {
        val prompt = _localState.value.pendingExternalNavPrompt ?: return
        if (prompt.isWebsiteLock) {
            websiteLockController.allowOriginForTab(prompt.tabId, prompt.destinationUrl)
        } else {
            viewModelScope.launch {
                val host = prompt.destinationDomain.lowercase()
                if (host.isNotBlank()) {
                    repos.websiteExceptions.upsert(
                        WebsiteExceptionEntity(domain = host, allowPopups = true, allowRedirects = true, allowExternalNavigation = true)
                    )
                }
            }
        }
        _localState.update { it.copy(pendingExternalNavPrompt = null) }
        openNewTab(url = prompt.destinationUrl, isGhost = _localState.value.isGhostModeView)
    }

    fun dismissExternalPrompt() {
        _localState.update { it.copy(pendingExternalNavPrompt = null) }
    }

    fun removeWebsiteException(domain: String) = viewModelScope.launch {
        repos.websiteExceptions.deleteForDomain(domain)
    }

    // ---- 18+ Content Protection & Guardian PIN ----
    fun toggleAdultProtection(enable: Boolean, pinAttempt: String? = null) {
        if (!enable && latestPrefs.userProfileMode.isMinorLocked) {
            toast("Locked in Minor Mode — 18+ Protection cannot be turned off")
            return
        }
        if (!enable && latestPrefs.adultPinLockEnabled && ServiceLocator.secureVault.hasAdultPin()) {
            if (pinAttempt == null) {
                _localState.update { it.copy(showAdultPinPrompt = true) }
                return
            }
            if (!ServiceLocator.secureVault.verifyAdultPin(pinAttempt)) {
                toast("Incorrect guardian PIN")
                return
            }
        }
        _localState.update { it.copy(showAdultPinPrompt = false) }
        viewModelScope.launch {
            runCatching { prefsManager.setBooleanFlag(PrefKeys.ADULT_PROTECTION, enable) }
        }
        playSound(if (enable) BrowserSound.SHIELD_LOCK else BrowserSound.TOGGLE_OFF)
        toast(if (enable) "18+ Content Protection ON" else "18+ Content Protection OFF")
    }

    fun dismissAdultPinPrompt() {
        _localState.update { it.copy(showAdultPinPrompt = false) }
    }

    fun setAdultGuardianPin(pin: String) {
        if (pin.length < 4) {
            toast("Enter at least a 4-digit PIN")
            return
        }
        ServiceLocator.secureVault.saveAdultPin(pin)
        viewModelScope.launch { prefsManager.setBooleanFlag(PrefKeys.ADULT_PIN_LOCK, true) }
        toast("Guardian PIN enabled")
    }

    fun clearAdultGuardianPin() {
        ServiceLocator.secureVault.clearAdultPin()
        viewModelScope.launch { prefsManager.setBooleanFlag(PrefKeys.ADULT_PIN_LOCK, false) }
        toast("Guardian PIN removed")
    }

    fun dismissAdultBlockedAndGoHome() {
        val active = _localState.value.activeTab ?: return
        updateTab(active.id) { it.copy(adultBlockedDomain = null, adultBlockedCategory = null) }
        goHome()
    }

    // ---- Performance, Network & Gaming Profiles ----
    fun selectPerformanceProfile(profile: PerformanceProfileMode) {
        viewModelScope.launch {
            PerformanceProfileManager.applyProfile(profile, prefsManager)
            playSound(BrowserSound.TOGGLE_ON)
            toast("${profile.label} profile active")
        }
    }

    fun toggleGamingMode() {
        val next = !latestPrefs.gamingModeEnabled
        viewModelScope.launch {
            PerformanceProfileManager.applyProfile(
                if (next) PerformanceProfileMode.GAMING else PerformanceProfileMode.BALANCED,
                prefsManager
            )
            toast(if (next) "Gaming Mode ON" else "Gaming Mode OFF")
        }
    }

    fun selectNetworkProfile(profile: NetworkProfileMode) {
        viewModelScope.launch {
            prefsManager.setStringValue(PrefKeys.NETWORK_PROFILE, profile.id)
            toast("Network profile: ${profile.label}")
        }
    }

    fun refreshPerformanceCenterMetrics() {
        performanceMonitor.refreshSystemMetrics(engines.size)
        networkEngine.refreshEnvironmentStats()
        refreshStorageStats()
        val activeId = _localState.value.activeTab?.id
        if (activeId != null) {
            engines[activeId]?.probeGraphicsCapabilities()
        }
    }

    fun recoverCrashedActiveTab() {
        val active = _localState.value.activeTab ?: return
        updateTab(active.id) { it.copy(rendererCrashed = false, isLoading = true) }
        getOrCreateWebEngine(active.id)?.loadUrl(active.url)
    }

    fun dismissSslErrorAndGoBack() {
        val active = _localState.value.activeTab ?: return
        updateTab(active.id) { it.copy(sslErrorHost = null, sslErrorMessage = null) }
        if (!goBack()) goHome()
    }

    // ---- Universal Long-Press Media Menu ----
    fun openMediaContextMenu(initialInfo: DetectedMediaInfo) {
        _localState.update { it.copy(pendingMediaMenu = initialInfo) }
        if (initialInfo.isResolving) {
            mediaResolveJob?.cancel()
            mediaResolveJob = viewModelScope.launch {
                val resolved = MediaDetectionEngine.resolveRemoteMetadata(initialInfo, ServiceLocator.okHttpClient)
                _localState.update { state ->
                    if (state.pendingMediaMenu?.primaryUrl == initialInfo.primaryUrl) {
                        state.copy(pendingMediaMenu = resolved)
                    } else state
                }
            }
        }
    }

    fun dismissMediaContextMenu() {
        mediaResolveJob?.cancel()
        _localState.update { it.copy(pendingMediaMenu = null) }
    }

    fun downloadDetectedMedia(selectedUrl: String? = null) {
        val info = _localState.value.pendingMediaMenu ?: return
        val targetUrl = selectedUrl?.takeIf { it.isNotBlank() } ?: info.primaryUrl
        if (!info.isDownloadable) {
            toast(info.restrictionReason ?: "Direct download unavailable for this stream")
            return
        }
        downloadEngine.enqueueAndStart(
            url = targetUrl,
            customFileName = info.fileName,
            mimeType = info.mimeType,
            sourcePageUrl = info.pageUrl,
            mediaWidth = info.width,
            mediaHeight = info.height
        )
        dismissMediaContextMenu()
        toast("Downloading to Private Library…")
    }

    fun copyMediaUrl(url: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Media URL", url))
        toast("Address copied")
    }

    fun shareMediaUrl(url: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            getApplication<Application>().startActivity(
                Intent.createChooser(intent, "Share Media Link").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            toast("Unable to share media link")
        }
    }

    // ---- Private Download Library, Viewers & Explicit User Export ----
    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            val priv = downloadEngine.getPrivateStorageUsageBytes()
            val cache = downloadEngine.getDownloadCacheBytes()
            _localState.update { it.copy(privateStorageBytes = priv, downloadCacheBytes = cache) }
        }
    }

    fun syncPrivateDownloads() {
        viewModelScope.launch(Dispatchers.IO) {
            val missing = downloadEngine.syncMissingFiles(_localState.value.downloads)
            if (missing > 0) {
                viewModelScope.launch(Dispatchers.Main) { toast("$missing missing/corrupted file(s) flagged") }
            }
            refreshStorageStats()
        }
    }

    fun toggleDownloadFavorite(item: DownloadEntity) = viewModelScope.launch {
        repos.downloads.setFavorite(item.id, !item.isFavorite)
    }

    fun renameDownload(item: DownloadEntity, newName: String) = viewModelScope.launch(Dispatchers.IO) {
        val res = downloadEngine.renameDownload(item, newName)
        launch(Dispatchers.Main) {
            res.onSuccess { toast("Renamed to $it") }.onFailure { toast(it.message ?: "Rename failed") }
        }
    }

    fun deleteDownloadsBatch(items: List<DownloadEntity>) = viewModelScope.launch {
        downloadEngine.deleteMany(items)
        refreshStorageStats()
        toast("Removed ${items.size} item(s)")
    }

    fun clearDownloadCache() = viewModelScope.launch(Dispatchers.IO) {
        val freed = downloadEngine.clearDownloadCache()
        refreshStorageStats()
        launch(Dispatchers.Main) {
            toast("Cleared ${freed / 1024} KB of download cache")
        }
    }

    fun clearAllPrivateDownloads() = viewModelScope.launch {
        downloadEngine.clearAllPrivateDownloads(_localState.value.downloads)
        refreshStorageStats()
        toast("All private downloads deleted")
    }

    fun openInternalViewer(item: DownloadEntity) {
        _localState.update { it.copy(viewerDownloadTarget = item) }
    }

    fun closeInternalViewer() {
        _localState.update { it.copy(viewerDownloadTarget = null) }
    }

    fun exportToGallery(item: DownloadEntity) = viewModelScope.launch {
        val res = privateExportManager.saveToGallery(item)
        res.onSuccess { toast(it) }.onFailure { toast(it.message ?: "Gallery export failed") }
    }

    fun exportToPublicDownloads(item: DownloadEntity) = viewModelScope.launch {
        val res = privateExportManager.exportToPublicDownloads(item)
        res.onSuccess { toast(it) }.onFailure { toast(it.message ?: "Export failed") }
    }

    fun requestSafExport(item: DownloadEntity) {
        _localState.update { it.copy(safExportCandidate = item) }
    }

    fun completeSafExport(destUri: Uri?) {
        val candidate = _localState.value.safExportCandidate
        _localState.update { it.copy(safExportCandidate = null) }
        if (candidate == null || destUri == null) return
        viewModelScope.launch {
            val res = privateExportManager.exportToSafUri(candidate, destUri)
            res.onSuccess { toast(it) }.onFailure { toast(it.message ?: "Export failed") }
        }
    }

    fun shareDownloadFile(item: DownloadEntity) {
        val intent = privateExportManager.buildShareIntent(item)
        if (intent != null) {
            runCatching {
                getApplication<Application>().startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure {
                toast("No app available to share this file")
            }
        } else {
            toast("File not available to share")
        }
    }

    fun openDownloadWithApp(item: DownloadEntity) {
        val intent = privateExportManager.buildOpenWithIntent(item)
        if (intent != null) {
            runCatching { getApplication<Application>().startActivity(intent) }.onFailure {
                toast("No app installed to open this file type")
            }
        } else {
            toast("File missing from private storage")
        }
    }

    // ---- Navigation & Omnibox ----
    fun openOmnibox() {
        val current = _localState.value.activeTab
        val prefill = if (current == null || current.isHome) "" else current.url
        _localState.update {
            it.copy(
                activeOverlay = BrowserOverlay.OMNIBOX,
                omniboxQuery = prefill,
                instantAnswer = OmniboxIntelligence.computeInstantAnswer(prefill)
            )
        }
    }

    fun onOmniboxQueryChange(query: String) {
        _localState.update {
            it.copy(
                omniboxQuery = query,
                instantAnswer = OmniboxIntelligence.computeInstantAnswer(query)
            )
        }
        suggestionJob?.cancel()
        if (latestPrefs.enableSearchSuggestions && query.trim().length >= 2 && !OmniboxIntelligence.isLikelyUrl(query)) {
            suggestionJob = viewModelScope.launch {
                delay(220L)
                val results = OmniboxIntelligence.fetchSuggestions(
                    query = query,
                    engine = _localState.value.activeSearchEngine,
                    client = ServiceLocator.okHttpClient
                )
                _localState.update { it.copy(omniboxSuggestions = results) }
            }
        } else {
            _localState.update { it.copy(omniboxSuggestions = emptyList()) }
        }
    }

    fun deleteOmniboxSuggestion(suggestion: String) {
        _localState.update { it.copy(omniboxSuggestions = it.omniboxSuggestions - suggestion) }
    }

    fun submitOmnibox(rawInput: String = _localState.value.omniboxQuery, overrideEngine: SearchEngineEntity? = null) {
        val input = rawInput.trim()
        if (input.isEmpty()) return
        runCatching {
            val state = _localState.value
            val aiEngine = if (latestPrefs.aiSearchMode && overrideEngine == null && !OmniboxIntelligence.isLikelyUrl(input)) {
                state.searchEngines.firstOrNull {
                    it.shortcutKeyword.equals("pp", true) || it.name.contains("Perplexity", true) || it.name.contains("You", true)
                }
            } else null
            val chosenOverride = overrideEngine ?: aiEngine
            var isSearchQuery = chosenOverride != null || !OmniboxIntelligence.isLikelyUrl(input)
            val targetUrl = if (chosenOverride != null) {
                OmniboxIntelligence.buildSearchUrl(chosenOverride, input)
            } else {
                when (val resolved = OmniboxIntelligence.resolve(input, state.searchEngines, state.activeSearchEngine, latestPrefs.httpsOnlyMode)) {
                    is ResolvedOmniboxInput.OpenUrl -> {
                        isSearchQuery = false
                        resolved.url
                    }
                    is ResolvedOmniboxInput.Search -> {
                        isSearchQuery = true
                        resolved.resolvedUrl
                    }
                }
            }
            val isGhost = state.isGhostModeView || state.activeTab?.isGhost == true
            if (isSearchQuery && !isGhost) {
                viewModelScope.launch {
                    runCatching { prefsManager.recordSearchHistoryQuery(input) }
                }
            }
            navigateToUrl(targetUrl)
        }.onFailure { e ->
            android.util.Log.e("BrowserViewModel", "submitOmnibox failed for '$input'", e)
            runCatching {
                val fallbackEngine = _localState.value.activeSearchEngine
                val fallbackUrl = OmniboxIntelligence.buildSearchUrl(fallbackEngine, input)
                navigateToUrl(fallbackUrl)
            }.onFailure {
                toast("Could not open search")
            }
        }
    }

    fun deleteSearchHistoryItem(query: String) {
        _localState.update { it.copy(omniboxSuggestions = it.omniboxSuggestions - query) }
        viewModelScope.launch {
            runCatching { prefsManager.deleteSearchHistoryQuery(query) }
        }
        toast("Removed \"$query\" from search history")
    }

    fun clearAllSearchHistory() {
        _localState.update { it.copy(omniboxSuggestions = emptyList()) }
        viewModelScope.launch {
            runCatching { prefsManager.clearSearchHistory() }
        }
        toast("Search history cleared")
    }

    fun toggleAiSearchMode() {
        val next = !latestPrefs.aiSearchMode
        viewModelScope.launch { prefsManager.setBooleanFlag(PrefKeys.AI_SEARCH_MODE, next) }
        toast(if (next) "AI Search mode ON" else "Standard Web Search ON")
    }

    fun toggleStealthOnionMode() {
        val next = !_localState.value.stealthStatus.isStealthEnabled
        playSound(if (next) BrowserSound.SHIELD_LOCK else BrowserSound.TOGGLE_OFF)
        pendingStealthTarget = next
        val epoch = routingEpoch.incrementAndGet()
        routingJob?.cancel()
        val updatedPrefs = latestPrefs.copy(stealthOnionModeEnabled = next)
        latestPrefs = updatedPrefs
        lastRoutingSignature = StealthRoutingSignature(
            stealthEnabled = next,
            proxyType = updatedPrefs.proxyType,
            proxyHost = updatedPrefs.proxyHost,
            proxyPort = updatedPrefs.proxyPort
        )
        _localState.update {
            it.copy(
                preferences = it.preferences.copy(stealthOnionModeEnabled = next),
                stealthStatus = it.stealthStatus.copy(
                    isStealthEnabled = next,
                    summary = if (next) "Enabling Stealth Shield…" else "Standard connection"
                )
            )
        }
        routingJob = viewModelScope.launch(Dispatchers.IO) {
            val routing = StealthOnionController.applyRouting(
                stealthEnabled = next,
                proxyType = updatedPrefs.proxyType,
                proxyHost = updatedPrefs.proxyHost,
                proxyPort = updatedPrefs.proxyPort
            )
            if (isActive && routingEpoch.get() == epoch) {
                _localState.update { it.copy(stealthStatus = routing) }
            }
        }
        viewModelScope.launch {
            prefsManager.setBooleanFlag(PrefKeys.STEALTH_ONION_MODE, next)
            val msg = if (next) "Stealth Onion Mode ON" else "Stealth Onion Mode OFF"
            toast(msg)
            speakIfEnabled(if (next) "Stealth Onion Mode enabled. Device fingerprint hidden." else "Stealth Onion Mode turned off.")
        }
    }

    fun translateCurrentPage() {
        val active = _localState.value.activeTab ?: return
        if (active.isHome || active.url.isBlank() || !active.url.startsWith("http")) {
            toast("Open a web page to translate")
            return
        }
        val encoded = java.net.URLEncoder.encode(active.url, "UTF-8")
        navigateToUrl("https://translate.google.com/translate?sl=auto&tl=en&u=$encoded")
    }

    fun summarizeCurrentPage() {
        val article = _localState.value.readerArticle ?: return
        val bullets = PageSummarizer.summarize(article.title, article.contentParagraphs, maxBullets = 4)
        _localState.update { it.copy(summaryBullets = bullets) }
        toast("Summarized on device")
    }

    fun setMcpEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsManager.setBooleanFlag(PrefKeys.MCP_ENABLED, enabled)
            if (enabled) {
                val ok = mcpServer.start(latestPrefs.mcpPort)
                toast(if (ok) "MCP server running on 127.0.0.1:${latestPrefs.mcpPort}" else "Failed to start MCP server")
            } else {
                mcpServer.stop()
                toast("MCP server stopped")
            }
        }
    }

    private fun createMcpBridge(): McpBrowserBridge = object : McpBrowserBridge {
        override fun openUrl(url: String): String {
            viewModelScope.launch(Dispatchers.Main) { openNewTab(url = url, isGhost = false) }
            return "Opened $url in a new normal tab."
        }

        override fun searchWeb(query: String, engineKeyword: String?): String {
            val state = _localState.value
            val engine = engineKeyword?.let { kw ->
                state.searchEngines.firstOrNull { it.shortcutKeyword.equals(kw, true) }
            } ?: state.defaultNormalEngine
            val targetUrl = OmniboxIntelligence.buildSearchUrl(engine, query)
            viewModelScope.launch(Dispatchers.Main) { openNewTab(url = targetUrl, isGhost = false) }
            return "Searching '${query}' via ${engine.name}."
        }

        override fun getActiveTabJson(): JSONObject {
            val tab = _localState.value.activeTab
            if (tab == null || tab.isGhost) {
                return JSONObject().put("hidden", true).put("reason", "No active normal tab (Ghost tabs are hidden)")
            }
            return JSONObject()
                .put("id", tab.id)
                .put("title", tab.title)
                .put("url", if (tab.isHome) "about:home" else tab.url)
                .put("isLoading", tab.isLoading)
        }

        override fun listNormalTabsJson(): JSONArray {
            val arr = JSONArray()
            _localState.value.tabs.filterNot { it.isGhost }.forEach { tab ->
                arr.put(
                    JSONObject()
                        .put("id", tab.id)
                        .put("title", tab.title)
                        .put("url", if (tab.isHome) "about:home" else tab.url)
                        .put("isActive", tab.id == _localState.value.activeTabId)
                )
            }
            return arr
        }

        override fun extractActivePageText(): String {
            val tab = _localState.value.activeTab
            if (tab == null || tab.isGhost) return "No readable normal tab is active."
            val article = _localState.value.readerArticle
            if (article != null) {
                return buildString {
                    appendLine(article.title)
                    appendLine()
                    article.contentParagraphs.take(20).forEach { appendLine(it) }
                }
            }
            return "Active tab: ${tab.title} (${tab.url}). Open Reader Mode for full extracted article text."
        }

        override fun summarizeActivePage(): List<String> {
            val article = _localState.value.readerArticle
            return if (article != null) {
                PageSummarizer.summarize(article.title, article.contentParagraphs, maxBullets = 4)
            } else {
                val tab = _localState.value.activeTab
                if (tab != null && !tab.isGhost) listOf("Current tab: ${tab.title}", "URL: ${tab.url}") else emptyList()
            }
        }

        override fun listBookmarksJson(): JSONArray {
            val arr = JSONArray()
            _localState.value.bookmarks.filterNot { it.isFolder }.take(50).forEach { bm ->
                arr.put(JSONObject().put("title", bm.title).put("url", bm.url))
            }
            return arr
        }

        override fun setAiFilterBeta(enabled: Boolean): Boolean {
            viewModelScope.launch { prefsManager.setBooleanFlag("ai_content_filter_beta", enabled) }
            return enabled
        }
    }

    fun searchWithEngine(query: String, engine: SearchEngineEntity) {
        val q = query.trim()
        if (q.isEmpty()) return
        runCatching {
            val state = _localState.value
            val isGhost = state.isGhostModeView || state.activeTab?.isGhost == true
            if (!isGhost) {
                viewModelScope.launch {
                    runCatching { prefsManager.recordSearchHistoryQuery(q) }
                }
            }
            navigateToUrl(OmniboxIntelligence.buildSearchUrl(engine, q))
        }.onFailure { e ->
            android.util.Log.e("BrowserViewModel", "searchWithEngine failed", e)
            toast("Could not start search")
        }
    }

    fun navigateToUrl(url: String) {
        val active = _localState.value.activeTab ?: return
        val safeUrl = url.trim()
        if (safeUrl.isEmpty()) return

        runCatching {
            // Evaluate 18+ Protection + Website Lock BEFORE navigating
            val adultCheck = AdultContentProtectionEngine.checkUrl(safeUrl, latestPrefs.adultContentProtectionEnabled)
            if (adultCheck.isBlocked) {
                updateTab(active.id) {
                    it.copy(isHome = false, isLoading = false, adultBlockedDomain = adultCheck.domain, adultBlockedCategory = adultCheck.category)
                }
                _localState.update { it.copy(activeOverlay = BrowserOverlay.NONE, omniboxSuggestions = emptyList()) }
                queueBlockedMetrics(adultBlocks = 1L)
                return
            }

            val lockDecision = websiteLockController.evaluateTopLevelNavigation(
                tabId = active.id,
                currentUrl = active.url,
                destinationUrl = safeUrl,
                hasUserGesture = true,
                isRedirect = false,
                isNewWindowRequest = false,
                prefs = latestPrefs,
                adBlocker = adBlocker
            )
            when (lockDecision) {
                is NavigationDecision.BlockByWebsiteLock -> {
                    handleWebsiteLockBlock(active.id, lockDecision.destinationUrl, lockDecision.destinationDomain, lockDecision.reason)
                    _localState.update { it.copy(activeOverlay = BrowserOverlay.NONE) }
                    return
                }
                is NavigationDecision.BlockMalicious -> {
                    val isDl = lockDecision.isDangerousDownload || ThreatShieldEngine.isLikelyDownloadUrl(lockDecision.destinationUrl)
                    _localState.update {
                        it.copy(
                            activeOverlay = BrowserOverlay.NONE,
                            pendingHarmfulSitePrompt = HarmfulSitePromptState(
                                tabId = active.id,
                                url = lockDecision.destinationUrl,
                                domain = lockDecision.destinationDomain,
                                reason = lockDecision.reason,
                                isDangerousDownload = isDl,
                                mimeType = if (isDl) ThreatShieldEngine.inferMimeTypeForUrl(lockDecision.destinationUrl) else ""
                            )
                        )
                    }
                    playSound(BrowserSound.SHIELD_LOCK)
                    return
                }
                else -> Unit
            }

            updateTab(active.id) {
                it.copy(
                    url = safeUrl,
                    isHome = false,
                    isLoading = true,
                    progress = 5,
                    isReaderMode = false,
                    blockedCount = 0,
                    adultBlockedDomain = null,
                    adultBlockedCategory = null,
                    sslErrorHost = null,
                    sslErrorMessage = null,
                    rendererCrashed = false
                )
            }
            playSound(BrowserSound.SEARCH_LAUNCH)
            fullscreenController.exitFullscreen()
            _localState.update {
                it.copy(
                    activeOverlay = BrowserOverlay.NONE,
                    isToolbarHidden = false,
                    isFullscreenVideo = false,
                    omniboxSuggestions = emptyList(),
                    instantAnswer = null
                )
            }
            getOrCreateWebEngine(active.id, autoLoadInitialUrl = false)?.let { eng ->
                if (!eng.isEngineDestroyed()) {
                    eng.onResume()
                    runCatching { eng.webView.visibility = View.VISIBLE }
                    eng.loadUrl(safeUrl)
                    runCatching {
                        eng.webView.requestLayout()
                        eng.webView.invalidate()
                    }
                }
            }
        }.onFailure { e ->
            android.util.Log.e("BrowserViewModel", "navigateToUrl failed for $safeUrl", e)
            toast("Could not load page securely")
            updateTab(active.id) { it.copy(isLoading = false, isHome = true) }
        }
    }

    fun goHome() {
        val active = _localState.value.activeTab ?: return
        fullscreenController.exitFullscreen()
        updateTab(active.id) {
            it.copy(
                isHome = true,
                url = "",
                title = "New Tab",
                isLoading = false,
                progress = 0,
                isReaderMode = false,
                adultBlockedDomain = null,
                sslErrorHost = null,
                rendererCrashed = false
            )
        }
        _localState.update { it.copy(activeOverlay = BrowserOverlay.NONE, isToolbarHidden = false, isFullscreenVideo = false) }
    }

    fun exitFullscreen() {
        fullscreenController.exitFullscreen()
        _localState.update { it.copy(isFullscreenVideo = false, isToolbarHidden = false) }
        val activeId = _localState.value.activeTabId
        engines[activeId]?.let { eng ->
            eng.onResume()
            eng.webView.requestLayout()
            eng.webView.invalidate()
        }
    }

    fun goBack(): Boolean {
        val state = _localState.value
        if (state.isFullscreenVideo) {
            exitFullscreen()
            return true
        }
        if (state.viewerDownloadTarget != null) {
            closeInternalViewer()
            return true
        }
        if (state.pendingMediaMenu != null) {
            dismissMediaContextMenu()
            return true
        }
        if (state.activeOverlay != BrowserOverlay.NONE) {
            _localState.update { it.copy(activeOverlay = BrowserOverlay.NONE) }
            return true
        }
        val active = state.activeTab ?: return false
        if (active.isReaderMode) {
            updateTab(active.id) { it.copy(isReaderMode = false) }
            return true
        }
        if (active.adultBlockedDomain != null || active.sslErrorHost != null) {
            updateTab(active.id) { it.copy(adultBlockedDomain = null, sslErrorHost = null) }
            goHome()
            return true
        }
        if (active.isHome) return false
        val engine = engines[active.id]
        if (engine != null && engine.goBack()) return true
        goHome()
        return true
    }

    fun goForward() {
        val active = _localState.value.activeTab ?: return
        engines[active.id]?.goForward()
    }

    fun reloadOrStop() {
        val active = _localState.value.activeTab ?: return
        if (active.rendererCrashed) {
            recoverCrashedActiveTab()
            return
        }
        val engine = engines[active.id] ?: return
        if (active.isLoading) engine.stopLoading() else engine.reload()
    }

    fun pasteAndGo() {
        val app = getApplication<Application>()
        val clip = runCatching {
            val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val primary = cm?.primaryClip
            if (primary != null && primary.itemCount > 0) {
                primary.getItemAt(0)?.coerceToText(app)?.toString()?.trim().orEmpty()
            } else {
                ""
            }
        }.onFailure { e ->
            android.util.Log.w("BrowserViewModel", "Clipboard read denied or unavailable", e)
        }.getOrDefault("")
        if (clip.isNotBlank()) submitOmnibox(clip) else toast("Clipboard is empty")
    }

    // ---- Tab Management & Workspaces ----
    fun openNewTab(url: String? = null, isGhost: Boolean = _localState.value.isGhostModeView) {
        fullscreenController.exitFullscreen()
        val tabId = UUID.randomUUID().toString()
        val tab = BrowserTab(
            id = tabId,
            workspaceId = latestPrefs.activeWorkspaceId,
            url = url.orEmpty(),
            title = if (url.isNullOrBlank()) "New Tab" else OmniboxIntelligence.extractHost(url),
            isHome = url.isNullOrBlank(),
            isGhost = isGhost
        )
        _localState.update {
            it.copy(
                tabs = it.tabs + tab,
                activeTabId = tabId,
                isGhostModeView = isGhost,
                activeOverlay = BrowserOverlay.NONE,
                isToolbarHidden = false,
                isFullscreenVideo = false
            )
        }
        engines.forEach { (id, eng) ->
            if (id != tabId) eng.onPause()
        }
        playSound(BrowserSound.TAB_OPEN)
        if (!url.isNullOrBlank()) navigateToUrl(url)
    }

    fun selectTab(tabId: String) {
        val target = _localState.value.tabs.firstOrNull { it.id == tabId } ?: return
        fullscreenController.exitFullscreen()
        _localState.update {
            it.copy(
                activeTabId = tabId,
                isGhostModeView = target.isGhost,
                activeOverlay = BrowserOverlay.NONE,
                isToolbarHidden = false,
                isFullscreenVideo = false
            )
        }
        if (!target.isHome) getOrCreateWebEngine(tabId)
        engines.forEach { (id, eng) ->
            eng.configureSettings(latestPrefs, isActiveTab = (id == tabId))
            if (id == tabId) {
                eng.onResume()
                eng.webView.visibility = View.VISIBLE
                eng.webView.requestLayout()
                eng.webView.invalidate()
            } else {
                eng.onPause()
            }
        }
    }

    fun switchAdjacentTab(direction: Int) {
        val visible = _localState.value.visibleTabs
        if (visible.size < 2) return
        val idx = visible.indexOfFirst { it.id == _localState.value.activeTabId }
        if (idx < 0) return
        val next = (idx + direction + visible.size) % visible.size
        selectTab(visible[next].id)
    }

    fun closeTab(tabId: String) {
        val state = _localState.value
        val target = state.tabs.firstOrNull { it.id == tabId } ?: return
        if (state.activeTabId == tabId) {
            fullscreenController.exitFullscreen()
        }
        engines.remove(tabId)?.destroy()
        websiteLockController.removeTab(tabId)
        if (!target.isGhost && !target.isHome && target.url.isNotBlank()) {
            viewModelScope.launch {
                repos.closedTabs.push(target.title, target.url, target.workspaceId, false)
            }
        }
        val remaining = state.tabs.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab(id = UUID.randomUUID().toString(), workspaceId = latestPrefs.activeWorkspaceId, isGhost = state.isGhostModeView)
            _localState.update {
                it.copy(
                    tabs = listOf(fresh),
                    activeTabId = fresh.id,
                    lastClosedTab = target,
                    secondaryTabId = null,
                    isSplitScreen = false,
                    isFullscreenVideo = false
                )
            }
            return
        }
        val newActive = if (state.activeTabId == tabId) {
            remaining.lastOrNull { it.isGhost == state.isGhostModeView }?.id ?: remaining.last().id
        } else {
            state.activeTabId
        }
        val newActiveTab = remaining.firstOrNull { it.id == newActive }
        _localState.update {
            it.copy(
                tabs = remaining,
                activeTabId = newActive,
                isGhostModeView = newActiveTab?.isGhost ?: it.isGhostModeView,
                lastClosedTab = target,
                secondaryTabId = if (it.secondaryTabId == tabId) null else it.secondaryTabId,
                isSplitScreen = if (it.secondaryTabId == tabId) false else it.isSplitScreen,
                isFullscreenVideo = if (state.activeTabId == tabId) false else it.isFullscreenVideo
            )
        }
        if (newActiveTab != null && !newActiveTab.isHome) {
            getOrCreateWebEngine(newActive)?.onResume()
        }
    }

    fun undoCloseTab() {
        val closed = _localState.value.lastClosedTab ?: return
        _localState.update { it.copy(lastClosedTab = null) }
        openNewTab(url = closed.url.ifBlank { null }, isGhost = closed.isGhost)
    }

    fun togglePinTab(tabId: String) = updateTab(tabId) { it.copy(isPinned = !it.isPinned) }

    fun toggleMuteTab(tabId: String) {
        val tab = _localState.value.tabs.firstOrNull { it.id == tabId } ?: return
        val next = !tab.isMuted
        engines[tabId]?.setMuted(next)
        updateTab(tabId) { it.copy(isMuted = next) }
    }

    fun duplicateTab(tabId: String) {
        val src = _localState.value.tabs.firstOrNull { it.id == tabId } ?: return
        openNewTab(url = src.url.ifBlank { null }, isGhost = src.isGhost)
    }

    fun toggleGhostModeView(ghost: Boolean) {
        fullscreenController.exitFullscreen()
        if (_localState.value.isGhostModeView == ghost) {
            _localState.update {
                it.copy(
                    activeOverlay = BrowserOverlay.NONE,
                    isToolbarHidden = false,
                    isFullscreenVideo = false
                )
            }
            playSound(BrowserSound.TAP)
            return
        }
        playSound(if (ghost) BrowserSound.MODE_GHOST else BrowserSound.MODE_NORMAL)
        speakIfEnabled(if (ghost) "Zero-Trace Ghost Mode active. Sites get blocked from cookies, storage, and tracking APIs." else "Normal Mode active. Your logins stay synced across search engines.")
        val existing = _localState.value.tabs.firstOrNull { it.isGhost == ghost }
        if (existing != null) {
            _localState.update {
                it.copy(
                    isGhostModeView = ghost,
                    activeTabId = existing.id,
                    activeOverlay = BrowserOverlay.NONE,
                    isToolbarHidden = false,
                    isFullscreenVideo = false
                )
            }
            if (!existing.isHome) getOrCreateWebEngine(existing.id)
            engines.forEach { (id, eng) ->
                eng.configureSettings(latestPrefs, isActiveTab = (id == existing.id))
                if (id == existing.id) {
                    eng.onResume()
                    eng.webView.visibility = View.VISIBLE
                    eng.webView.requestLayout()
                    eng.webView.invalidate()
                } else {
                    eng.onPause()
                }
            }
        } else {
            openNewTab(url = null, isGhost = ghost)
        }
    }

    fun toggleSplitScreen() {
        val state = _localState.value
        if (state.isSplitScreen) {
            _localState.update { it.copy(isSplitScreen = false, secondaryTabId = null) }
        } else {
            val other = state.tabs.firstOrNull { it.id != state.activeTabId && it.isGhost == state.isGhostModeView }
            val secId = other?.id ?: UUID.randomUUID().toString().also { newId ->
                val newTab = BrowserTab(id = newId, workspaceId = latestPrefs.activeWorkspaceId, isGhost = state.isGhostModeView)
                _localState.update { it.copy(tabs = it.tabs + newTab) }
            }
            _localState.update { it.copy(isSplitScreen = true, secondaryTabId = secId, activeOverlay = BrowserOverlay.NONE) }
        }
    }

    fun selectWorkspace(workspaceId: Long) {
        fullscreenController.exitFullscreen()
        viewModelScope.launch { prefsManager.setActiveWorkspace(workspaceId) }
        val wsTab = _localState.value.tabs.firstOrNull { !it.isGhost && it.workspaceId == workspaceId }
        val nextId = if (wsTab != null) {
            _localState.update {
                it.copy(
                    activeTabId = wsTab.id,
                    isGhostModeView = false,
                    activeOverlay = BrowserOverlay.NONE,
                    isToolbarHidden = false,
                    isFullscreenVideo = false
                )
            }
            wsTab.id
        } else {
            val newTab = BrowserTab(id = UUID.randomUUID().toString(), workspaceId = workspaceId, isGhost = false)
            _localState.update {
                it.copy(
                    tabs = it.tabs + newTab,
                    activeTabId = newTab.id,
                    isGhostModeView = false,
                    activeOverlay = BrowserOverlay.NONE,
                    isToolbarHidden = false,
                    isFullscreenVideo = false
                )
            }
            newTab.id
        }
        val selectedTab = _localState.value.tabs.firstOrNull { it.id == nextId }
        if (selectedTab != null && !selectedTab.isHome) {
            getOrCreateWebEngine(nextId)
        }
        engines.forEach { (id, eng) ->
            eng.configureSettings(latestPrefs, isActiveTab = (id == nextId))
            if (id == nextId) {
                eng.onResume()
                eng.webView.visibility = View.VISIBLE
                eng.webView.requestLayout()
                eng.webView.invalidate()
            } else {
                eng.onPause()
            }
        }
    }

    fun createWorkspace(name: String, iconName: String = "compass", accentHex: String = "#F4F6F9") {
        viewModelScope.launch {
            repos.workspaces.save(WorkspaceEntity(name = name.trim(), iconName = iconName, accentHex = accentHex))
        }
    }

    // ---- Power Tools ----
    fun toggleDesktopMode() {
        val active = _localState.value.activeTab ?: return
        val next = !active.isDesktopMode
        updateTab(active.id) { it.copy(isDesktopMode = next) }
        engines[active.id]?.setDesktopMode(next, null)
        toast(if (next) "Desktop site enabled" else "Mobile site enabled")
    }

    fun toggleForcedDarkModeGlobal() {
        val next = !latestPrefs.forcedDarkModeGlobal
        viewModelScope.launch { prefsManager.setBooleanFlag(PrefKeys.FORCED_DARK, next) }
        engines.values.forEach { engine ->
            engine.evaluateJavascript(
                if (next) PrivacyScripts.SMART_DARK_MODE_SCRIPT else PrivacyScripts.REMOVE_DARK_MODE_SCRIPT,
                null
            )
        }
        toast(if (next) "Smart Dark Mode ON" else "Smart Dark Mode OFF")
    }

    fun openReaderMode() {
        val active = _localState.value.activeTab ?: return
        val engine = engines[active.id] ?: return
        engine.evaluateJavascript(PrivacyScripts.READER_MODE_EXTRACT_SCRIPT) { rawJson ->
            val cleaned = rawJson?.trim()?.let {
                if (it.startsWith("\"") && it.endsWith("\"")) {
                    it.substring(1, it.length - 1).replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "\n")
                } else it
            }.orEmpty()
            runCatching {
                val obj = JSONObject(cleaned)
                val parasJson = obj.optJSONArray("paragraphs")
                val paras = buildList {
                    if (parasJson != null) {
                        for (i in 0 until parasJson.length()) {
                            parasJson.optString(i)?.takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                }
                val words = paras.sumOf { it.split(" ").size }
                val article = ReaderArticle(
                    title = obj.optString("title", active.title),
                    byline = obj.optString("byline", ""),
                    siteName = obj.optString("siteName", OmniboxIntelligence.extractHost(active.url)),
                    contentParagraphs = paras.ifEmpty { listOf("No readable article text found on this page.") },
                    estimatedMinutes = (words / 200).coerceAtLeast(1)
                )
                updateTab(active.id) { it.copy(isReaderMode = true) }
                _localState.update { it.copy(readerArticle = article, summaryBullets = emptyList(), activeOverlay = BrowserOverlay.READER) }
            }.onFailure {
                toast("Reader view unavailable for this page")
            }
        }
    }

    fun updateFindInPage(query: String) {
        val active = _localState.value.activeTab ?: return
        updateTab(active.id) { it.copy(findInPageQuery = query) }
        val engine = engines[active.id] ?: return
        if (query.isBlank()) engine.clearMatches() else engine.findAllAsync(query)
    }

    fun findNext(forward: Boolean) {
        val active = _localState.value.activeTab ?: return
        engines[active.id]?.findNext(forward)
    }

    fun activateElementZapper() {
        val active = _localState.value.activeTab ?: return
        engines[active.id]?.evaluateJavascript(PrivacyScripts.ENABLE_ELEMENT_ZAPPER_SCRIPT, null)
        setOverlay(BrowserOverlay.NONE)
        toast("Tap any element on the page to hide it")
    }

    fun setVideoSpeed(speed: Float) {
        val active = _localState.value.activeTab ?: return
        updateTab(active.id) { it.copy(mediaSpeed = speed) }
        engines[active.id]?.applyVideoSpeed(speed)
    }

    fun shareCurrentPage() {
        val active = _localState.value.activeTab ?: return
        if (active.url.isNotBlank()) {
            PageActionHelper.shareCleanUrl(getApplication(), active.title, active.url)
        }
    }

    fun saveCurrentPageAsPdf() {
        val active = _localState.value.activeTab ?: return
        val wv = engines[active.id]?.webView ?: return
        PageActionHelper.printOrSavePdf(getApplication(), wv, active.title)
    }

    fun saveCurrentScreenshot() {
        val active = _localState.value.activeTab ?: return
        val wv = engines[active.id]?.webView ?: return
        val ok = PageActionHelper.captureAndSaveScreenshot(getApplication(), wv, active.title)
        toast(if (ok) "Screenshot saved to Pictures/AyushKhoj" else "Could not capture screenshot")
    }

    fun saveCurrentOfflineMhtml() {
        val active = _localState.value.activeTab ?: return
        val wv = engines[active.id]?.webView ?: return
        PageActionHelper.saveOfflineMhtml(getApplication(), wv, active.title) { path ->
            toast(if (path != null) "Saved for offline reading" else "Offline save failed")
        }
    }

    fun pinCurrentWebApp() {
        val active = _localState.value.activeTab ?: return
        if (active.url.isNotBlank()) {
            val ok = PageActionHelper.pinWebAppShortcut(getApplication(), active.title, active.url)
            if (!ok) toast("Launcher does not support pinned shortcuts")
        }
    }

    fun toggleBookmarkCurrentPage() {
        val active = _localState.value.activeTab ?: return
        if (active.isHome || active.url.isBlank()) return
        viewModelScope.launch {
            val existing = repos.bookmarks.findByUrl(active.url)
            if (existing != null) {
                repos.bookmarks.deleteWithChildren(existing.id)
                toast("Bookmark removed")
            } else {
                repos.bookmarks.save(BookmarkEntity(title = active.title, url = active.url, workspaceId = active.workspaceId))
                toast("Bookmarked")
            }
        }
    }

    // ---- Burn Vault ----
    fun burnSession() {
        viewModelScope.launch {
            playSound(BrowserSound.BURN_SWEEP)
            speakIfEnabled("Clearing session data.")
            _localState.update { it.copy(isBurning = true, activeOverlay = BrowserOverlay.NONE) }
            try {
                fullscreenController.exitFullscreen()
                val activeViews = engines.values.map { it.webView }
                metricsFlushJob?.cancel()
                pendingAds.set(0L)
                pendingTrackers.set(0L)
                pendingBytes.set(0L)
                pendingAiBlocks.set(0L)
                pendingAdultBlocks.set(0L)
                BurnVaultController.burnSession(getApplication(), latestPrefs, repos, activeViews)
                if (latestPrefs.burnHistory) {
                    prefsManager.clearSearchHistory()
                }
                delay(550L)
                if (latestPrefs.burnTabs) {
                    engines.values.forEach { runCatching { it.destroy() } }
                    engines.clear()
                    websiteLockController.clearAll()
                    val fresh = BrowserTab(id = UUID.randomUUID().toString(), workspaceId = latestPrefs.activeWorkspaceId)
                    _localState.update { it.copy(tabs = listOf(fresh), activeTabId = fresh.id, secondaryTabId = null, isSplitScreen = false) }
                }
                synchronized(logLock) {
                    networkBuffer.clear()
                    consoleBuffer.clear()
                }
                toast("Session burned cleanly")
            } finally {
                _localState.update { it.copy(isBurning = false, consoleLogs = emptyList(), networkLogs = emptyList(), isFullscreenVideo = false) }
            }
        }
    }

    // ---- Privacy & Search Engine Controls ----
    fun toggleWhitelistForCurrentSite() {
        val host = OmniboxIntelligence.extractHost(_localState.value.activeTab?.url.orEmpty())
        if (host.isBlank()) return
        val next = !adBlocker.isWhitelisted(host)
        adBlocker.setWhitelisted(host, next)
        viewModelScope.launch {
            val existing = repos.sitePermissions.getForDomain(host)
            repos.sitePermissions.upsert(
                (existing ?: com.example.data.local.entity.SitePermissionEntity(domain = host)).copy(
                    adBlockerEnabled = !next,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        toast(if (next) "Shield paused for $host" else "Shield enabled for $host")
        reloadOrStop()
    }

    fun isCurrentSiteWhitelisted(): Boolean {
        val host = OmniboxIntelligence.extractHost(_localState.value.activeTab?.url.orEmpty())
        return host.isNotBlank() && adBlocker.isWhitelisted(host)
    }

    fun setDefaultNormalEngine(id: Long) = viewModelScope.launch { repos.searchEngines.setDefaultNormal(id) }
    fun setDefaultGhostEngine(id: Long) = viewModelScope.launch { repos.searchEngines.setDefaultGhost(id) }
    fun toggleEngineQuickBar(engine: SearchEngineEntity) = viewModelScope.launch {
        repos.searchEngines.update(engine.copy(isEnabledInQuickBar = !engine.isEnabledInQuickBar))
    }

    fun addCustomSearchEngine(name: String, template: String, keyword: String) {
        if (name.isBlank() || !template.startsWith("https://") || keyword.isBlank()) {
            toast("Enter name, keyword, and https:// URL with %s")
            return
        }
        viewModelScope.launch {
            repos.searchEngines.save(
                SearchEngineEntity(
                    name = name.trim(),
                    searchUrlTemplate = template.trim(),
                    shortcutKeyword = keyword.trim().lowercase().trimStart('!', '@'),
                    bangCommand = "!${keyword.trim().lowercase().trimStart('!', '@')}",
                    isBuiltIn = false,
                    accentHex = "#F4F6F9"
                )
            )
            toast("Added $name")
        }
    }

    fun deleteCustomSearchEngine(engine: SearchEngineEntity) = viewModelScope.launch {
        if (!engine.isBuiltIn) repos.searchEngines.delete(engine)
    }

    // ---- Bookmarks / History / Downloads / Userscripts / DevTools ----
    fun addBookmark(title: String, url: String, isSpeedDial: Boolean = false) = viewModelScope.launch {
        val clean = url.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }
        if (clean.length > 8) {
            repos.bookmarks.save(BookmarkEntity(title = title.trim().ifBlank { OmniboxIntelligence.extractHost(clean) }, url = clean, isSpeedDial = isSpeedDial))
            if (isSpeedDial) toast("Shortcut added")
        }
    }

    fun editBookmark(bm: BookmarkEntity, title: String, url: String) = viewModelScope.launch {
        val clean = url.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }
        if (clean.length > 8) {
            repos.bookmarks.update(bm.copy(title = title.trim().ifBlank { OmniboxIntelligence.extractHost(clean) }, url = clean))
            toast("Shortcut updated")
        }
    }

    fun deleteBookmark(id: Long) = viewModelScope.launch { repos.bookmarks.deleteWithChildren(id) }
    fun toggleBookmarkSpeedDial(bm: BookmarkEntity) = viewModelScope.launch {
        repos.bookmarks.update(bm.copy(isSpeedDial = !bm.isSpeedDial))
    }

    fun exportBookmarksHtml(): String = BookmarkHtmlCodec.exportToHtml(_localState.value.bookmarks)
    fun importBookmarksHtml(html: String) = viewModelScope.launch {
        val imported = BookmarkHtmlCodec.importFromHtml(html)
        imported.forEach { repos.bookmarks.save(it) }
        toast("Imported ${imported.size} bookmarks")
    }

    fun deleteHistoryItem(id: Long) = viewModelScope.launch { repos.history.deleteById(id) }
    fun deleteHistorySince(minutesAgo: Long) = viewModelScope.launch {
        repos.history.deleteSince(System.currentTimeMillis() - minutesAgo * 60_000L)
        toast("Cleared recent history")
    }

    fun clearAllHistory() = viewModelScope.launch {
        repos.history.clearAll()
        toast("All history cleared")
    }

    fun pauseDownload(id: Long) = downloadEngine.pause(id)
    fun resumeDownload(id: Long) = downloadEngine.startDownload(id)
    fun removeDownload(id: Long) = downloadEngine.cancelAndRemove(id)
    fun enqueueManualDownload(url: String, fileName: String) {
        downloadEngine.enqueueAndStart(url.trim(), fileName.trim().ifBlank { null })
        toast("Queued in Private Library")
    }

    fun toggleUserscript(script: UserscriptEntity) = viewModelScope.launch {
        repos.userscripts.setEnabled(script.id, !script.isEnabled)
    }

    fun addUserscript(name: String, match: String, js: String, css: String) = viewModelScope.launch {
        repos.userscripts.save(
            UserscriptEntity(
                name = name.ifBlank { "Custom Script" },
                matchPatterns = match.ifBlank { "*://*/*" },
                jsCode = js,
                cssCode = css,
                isEnabled = true,
                isBuiltIn = false
            )
        )
        toast("Userscript saved")
    }

    fun deleteCustomUserscript(id: Long) = viewModelScope.launch { repos.userscripts.deleteCustom(id) }

    fun refreshDevToolsSnapshots() {
        val netSnap: List<NetworkLogEntry>
        val conSnap: List<ConsoleLogEntry>
        synchronized(logLock) {
            netSnap = networkBuffer.toList()
            conSnap = consoleBuffer.toList()
        }
        _localState.update { it.copy(networkLogs = netSnap, consoleLogs = conSnap) }

        val active = _localState.value.activeTab ?: return
        val engine = engines[active.id] ?: return
        engine.evaluateJavascript(PrivacyScripts.PAGE_SOURCE_SCRIPT) { src ->
            _localState.update { it.copy(pageSource = unescapeJsString(src)) }
        }
        engine.evaluateJavascript(PrivacyScripts.INSPECT_STORAGE_SCRIPT) { dump ->
            _localState.update { it.copy(storageDump = unescapeJsString(dump)) }
        }
        engine.evaluateJavascript(PrivacyScripts.DOM_SUMMARY_SCRIPT) { dom ->
            _localState.update { it.copy(domSummary = unescapeJsString(dom)) }
        }
    }

    fun evaluateConsoleCommand(command: String) {
        val active = _localState.value.activeTab ?: return
        val engine = engines[active.id] ?: return
        engine.evaluateJavascript(command) { result ->
            val entry = ConsoleLogEntry(
                id = System.currentTimeMillis(),
                level = "EVAL",
                message = "> $command\n<= ${unescapeJsString(result)}",
                source = "console"
            )
            pushConsoleBuffer(entry)
        }
    }

    private fun unescapeJsString(raw: String?): String {
        val s = raw ?: return ""
        return if (s.startsWith("\"") && s.endsWith("\"") && s.length >= 2) {
            s.substring(1, s.length - 1).replace("\\n", "\n").replace("\\t", "\t").replace("\\\"", "\"").replace("\\\\", "\\")
        } else s
    }

    // ---- Customization & Settings Mutators ----
    fun setOverlay(overlay: BrowserOverlay) {
        _localState.update { it.copy(activeOverlay = overlay) }
        if (overlay == BrowserOverlay.DEVTOOLS) refreshDevToolsSnapshots()
        if (overlay == BrowserOverlay.PERFORMANCE_CENTER) refreshPerformanceCenterMetrics()
        if (overlay == BrowserOverlay.DOWNLOADS) syncPrivateDownloads()
    }

    fun selectTheme(preset: ThemePreset) = viewModelScope.launch {
        prefsManager.setThemePreset(preset)
        playSound(BrowserSound.TAP)
    }

    fun selectHomeUiStyle(style: HomeUiStyle) = viewModelScope.launch {
        prefsManager.setHomeUiStyle(style)
        playSound(BrowserSound.TOGGLE_ON)
    }

    fun resetAppearanceToDefaults() = viewModelScope.launch {
        prefsManager.resetAppearanceToDefaults()
        playSound(BrowserSound.TOGGLE_OFF)
        toast("Appearance reset to default")
    }

    fun selectSoundPack(pack: SoundPack) = viewModelScope.launch {
        prefsManager.setSoundPack(pack)
        BrowserSoundEngine.play(BrowserSound.TUTORIAL_STEP, pack, enabled = pack != SoundPack.OFF, volume = latestPrefs.soundVolume)
    }

    fun setSoundVolume(vol: Float) = viewModelScope.launch { prefsManager.setSoundVolume(vol) }
    fun selectAccent(hex: String) = viewModelScope.launch { prefsManager.setAccentHex(hex) }
    fun setCornerRadius(dp: Float) = viewModelScope.launch { prefsManager.setCornerRadius(dp) }
    fun setGlassOpacity(opacity: Float) = viewModelScope.launch { prefsManager.setGlassOpacity(opacity) }
    fun selectFont(preset: BrowserFontPreset) = viewModelScope.launch { prefsManager.setFontPreset(preset) }
    fun setWebTextZoom(percent: Int) = viewModelScope.launch { prefsManager.setWebTextZoom(percent) }
    fun selectToolbarLayout(mode: ToolbarLayoutMode) = viewModelScope.launch { prefsManager.setToolbarLayout(mode) }
    fun selectToolbarDensity(density: ToolbarDensity) = viewModelScope.launch { prefsManager.setToolbarDensity(density) }
    fun selectTabSwitcherStyle(style: TabSwitcherStyle) = viewModelScope.launch { prefsManager.setStringValue(PrefKeys.TAB_SWITCHER_STYLE, style.id) }
    fun setDohProvider(provider: DohProvider) = viewModelScope.launch { prefsManager.setStringValue(PrefKeys.DOH_PROVIDER, provider.id) }
    fun setUserAgentPreset(preset: UserAgentPreset) = viewModelScope.launch { prefsManager.setStringValue(PrefKeys.UA_PRESET, preset.id) }
    fun togglePref(key: String, value: Boolean) = viewModelScope.launch {
        if (!value && latestPrefs.userProfileMode.isMinorLocked &&
            (key == PrefKeys.ADULT_PROTECTION || key == PrefKeys.ADULT_SAFESEARCH)
        ) {
            toast("Locked in Minor Mode — cannot be turned off")
            return@launch
        }
        runCatching { prefsManager.setBooleanFlag(key, value) }
        playSound(if (value) BrowserSound.TOGGLE_ON else BrowserSound.TOGGLE_OFF)
    }

    fun selectDockLayoutMode(toolbarAtTop: Boolean, floatingDock: Boolean) = viewModelScope.launch {
        prefsManager.update { prefs ->
            prefs[androidx.datastore.preferences.core.booleanPreferencesKey(PrefKeys.TOOLBAR_AT_TOP)] = toolbarAtTop
            prefs[androidx.datastore.preferences.core.booleanPreferencesKey(PrefKeys.FLOATING_DOCK)] = floatingDock
            if (!toolbarAtTop && floatingDock) {
                prefs[androidx.datastore.preferences.core.stringPreferencesKey(PrefKeys.TOOLBAR_LAYOUT)] = ToolbarLayoutMode.FLOATING_PILL.id
            }
        }
        playSound(BrowserSound.TAP)
    }

    fun setSpeedDialColumns(cols: Int) = viewModelScope.launch { prefsManager.setIntValue(PrefKeys.SPEED_DIAL_COLS, cols.coerceIn(3, 5)) }

    fun prefetchDnsForPopularSites() {
        if (!latestPrefs.fastDnsPrefetchEnabled) return
        viewModelScope.launch(Dispatchers.IO) {
            listOf("www.google.com", "duckduckgo.com", "www.startpage.com", "en.wikipedia.org", "github.com").forEach { host ->
                runCatching { ServiceLocator.okHttpClient.dns.lookup(host) }
            }
        }
    }

    fun generateBackupJson(password: String?) = viewModelScope.launch {
        val json = EncryptedBackupManager.exportProfileJson(latestPrefs, repos, password)
        _localState.update { it.copy(exportedBackupJson = json) }
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Ayush Khoj Backup", json))
        toast(if (password.isNullOrBlank()) "Backup JSON copied to clipboard" else "AES-256 encrypted backup copied")
    }

    fun restoreBackupJson(payload: String, password: String?) = viewModelScope.launch {
        val res = EncryptedBackupManager.importProfileJson(payload, prefsManager, repos, password)
        res.onSuccess { toast(it) }.onFailure { toast(it.message ?: "Restore failed") }
    }

    fun updateAdFilterLists() = viewModelScope.launch {
        var added = 0
        _localState.value.filterLists.filter { it.isEnabled }.forEach { list ->
            added += adBlocker.updateFilterList(list.url, ServiceLocator.okHttpClient)
        }
        toast(if (added > 0) "Updated filters (+$added rules)" else "Filters already up to date")
    }

    fun selectDesignStylePreset(style: DesignStylePreset) = viewModelScope.launch { prefsManager.setStringValue("design_style_preset", style.id); playSound(BrowserSound.TAP) }
    fun selectColorSurfaceMode(mode: ColorSurfaceMode) = viewModelScope.launch { prefsManager.setStringValue("color_surface_mode", mode.id); playSound(BrowserSound.TAP) }
    fun selectUiDensityMode(mode: UiDensityMode) = viewModelScope.launch { prefsManager.setStringValue("ui_density_mode", mode.id); playSound(BrowserSound.TAP) }
    fun selectAnimationSpeed(speed: AnimationSpeedPreset) = viewModelScope.launch { prefsManager.setStringValue("animation_speed", speed.id); playSound(BrowserSound.TAP) }
    fun setUiScale(scale: Float) = viewModelScope.launch { prefsManager.setFloatValue("ui_scale", scale.coerceIn(0.85f, 1.35f)) }
    fun setBackgroundStyle(style: BackgroundStyle) = viewModelScope.launch { prefsManager.setStringValue("background_style", style.id) }
    fun setCustomWallpaperFromUri(uri: Uri?) = viewModelScope.launch { prefsManager.setStringValue("custom_wallpaper_uri", uri?.toString().orEmpty()); playSound(BrowserSound.TAP) }
    fun clearCustomWallpaper() = viewModelScope.launch { prefsManager.setStringValue("custom_wallpaper_uri", "") }
    fun setCustomFontFromUri(uri: Uri?) = viewModelScope.launch { prefsManager.setStringValue("custom_font_path", uri?.toString().orEmpty()); playSound(BrowserSound.TAP) }
    fun clearCustomFont() = viewModelScope.launch { prefsManager.setStringValue("custom_font_path", "") }
    fun setWallpaperBlur(blur: Float) = viewModelScope.launch { prefsManager.setFloatValue("wallpaper_blur", blur.coerceIn(0f, 36f)) }
    fun setWallpaperDim(dim: Float) = viewModelScope.launch { prefsManager.setFloatValue("wallpaper_dim", dim.coerceIn(0f, 0.85f)) }
    fun selectFontWeightMode(mode: com.example.core.config.FontWeightMode) = viewModelScope.launch {
        prefsManager.setStringValue(PrefKeys.FONT_WEIGHT_MODE, mode.id)
        playSound(BrowserSound.TAP)
    }
    fun setLetterSpacingSp(offset: Float) = viewModelScope.launch {
        prefsManager.setFloatValue(PrefKeys.LETTER_SPACING_SP, offset.coerceIn(-0.4f, 1.2f))
    }
    fun selectButtonShapePreset(shape: com.example.core.config.ButtonShapePreset) = viewModelScope.launch {
        prefsManager.setStringValue(PrefKeys.BUTTON_SHAPE_PRESET, shape.id)
        playSound(BrowserSound.TAP)
    }
    fun selectButtonStylePreset(style: com.example.core.config.ButtonStylePreset) = viewModelScope.launch {
        prefsManager.setStringValue(PrefKeys.BUTTON_STYLE_PRESET, style.id)
        playSound(BrowserSound.TAP)
    }
    fun setButtonHeightDp(heightDp: Int) = viewModelScope.launch {
        prefsManager.setIntValue(PrefKeys.BUTTON_HEIGHT_DP, heightDp.coerceIn(48, 60))
    }
    fun setThumbZoneAnchor(enabled: Boolean) = viewModelScope.launch {
        prefsManager.setBooleanFlag(PrefKeys.THUMB_ZONE_ANCHOR, enabled)
        playSound(if (enabled) BrowserSound.TOGGLE_ON else BrowserSound.TOGGLE_OFF)
    }
    fun setLiquidGlassTopBar(enabled: Boolean) = viewModelScope.launch {
        prefsManager.setBooleanFlag(PrefKeys.LIQUID_GLASS_TOP_BAR, enabled)
        playSound(if (enabled) BrowserSound.TOGGLE_ON else BrowserSound.TOGGLE_OFF)
    }
    fun setFloatingMediaPill(enabled: Boolean) = viewModelScope.launch {
        prefsManager.setBooleanFlag(PrefKeys.FLOATING_MEDIA_PILL, enabled)
        playSound(if (enabled) BrowserSound.TOGGLE_ON else BrowserSound.TOGGLE_OFF)
    }
    fun setAiAccentLining(enabled: Boolean) = viewModelScope.launch {
        prefsManager.setBooleanFlag(PrefKeys.AI_ACCENT_LINING, enabled)
        playSound(if (enabled) BrowserSound.TOGGLE_ON else BrowserSound.TOGGLE_OFF)
    }
    fun setRestrictedBlurOnly(enabled: Boolean) = viewModelScope.launch {
        prefsManager.setBooleanFlag(PrefKeys.RESTRICTED_BLUR_ONLY, enabled)
        playSound(if (enabled) BrowserSound.TOGGLE_ON else BrowserSound.TOGGLE_OFF)
    }
    fun exportThemeConfigJson(): String = ThemeConfigJson.fromPreferences(latestPrefs).encode()
    fun importThemeConfigJson(json: String): Boolean {
        var success = false
        val decoded = ThemeConfigJson.decode(json)
        if (decoded.isSuccess) {
            val config = decoded.getOrNull()
            if (config != null) {
                success = true
                viewModelScope.launch {
                    prefsManager.setThemePreset(ThemePreset.fromId(config.themePresetId))
                    prefsManager.setStringValue(PrefKeys.DESIGN_STYLE_PRESET, config.designStyleId)
                    prefsManager.setStringValue(PrefKeys.FONT_PRESET, config.fontPresetId)
                    prefsManager.setStringValue(PrefKeys.FONT_WEIGHT_MODE, config.fontWeightModeId)
                    prefsManager.setFloatValue(PrefKeys.LETTER_SPACING_SP, config.letterSpacingSp)
                    prefsManager.setFloatValue("corner_radius_dp", config.cornerRadiusDp)
                    prefsManager.setFloatValue("glass_opacity", config.glassOpacity)
                    prefsManager.setFloatValue("blur_intensity", config.blurIntensity)
                    prefsManager.setStringValue(PrefKeys.BUTTON_SHAPE_PRESET, config.buttonShapePresetId)
                    prefsManager.setStringValue(PrefKeys.BUTTON_STYLE_PRESET, config.buttonStylePresetId)
                    prefsManager.setIntValue(PrefKeys.BUTTON_HEIGHT_DP, config.buttonHeightDp)
                    prefsManager.setBooleanFlag(PrefKeys.THUMB_ZONE_ANCHOR, config.thumbZoneAnchor)
                    prefsManager.setBooleanFlag(PrefKeys.LIQUID_GLASS_TOP_BAR, config.liquidGlassTopBar)
                    prefsManager.setBooleanFlag(PrefKeys.FLOATING_MEDIA_PILL, config.floatingMediaPill)
                    prefsManager.setBooleanFlag(PrefKeys.AI_ACCENT_LINING, config.aiAccentLining)
                    prefsManager.setBooleanFlag(PrefKeys.RESTRICTED_BLUR_ONLY, config.restrictedBlurOnly)
                    toast("Theme configuration applied successfully")
                }
            }
        } else {
            toast("Invalid theme JSON config")
        }
        return success
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _localState.update { state ->
            state.copy(tabs = state.tabs.map { if (it.id == tabId) transform(it) else it })
        }
    }

    private fun toast(message: String) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runCatching { Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show() }
        } else {
            mainHandler.post {
                runCatching { Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show() }
            }
        }
    }

    // ---- Runtime Anti-Tamper Integrity, Harmful Site Shield & GitHub OTA Auto-Updater ----
    fun verifyAppIntegrity() {
        val result = RuntimeIntegrityGuard.verifyAppIntegrity(getApplication())
        _localState.update { it.copy(integrityStatus = result) }
    }

    private fun startAutoUpdateMonitor() {
        if (android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
        otaMonitorJob?.cancel()
        otaMonitorJob = viewModelScope.launch(Dispatchers.IO) {
            delay(1_800L)
            while (true) {
                checkForUpdates(manual = false)
                delay(6L * 60L * 60L * 1000L)
            }
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (_localState.value.otaCheckInProgress) return
        viewModelScope.launch {
            _localState.update { it.copy(otaCheckInProgress = true, otaError = null) }
            val result = GitHubOtaUpdater.checkForLatestRelease(
                client = ServiceLocator.okHttpClient,
                currentVersionName = com.example.BuildConfig.VERSION_NAME
            )
            when (result) {
                is OtaCheckResult.UpdateAvailable -> {
                    _localState.update {
                        it.copy(
                            otaCheckInProgress = false,
                            otaCandidate = result.candidate,
                            isOtaDialogVisible = true,
                            otaDownloadProgress = null,
                            otaError = null,
                            otaNeedsInstallPermission = false,
                            otaStatusNote = "Update available: ${result.candidate.tagName}"
                        )
                    }
                }
                is OtaCheckResult.UpToDate -> {
                    val note = "Up to date (v${result.currentVersion})"
                    _localState.update {
                        it.copy(
                            otaCheckInProgress = false,
                            isOtaDialogVisible = false,
                            otaStatusNote = note
                        )
                    }
                    if (manual) toast(note)
                }
                is OtaCheckResult.Error -> {
                    _localState.update {
                        it.copy(
                            otaCheckInProgress = false,
                            otaError = if (manual) result.message else null,
                            otaStatusNote = if (manual) result.message else it.otaStatusNote
                        )
                    }
                    if (manual) toast(result.message)
                }
            }
        }
    }

    fun dismissOtaDialog() {
        if (_localState.value.otaDownloadProgress != null) return
        _localState.update {
            it.copy(
                isOtaDialogVisible = false,
                otaError = null,
                otaNeedsInstallPermission = false
            )
        }
    }

    fun startOtaUpdateNow() {
        val candidate = _localState.value.otaCandidate ?: return
        if (_localState.value.otaDownloadProgress != null) return
        viewModelScope.launch {
            _localState.update {
                it.copy(
                    otaDownloadProgress = OtaDownloadProgress(0L, candidate.apkSizeBytes, "Connecting to GitHub Releases…"),
                    otaError = null,
                    otaNeedsInstallPermission = false
                )
            }
            val result = GitHubOtaUpdater.downloadAndVerifyApk(
                context = getApplication(),
                client = ServiceLocator.okHttpClient,
                candidate = candidate
            ) { progress ->
                _localState.update { it.copy(otaDownloadProgress = progress) }
            }
            result.onSuccess { apkFile ->
                pendingOtaApkFile = apkFile
                _localState.update { it.copy(otaDownloadProgress = null) }
                launchPendingOtaInstall()
            }.onFailure { err ->
                _localState.update {
                    it.copy(
                        otaDownloadProgress = null,
                        otaError = err.message ?: "Update download failed"
                    )
                }
            }
        }
    }

    fun launchPendingOtaInstall(): android.content.Intent? {
        val apkFile = pendingOtaApkFile ?: return null
        val launchRes = GitHubOtaUpdater.launchApkInstaller(getApplication(), apkFile)
        return when (launchRes) {
            OtaInstallLaunchResult.InstallerOpened -> {
                _localState.update { it.copy(isOtaDialogVisible = false, otaNeedsInstallPermission = false) }
                null
            }
            is OtaInstallLaunchResult.NeedsInstallPermission -> {
                _localState.update {
                    it.copy(
                        otaNeedsInstallPermission = true,
                        otaError = "Please allow Ayush Khoj to install app updates in Android Settings, then tap again."
                    )
                }
                launchRes.settingsIntent
            }
            is OtaInstallLaunchResult.Error -> {
                _localState.update { it.copy(otaError = launchRes.message) }
                null
            }
        }
    }

    fun closeHarmfulSite() {
        val prompt = _localState.value.pendingHarmfulSitePrompt
        _localState.update { it.copy(pendingHarmfulSitePrompt = null) }
        if (prompt != null) {
            engines[prompt.tabId]?.stopLoading()
            updateTab(prompt.tabId) { it.copy(isLoading = false) }
        }
        if (!goBack()) {
            goHome()
        }
    }

    fun proceedHarmfulSiteAnyway() {
        val prompt = _localState.value.pendingHarmfulSitePrompt ?: return
        ThreatShieldEngine.allowTemporarily(prompt.url, prompt.domain)
        ThreatShieldEngine.allowOnce(prompt.url, prompt.domain)
        _localState.update { it.copy(pendingHarmfulSitePrompt = null) }
        val isDownload = prompt.isDangerousDownload ||
            ThreatShieldEngine.isLikelyDownloadUrl(prompt.url, prompt.mimeType)
        if (isDownload) {
            val resolvedMime = ThreatShieldEngine.inferMimeTypeForUrl(prompt.url, prompt.mimeType)
            downloadEngine.enqueueAndStart(
                url = prompt.url,
                mimeType = resolvedMime,
                sourcePageUrl = _localState.value.activeTab?.url.orEmpty()
            )
            toast("Starting download from ${prompt.domain.ifBlank { "source" }}…")
        } else {
            if (prompt.tabId == _localState.value.activeTabId) {
                navigateToUrl(prompt.url)
            } else {
                engines[prompt.tabId]?.loadUrl(prompt.url)
            }
        }
    }

    override fun onCleared() {
        otaMonitorJob?.cancel()
        metricsFlushJob?.cancel()
        val ads = pendingAds.getAndSet(0L)
        val trackers = pendingTrackers.getAndSet(0L)
        val bytes = pendingBytes.getAndSet(0L)
        val ai = pendingAiBlocks.getAndSet(0L)
        val adult = pendingAdultBlocks.getAndSet(0L)
        if (ads > 0L || trackers > 0L || bytes > 0L || ai > 0L || adult > 0L) {
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    prefsManager.recordBlockedMetrics(
                        ads = ads,
                        trackers = trackers,
                        bytesSaved = bytes,
                        aiBlocks = ai,
                        adultBlocks = adult
                    )
                }
            }
        }
        hostContextRef.clear()
        performanceMonitor.stopFrameMonitoring()
        fullscreenController.exitFullscreen()
        voiceGuide.release()
        mcpServer.stop()
        engines.values.forEach { it.destroy() }
        engines.clear()
        websiteLockController.clearAll()
        super.onCleared()
    }

    private data class StealthRoutingSignature(
        val stealthEnabled: Boolean,
        val proxyType: String,
        val proxyHost: String,
        val proxyPort: Int
    )

    private data class EngineSettingsSignature(
        val keepUnifiedSessionsEnabled: Boolean,
        val gamingModeEnabled: Boolean,
        val httpsOnlyMode: Boolean,
        val networkProfileMode: NetworkProfileMode,
        val ultraDataSaverEnabled: Boolean,
        val forceHardwareLockdownEnabled: Boolean,
        val stealthOnionModeEnabled: Boolean,
        val webTextZoomPercent: Int,
        val userAgentPreset: UserAgentPreset,
        val customUserAgent: String,
        val performanceProfileMode: PerformanceProfileMode,
        val blockThirdPartyCookies: Boolean,
        val smartOAuthCookiesEnabled: Boolean,
        val forcedDarkModeGlobal: Boolean,
        val safeBrowsingCheckEnabled: Boolean
    ) {
        companion object {
            fun from(prefs: BrowserPreferences) = EngineSettingsSignature(
                keepUnifiedSessionsEnabled = prefs.keepUnifiedSessionsEnabled,
                gamingModeEnabled = prefs.gamingModeEnabled,
                httpsOnlyMode = prefs.httpsOnlyMode,
                networkProfileMode = prefs.networkProfileMode,
                ultraDataSaverEnabled = prefs.ultraDataSaverEnabled,
                forceHardwareLockdownEnabled = prefs.forceHardwareLockdownEnabled,
                stealthOnionModeEnabled = prefs.stealthOnionModeEnabled,
                webTextZoomPercent = prefs.webTextZoomPercent,
                userAgentPreset = prefs.userAgentPreset,
                customUserAgent = prefs.customUserAgent,
                performanceProfileMode = prefs.performanceProfileMode,
                blockThirdPartyCookies = prefs.blockThirdPartyCookies,
                smartOAuthCookiesEnabled = prefs.smartOAuthCookiesEnabled,
                forcedDarkModeGlobal = prefs.forcedDarkModeGlobal,
                safeBrowsingCheckEnabled = prefs.safeBrowsingCheckEnabled
            )
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
