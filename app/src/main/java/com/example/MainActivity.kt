package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.browser.BrowserMainShell
import com.example.ui.browser.BrowserOverlay
import com.example.ui.browser.BrowserViewModel
import com.example.ui.browser.TabSwitcherOverlay
import com.example.ui.games.OfflineGamesHub
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.panels.AdultPinVerifyDialog
import com.example.ui.panels.AdultProtectionDashboardScreen
import com.example.ui.panels.BookmarksPanel
import com.example.ui.panels.BrowserMenuSheet
import com.example.ui.panels.DevToolsPanel
import com.example.ui.panels.DownloadsPanel
import com.example.ui.panels.ExternalNavigationPromptDialog
import com.example.ui.panels.GitHubOtaUpdateDialog
import com.example.ui.panels.HarmfulSiteWarningDialog
import com.example.ui.panels.HistoryPanel
import com.example.ui.panels.InternalFileViewerDialog
import com.example.ui.panels.McpHubPanel
import com.example.ui.panels.MediaContextMenuSheet
import com.example.ui.panels.PasswordVaultPanel
import com.example.ui.panels.PerformanceCenterScreen
import com.example.ui.panels.PrivacyShieldSheet
import com.example.ui.panels.QrCodeDialog
import com.example.ui.panels.SearchEnginesManagerSheet
import com.example.ui.panels.SecurityTamperLockScreen
import com.example.ui.panels.SslCertificateDialog
import com.example.ui.panels.UserscriptsPanel
import com.example.ui.panels.VideoSpeedSheet
import com.example.ui.settings.AboutCreatorScreen
import com.example.ui.settings.BackupRestoreScreen
import com.example.ui.settings.CustomizationStudioScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.AyushKhojTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()

    private val voiceSearchLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotBlank()) {
                viewModel.submitOmnibox(spoken)
            }
        }
    }

    private val safExportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        viewModel.completeSafExport(destUri)
    }

    private val installPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.launchPendingOtaInstall()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.attachHostContext(this)
        handleIncomingIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val fullscreenSession by viewModel.fullscreenController.session.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                viewModel.prefetchDnsForPopularSites()
            }

            DisposableEffect(Unit) {
                viewModel.performanceMonitor.startFrameMonitoring()
                onDispose {
                    viewModel.performanceMonitor.stopFrameMonitoring()
                }
            }

            // Explicit SAF Export trigger only after user confirms export action
            LaunchedEffect(state.safExportCandidate) {
                val candidate = state.safExportCandidate
                if (candidate != null) {
                    runCatching { safExportLauncher.launch(candidate.fileName) }.onFailure {
                        viewModel.completeSafExport(null)
                        Toast.makeText(this@MainActivity, "Folder picker unavailable", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            // Toggle genuine edge-to-edge immersive system bars when entering/exiting fullscreen video or games
            LaunchedEffect(fullscreenSession.isActive) {
                viewModel.fullscreenController.applySystemBarsForFullscreen(
                    activity = this@MainActivity,
                    enter = fullscreenSession.isActive,
                    allowSensorLandscape = false
                )
            }

            // Screenshot blocking in Ghost Mode is opt-in so virtual displays / WebView compositors never black out
            LaunchedEffect(state.isGhostModeView, state.preferences.blockScreenshotsInGhost) {
                if (state.isGhostModeView && state.preferences.blockScreenshotsInGhost) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            AyushKhojTheme(preferences = state.preferences) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val integrity = state.integrityStatus
                    if (integrity != null && !integrity.isVerified) {
                        SecurityTamperLockScreen(result = integrity)
                    } else if (state.isBootReady && !state.preferences.hasCompletedOnboarding) {
                        OnboardingScreen(
                            searchEngines = state.searchEngines,
                            initialStyle = state.preferences.homeUiStyle,
                            initialTheme = state.preferences.themePreset,
                            initialSoundEnabled = state.preferences.soundEffectsEnabled,
                            initialTtsEnabled = state.preferences.ttsGuideEnabled,
                            initialProfile = state.preferences.userProfileMode,
                            voiceGuide = viewModel.voiceGuide,
                            onPreviewStyle = viewModel::selectHomeUiStyle,
                            onPreviewTheme = viewModel::selectTheme,
                            onPreviewProfile = { mode -> viewModel.selectUserProfileMode(mode, showToast = false) },
                            onComplete = { normalId, ghostId, uiStyle, themePreset, soundEnabled, ttsEnabled, profileMode ->
                                viewModel.completeOnboarding(
                                    normalEngineId = normalId,
                                    ghostEngineId = ghostId,
                                    homeUiStyle = uiStyle,
                                    themePreset = themePreset,
                                    soundEffectsEnabled = soundEnabled,
                                    ttsGuideEnabled = ttsEnabled,
                                    userProfileMode = profileMode
                                )
                            }
                        )
                    } else if (state.isBootReady) {
                        BrowserMainShell(
                            state = state,
                            viewModel = viewModel,
                            onVoiceSearch = ::launchVoiceSearch
                        )

                        when (state.activeOverlay) {
                            BrowserOverlay.TABS -> TabSwitcherOverlay(
                                state = state,
                                onSelectTab = viewModel::selectTab,
                                onCloseTab = viewModel::closeTab,
                                onNewTab = { viewModel.openNewTab() },
                                onTogglePin = viewModel::togglePinTab,
                                onToggleMute = viewModel::toggleMuteTab,
                                onDuplicate = viewModel::duplicateTab,
                                onToggleGhost = viewModel::toggleGhostModeView,
                                onSelectWorkspace = viewModel::selectWorkspace,
                                onUndoClose = viewModel::undoCloseTab,
                                onToggleSplit = viewModel::toggleSplitScreen,
                                onBurn = viewModel::burnSession,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.MENU -> BrowserMenuSheet(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.SEARCH_ENGINES -> SearchEnginesManagerSheet(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.SHIELD -> PrivacyShieldSheet(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.SSL_INFO -> SslCertificateDialog(
                                state = state,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.QR_CODE -> QrCodeDialog(
                                title = state.activeTab?.title.orEmpty(),
                                url = if (state.activeTab?.isHome == true) "" else state.activeTab?.url.orEmpty(),
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.MCP_HUB -> McpHubPanel(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.SETTINGS) }
                            )
                            BrowserOverlay.PASSWORD_VAULT -> PasswordVaultPanel(
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.SETTINGS) }
                            )
                            BrowserOverlay.BOOKMARKS -> BookmarksPanel(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.HISTORY -> HistoryPanel(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.DOWNLOADS -> DownloadsPanel(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.USERSCRIPTS -> UserscriptsPanel(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.DEVTOOLS -> DevToolsPanel(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.SETTINGS -> SettingsScreen(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.CUSTOMIZATION -> CustomizationStudioScreen(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.SETTINGS) }
                            )
                            BrowserOverlay.BACKUP -> BackupRestoreScreen(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.SETTINGS) }
                            )
                            BrowserOverlay.ABOUT_CREATOR -> AboutCreatorScreen(
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.SETTINGS) }
                            )
                            BrowserOverlay.VIDEO_SPEED -> VideoSpeedSheet(
                                currentSpeed = state.activeTab?.mediaSpeed ?: 1.0f,
                                onSpeedSelect = viewModel::setVideoSpeed,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.PERFORMANCE_CENTER -> PerformanceCenterScreen(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.ADULT_PROTECTION -> AdultProtectionDashboardScreen(
                                state = state,
                                viewModel = viewModel,
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            BrowserOverlay.ARCADE -> OfflineGamesHub(
                                isOffline = false,
                                failedUrl = "",
                                onRetryConnection = { viewModel.reloadOrStop() },
                                onDismiss = { viewModel.setOverlay(BrowserOverlay.NONE) }
                            )
                            else -> Unit
                        }

                        // Internal Media & Document Viewer
                        state.viewerDownloadTarget?.let { targetItem ->
                            InternalFileViewerDialog(
                                initialItem = targetItem,
                                allDownloads = state.downloads,
                                viewModel = viewModel,
                                onDismiss = viewModel::closeInternalViewer
                            )
                        }

                        // Universal Long-Press Media Context Menu Sheet
                        state.pendingMediaMenu?.let { mediaInfo ->
                            MediaContextMenuSheet(
                                info = mediaInfo,
                                prefs = state.preferences,
                                onDownload = { chosenUrl -> viewModel.downloadDetectedMedia(chosenUrl) },
                                onOpenInNewTab = { url -> viewModel.openNewTab(url, isGhost = state.isGhostModeView) },
                                onCopyUrl = viewModel::copyMediaUrl,
                                onShareUrl = viewModel::shareMediaUrl,
                                onDismiss = viewModel::dismissMediaContextMenu
                            )
                        }

                        // Website Lock & Popup/Redirect External Navigation Prompt Dialog
                        state.pendingExternalNavPrompt?.let { prompt ->
                            ExternalNavigationPromptDialog(
                                prompt = prompt,
                                onStay = viewModel::dismissExternalPrompt,
                                onAllowOnce = viewModel::allowExternalOnce,
                                onAllowForTab = viewModel::allowExternalForTab
                            )
                        }

                        // 18+ Guardian PIN Verification Dialog
                        if (state.showAdultPinPrompt) {
                            AdultPinVerifyDialog(
                                onVerify = { pin -> viewModel.toggleAdultProtection(enable = false, pinAttempt = pin) },
                                onDismiss = viewModel::dismissAdultPinPrompt
                            )
                        }

                        // Real-Time Malicious / Phishing / Dangerous Binary Pre-Load Warning Pop-Out
                        state.pendingHarmfulSitePrompt?.let { harmfulPrompt ->
                            HarmfulSiteWarningDialog(
                                prompt = harmfulPrompt,
                                onCloseSite = viewModel::closeHarmfulSite,
                                onProceedAnyway = viewModel::proceedHarmfulSiteAnyway
                            )
                        }

                        // GitHub Releases In-App OTA Auto-Update Modal
                        val otaCandidate = state.otaCandidate
                        if (state.isOtaDialogVisible && otaCandidate != null) {
                            GitHubOtaUpdateDialog(
                                candidate = otaCandidate,
                                downloadProgress = state.otaDownloadProgress,
                                errorMessage = state.otaError,
                                needsInstallPermission = state.otaNeedsInstallPermission,
                                onUpdateNow = viewModel::startOtaUpdateNow,
                                onOpenInstallPermission = {
                                    val intent = viewModel.launchPendingOtaInstall()
                                    if (intent != null) {
                                        runCatching { installPermissionLauncher.launch(intent) }.onFailure {
                                            Toast.makeText(this@MainActivity, "Open Settings -> Install unknown apps", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                onLater = viewModel::dismissOtaDialog
                            )
                        }
                    }

                    // Highest Z-order: True Immersive Fullscreen Video / Browser Game Host
                    val customView = fullscreenSession.customView
                    if (fullscreenSession.isActive && customView != null) {
                        BackHandler {
                            viewModel.exitFullscreen()
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black)
                                .zIndex(50f)
                        ) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    FrameLayout(ctx).apply {
                                        (customView.parent as? ViewGroup)?.removeView(customView)
                                        addView(
                                            customView,
                                            FrameLayout.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT
                                            )
                                        )
                                    }
                                },
                                update = { container ->
                                    if (customView.parent !== container) {
                                        container.removeAllViews()
                                        (customView.parent as? ViewGroup)?.removeView(customView)
                                        container.addView(
                                            customView,
                                            FrameLayout.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT
                                            )
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search with Ayush Khoj")
        }
        runCatching { voiceSearchLauncher.launch(intent) }.onFailure {
            Toast.makeText(this, "Voice search unavailable on this device", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_VIEW -> intent.dataString?.let { url ->
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    viewModel.navigateToUrl(url)
                }
            }
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)?.let { shared ->
                viewModel.submitOmnibox(shared)
            }
            Intent.ACTION_WEB_SEARCH -> intent.getStringExtra(android.app.SearchManager.QUERY)?.let { q ->
                viewModel.submitOmnibox(q)
            }
        }
    }
}
