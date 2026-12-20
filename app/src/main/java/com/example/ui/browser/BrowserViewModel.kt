package com.example.ui.browser

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.BrowserSound
import com.example.core.audio.BrowserSoundEngine
import com.example.core.audio.VoiceGuideManager
import com.example.core.backup.EncryptedBackupManager
import com.example.core.config.BrowserFontPreset
import com.example.core.config.DohProvider
import com.example.core.config.HomeUiStyle
import com.example.core.config.SoundPack
import com.example.core.config.TabSwitcherStyle
import com.example.core.config.ThemePreset
import com.example.core.config.ToolbarDensity
import com.example.core.config.ToolbarLayoutMode
import com.example.core.config.UserAgentPreset
import com.example.core.di.ServiceLocator
import com.example.core.preferences.BrowserPreferences
import com.example.core.utils.BookmarkHtmlCodec
import com.example.core.utils.PageActionHelper
import com.example.data.local.entity.AdFilterListEntity
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.DownloadEntity
import com.example.data.local.entity.HistoryEntity
import com.example.data.local.entity.SearchEngineEntity
import com.example.data.local.entity.UserscriptEntity
import com.example.data.local.entity.WorkspaceEntity
import com.example.engine.BrowserTab
import com.example.engine.ConsoleLogEntry
import com.example.engine.InstantAnswer
import com.example.engine.NetworkLogEntry
import com.example.engine.OmniboxIntelligence
import com.example.engine.PageSummarizer
import com.example.engine.ReaderArticle
import com.example.engine.ResolvedOmniboxInput
import com.example.engine.WebEngineCallbacks
import com.example.engine.WebViewEngine
import com.example.mcp.BrowserMcpServer
import com.example.mcp.McpBrowserBridge
import com.example.privacy.BurnVaultController
import com.example.privacy.PrivacyScripts
import com.example.privacy.StealthOnionController
import com.example.privacy.StealthRoutingStatus
import kotlinx.coroutines.Dispatchers
import org.json.JSONArray
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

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
    PASSWORD_VAULT
}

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
    val exportedBackupJson: String = ""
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
    val voiceGuide: VoiceGuideManager = VoiceGuideManager(application)

    val mcpServer: BrowserMcpServer = BrowserMcpServer(
        secureVault = ServiceLocator.secureVault,
        bridgeProvider = { createMcpBridge() }
    )

    private val engines = LinkedHashMap<String, WebViewEngine>()
    private val _localState = MutableStateFlow(BrowserUiState())
    private var latestPrefs = BrowserPreferences()
    private var latestUserscripts: List<UserscriptEntity> = emptyList()
    private var suggestionJob: Job? = null

    val uiState: StateFlow<BrowserUiState> = _localState.asStateFlow()

    val preferencesFlow: StateFlow<BrowserPreferences> = prefsManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BrowserPreferences())

    init {
        createInitialTab()
        observeDataSources()
    }

    private fun createInitialTab() {
        val tabId = UUID.randomUUID().toString()
        val homeTab = BrowserTab(id = tabId, workspaceId = 1L, title = "New Tab", isHome = true)
        _localState.update { it.copy(tabs = listOf(homeTab), activeTabId = tabId) }
    }

    private fun observeDataSources() {
        viewModelScope.launch {
            prefsManager.preferencesFlow.collect { prefs ->
                latestPrefs = prefs
                voiceGuide.setEnabled(prefs.ttsGuideEnabled)
                _localState.update { it.copy(preferences = prefs, isBootReady = true) }
                // Apply Stealth Onion proxy routing & refresh active WebView settings
                val routing = StealthOnionController.applyRouting(
                    stealthEnabled = prefs.stealthOnionModeEnabled,
                    proxyType = prefs.proxyType,
                    proxyHost = prefs.proxyHost,
                    proxyPort = prefs.proxyPort
                )
                _localState.update { it.copy(stealthStatus = routing) }
                engines.values.forEach { it.configureSettings(prefs) }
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
            }.collect { (workspaces, enginesList, bookmarks, speedDial) ->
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
            }.collect { (history, downloads, scripts, filters) ->
                _localState.update {
                    it.copy(
                        history = history,
                        downloads = downloads,
                        userscripts = scripts,
                        filterLists = filters
                    )
                }
            }
        }
    }

    // ---- Onboarding ----
    fun completeOnboarding(
        normalEngineId: Long,
        ghostEngineId: Long?,
        homeUiStyle: HomeUiStyle = latestPrefs.homeUiStyle,
        themePreset: ThemePreset = latestPrefs.themePreset,
        soundEffectsEnabled: Boolean = latestPrefs.soundEffectsEnabled,
        ttsGuideEnabled: Boolean = latestPrefs.ttsGuideEnabled
    ) {
        viewModelScope.launch {
            repos.searchEngines.setDefaultNormal(normalEngineId)
            if (ghostEngineId != null) {
                repos.searchEngines.setDefaultGhost(ghostEngineId)
            }
            prefsManager.setHomeUiStyle(homeUiStyle)
            prefsManager.setThemePreset(themePreset)
            prefsManager.setBooleanFlag("sound_effects_enabled", soundEffectsEnabled)
            prefsManager.setBooleanFlag("tts_guide_enabled", ttsGuideEnabled)
            prefsManager.setOnboardingCompleted(true)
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
        viewModelScope.launch { prefsManager.setBooleanFlag("tts_guide_enabled", enabled) }
        playSound(if (enabled) BrowserSound.TOGGLE_ON else BrowserSound.TOGGLE_OFF)
        if (enabled) {
            voiceGuide.speak("Voice guide turned on.")
        }
    }

    // ---- WebView Engine Lifecycle & Sleeping Tabs ----
    fun getOrCreateWebEngine(tabId: String): WebViewEngine? {
        val tab = _localState.value.tabs.firstOrNull { it.id == tabId } ?: return null
        engines[tabId]?.let { existing ->
            if (tab.isSleeping) {
                tab.savedState?.let { existing.restoreStateBundle(it) }
                updateTab(tabId) { it.copy(isSleeping = false, lastActiveAt = System.currentTimeMillis()) }
            }
            return existing
        }

        val engine = WebViewEngine(
            context = getApplication(),
            tabId = tabId,
            isGhost = tab.isGhost,
            adBlocker = adBlocker,
            preferencesProvider = { latestPrefs },
            enabledUserscriptsProvider = { latestUserscripts },
            zappedSelectorsProvider = { emptyList() },
            callbacks = createCallbacksForTab(tabId)
        )
        engines[tabId] = engine
        if (tab.savedState != null) {
            engine.restoreStateBundle(tab.savedState)
            updateTab(tabId) { it.copy(isSleeping = false, lastActiveAt = System.currentTimeMillis()) }
        } else if (tab.url.isNotBlank() && !tab.isHome) {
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

    private fun createCallbacksForTab(tabId: String): WebEngineCallbacks = WebEngineCallbacks(
        onPageStarted = { url ->
            updateTab(tabId) {
                it.copy(url = url, isHome = false, isLoading = true, progress = 10, isReaderMode = false)
            }
        },
        onPageFinished = { url, title ->
            updateTab(tabId) {
                it.copy(url = url, title = title.ifBlank { OmniboxIntelligence.extractHost(url) }, isLoading = false, progress = 100)
            }
            val tab = _localState.value.tabs.firstOrNull { it.id == tabId }
            if (tab != null && !tab.isGhost && url.startsWith("http")) {
                viewModelScope.launch {
                    repos.history.recordVisit(title, url, OmniboxIntelligence.extractHost(url))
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
        onBlockedRequest = { entry ->
            updateTab(tabId) { it.copy(blockedCount = it.blockedCount + 1) }
            _localState.update { state ->
                state.copy(networkLogs = (listOf(entry) + state.networkLogs).take(120))
            }
            viewModelScope.launch {
                val isTracker = entry.reason.contains("Tracker", true)
                prefsManager.recordBlockedMetrics(
                    ads = if (isTracker) 0L else 1L,
                    trackers = if (isTracker) 1L else 0L,
                    bytesSaved = 32_000L
                )
            }
        },
        onAiBlocksRemoved = { count ->
            if (count > 0) {
                viewModelScope.launch {
                    prefsManager.recordBlockedMetrics(aiBlocks = count.toLong())
                }
            }
        },
        onNetworkRequest = { entry ->
            _localState.update { state ->
                state.copy(networkLogs = (listOf(entry) + state.networkLogs).take(120))
            }
        },
        onConsoleMessage = { msg ->
            _localState.update { state ->
                state.copy(consoleLogs = (listOf(msg) + state.consoleLogs).take(120))
            }
        },
        onDownloadRequested = { url, mime, _, _ ->
            downloadEngine.enqueueAndStart(url = url, mimeType = mime.ifBlank { "application/octet-stream" })
            toast("Download started")
        },
        onFindResult = { active, total ->
            updateTab(tabId) { it.copy(findActiveMatch = active, findTotalMatches = total) }
        },
        onScrollDelta = { dy ->
            if (latestPrefs.autoHideToolbarsOnScroll) {
                if (dy > 24 && !_localState.value.isToolbarHidden) {
                    _localState.update { it.copy(isToolbarHidden = true) }
                } else if (dy < -18 && _localState.value.isToolbarHidden) {
                    _localState.update { it.copy(isToolbarHidden = false) }
                }
            }
        },
        onOpenNewTab = { url -> openNewTab(url = url, isGhost = _localState.value.isGhostModeView) },
        onEnterFullscreen = { _localState.update { it.copy(isFullscreenVideo = true) } },
        onExitFullscreen = { _localState.update { it.copy(isFullscreenVideo = false) } }
    )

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

    fun submitOmnibox(rawInput: String = _localState.value.omniboxQuery, overrideEngine: SearchEngineEntity? = null) {
        val input = rawInput.trim()
        if (input.isEmpty()) return
        val state = _localState.value
        val aiEngine = if (latestPrefs.aiSearchMode && overrideEngine == null && !OmniboxIntelligence.isLikelyUrl(input)) {
            state.searchEngines.firstOrNull {
                it.shortcutKeyword.equals("pp", true) || it.name.contains("Perplexity", true) || it.name.contains("You", true)
            }
        } else null
        val chosenOverride = overrideEngine ?: aiEngine
        val targetUrl = if (chosenOverride != null) {
            OmniboxIntelligence.buildSearchUrl(chosenOverride, input)
        } else {
            when (val resolved = OmniboxIntelligence.resolve(input, state.searchEngines, state.activeSearchEngine, latestPrefs.httpsOnlyMode)) {
                is ResolvedOmniboxInput.OpenUrl -> resolved.url
                is ResolvedOmniboxInput.Search -> resolved.resolvedUrl
            }
        }
        navigateToUrl(targetUrl)
    }

    fun toggleAiSearchMode() {
        val next = !latestPrefs.aiSearchMode
        viewModelScope.launch { prefsManager.setBooleanFlag("ai_search_mode", next) }
        toast(if (next) "AI Search mode ON" else "Standard Web Search ON")
    }

    fun toggleStealthOnionMode() {
        val next = !latestPrefs.stealthOnionModeEnabled
        playSound(if (next) BrowserSound.SHIELD_LOCK else BrowserSound.TOGGLE_OFF)
        viewModelScope.launch {
            prefsManager.setBooleanFlag("stealth_onion_mode", next)
            val status = StealthOnionController.applyRouting(
                stealthEnabled = next,
                proxyType = latestPrefs.proxyType,
                proxyHost = latestPrefs.proxyHost,
                proxyPort = latestPrefs.proxyPort
            )
            _localState.update { it.copy(stealthStatus = status) }
            val msg = if (next) status.summary else "Stealth Onion Mode OFF"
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
            prefsManager.setBooleanFlag("mcp_enabled", enabled)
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
        navigateToUrl(OmniboxIntelligence.buildSearchUrl(engine, q))
    }

    fun navigateToUrl(url: String) {
        val active = _localState.value.activeTab ?: return
        val safeUrl = url.trim()
        if (safeUrl.isEmpty()) return
        updateTab(active.id) {
            it.copy(url = safeUrl, isHome = false, isLoading = true, progress = 5, isReaderMode = false, blockedCount = 0)
        }
        playSound(BrowserSound.SEARCH_LAUNCH)
        _localState.update {
            it.copy(activeOverlay = BrowserOverlay.NONE, isToolbarHidden = false, omniboxSuggestions = emptyList(), instantAnswer = null)
        }
        getOrCreateWebEngine(active.id)?.loadUrl(safeUrl)
    }

    fun goHome() {
        val active = _localState.value.activeTab ?: return
        updateTab(active.id) {
            it.copy(isHome = true, url = "", title = "New Tab", isLoading = false, progress = 0, isReaderMode = false)
        }
        _localState.update { it.copy(activeOverlay = BrowserOverlay.NONE, isToolbarHidden = false) }
    }

    fun goBack(): Boolean {
        val state = _localState.value
        if (state.activeOverlay != BrowserOverlay.NONE) {
            _localState.update { it.copy(activeOverlay = BrowserOverlay.NONE) }
            return true
        }
        val active = state.activeTab ?: return false
        if (active.isReaderMode) {
            updateTab(active.id) { it.copy(isReaderMode = false) }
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
        val engine = engines[active.id] ?: return
        if (active.isLoading) engine.stopLoading() else engine.reload()
    }

    fun pasteAndGo() {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = cm?.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
        if (clip.isNotBlank()) submitOmnibox(clip) else toast("Clipboard is empty")
    }

    // ---- Tab Management & Workspaces ----
    fun openNewTab(url: String? = null, isGhost: Boolean = _localState.value.isGhostModeView) {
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
                isToolbarHidden = false
            )
        }
        playSound(BrowserSound.TAB_OPEN)
        if (!url.isNullOrBlank()) getOrCreateWebEngine(tabId)?.loadUrl(url)
    }

    fun selectTab(tabId: String) {
        val target = _localState.value.tabs.firstOrNull { it.id == tabId } ?: return
        _localState.update {
            it.copy(
                activeTabId = tabId,
                isGhostModeView = target.isGhost,
                activeOverlay = BrowserOverlay.NONE,
                isToolbarHidden = false
            )
        }
        if (!target.isHome) getOrCreateWebEngine(tabId)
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
        engines.remove(tabId)?.destroy()
        if (!target.isGhost && !target.isHome && target.url.isNotBlank()) {
            viewModelScope.launch {
                repos.closedTabs.push(target.title, target.url, target.workspaceId, false)
            }
        }
        val remaining = state.tabs.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab(id = UUID.randomUUID().toString(), workspaceId = latestPrefs.activeWorkspaceId, isGhost = state.isGhostModeView)
            _localState.update { it.copy(tabs = listOf(fresh), activeTabId = fresh.id, lastClosedTab = target, secondaryTabId = null, isSplitScreen = false) }
            return
        }
        val newActive = if (state.activeTabId == tabId) {
            remaining.lastOrNull { it.isGhost == state.isGhostModeView }?.id ?: remaining.last().id
        } else {
            state.activeTabId
        }
        _localState.update {
            it.copy(
                tabs = remaining,
                activeTabId = newActive,
                lastClosedTab = target,
                secondaryTabId = if (it.secondaryTabId == tabId) null else it.secondaryTabId,
                isSplitScreen = if (it.secondaryTabId == tabId) false else it.isSplitScreen
            )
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
        if (_localState.value.isGhostModeView == ghost) {
            playSound(BrowserSound.TAP)
            return
        }
        playSound(if (ghost) BrowserSound.MODE_GHOST else BrowserSound.MODE_NORMAL)
        speakIfEnabled(if (ghost) "Zero-Trace Ghost Mode active. Sites get blocked from cookies, storage, and tracking APIs." else "Normal Mode active. Your logins stay synced across search engines.")
        val existing = _localState.value.tabs.firstOrNull { it.isGhost == ghost }
        if (existing != null) {
            _localState.update { it.copy(isGhostModeView = ghost, activeTabId = existing.id) }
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
        viewModelScope.launch { prefsManager.setActiveWorkspace(workspaceId) }
        val wsTab = _localState.value.tabs.firstOrNull { !it.isGhost && it.workspaceId == workspaceId }
        if (wsTab != null) {
            _localState.update { it.copy(activeTabId = wsTab.id, isGhostModeView = false) }
        } else {
            val newTab = BrowserTab(id = UUID.randomUUID().toString(), workspaceId = workspaceId, isGhost = false)
            _localState.update { it.copy(tabs = it.tabs + newTab, activeTabId = newTab.id, isGhostModeView = false) }
        }
    }

    fun createWorkspace(name: String, iconName: String = "compass", accentHex: String = "#F4F6F9") {
        viewModelScope.launch {
            repos.workspaces.save(WorkspaceEntity(name = name.trim(), iconName = iconName, accentHex = accentHex))
        }
    }

    // ---- Power Tools (Reader, Dark Mode, Desktop, Find, Zapper, Video Speed, Page Actions) ----
    fun toggleDesktopMode() {
        val active = _localState.value.activeTab ?: return
        val next = !active.isDesktopMode
        updateTab(active.id) { it.copy(isDesktopMode = next) }
        engines[active.id]?.setDesktopMode(next, null)
        toast(if (next) "Desktop site enabled" else "Mobile site enabled")
    }

    fun toggleForcedDarkModeGlobal() {
        val next = !latestPrefs.forcedDarkModeGlobal
        viewModelScope.launch { prefsManager.setBooleanFlag("forced_dark_global", next) }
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
            val activeViews = engines.values.map { it.webView }
            BurnVaultController.burnSession(getApplication(), latestPrefs, repos, activeViews)
            delay(550L)
            if (latestPrefs.burnTabs) {
                engines.values.forEach { it.destroy() }
                engines.clear()
                val fresh = BrowserTab(id = UUID.randomUUID().toString(), workspaceId = latestPrefs.activeWorkspaceId)
                _localState.update { it.copy(tabs = listOf(fresh), activeTabId = fresh.id, secondaryTabId = null, isSplitScreen = false) }
            }
            _localState.update { it.copy(isBurning = false, consoleLogs = emptyList(), networkLogs = emptyList()) }
            toast("Session burned cleanly")
        }
    }

    // ---- Privacy & Search Engine Controls ----
    fun toggleWhitelistForCurrentSite() {
        val host = OmniboxIntelligence.extractHost(_localState.value.activeTab?.url.orEmpty())
        if (host.isBlank()) return
        val next = !adBlocker.isWhitelisted(host)
        adBlocker.setWhitelisted(host, next)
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
        toast("Queued download")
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
            _localState.update { it.copy(consoleLogs = (listOf(entry) + it.consoleLogs).take(120)) }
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
    }

    fun selectTheme(preset: ThemePreset) = viewModelScope.launch {
        prefsManager.setThemePreset(preset)
        playSound(BrowserSound.TAP)
    }
    fun selectHomeUiStyle(style: HomeUiStyle) = viewModelScope.launch {
        prefsManager.setHomeUiStyle(style)
        playSound(BrowserSound.TOGGLE_ON)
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
    fun selectTabSwitcherStyle(style: TabSwitcherStyle) = viewModelScope.launch { prefsManager.setStringValue("tab_switcher_style", style.id) }
    fun setDohProvider(provider: DohProvider) = viewModelScope.launch { prefsManager.setStringValue("doh_provider", provider.id) }
    fun setUserAgentPreset(preset: UserAgentPreset) = viewModelScope.launch { prefsManager.setStringValue("ua_preset", preset.id) }
    fun togglePref(key: String, value: Boolean) = viewModelScope.launch {
        prefsManager.setBooleanFlag(key, value)
        playSound(if (value) BrowserSound.TOGGLE_ON else BrowserSound.TOGGLE_OFF)
    }
    fun setSpeedDialColumns(cols: Int) = viewModelScope.launch { prefsManager.setIntValue("speed_dial_columns", cols.coerceIn(3, 5)) }

    fun prefetchDnsForPopularSites() {
        if (!latestPrefs.fastDnsPrefetchEnabled) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            listOf("www.google.com", "duckduckgo.com", "www.startpage.com", "en.wikipedia.org", "github.com").forEach { host ->
                runCatching { java.net.InetAddress.getByName(host) }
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

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _localState.update { state ->
            state.copy(tabs = state.tabs.map { if (it.id == tabId) transform(it) else it })
        }
    }

    private fun toast(message: String) {
        Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onCleared() {
        voiceGuide.release()
        mcpServer.stop()
        engines.values.forEach { it.destroy() }
        engines.clear()
        super.onCleared()
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
