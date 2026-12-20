package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.browser.BrowserMainShell
import com.example.ui.browser.BrowserOverlay
import com.example.ui.browser.BrowserViewModel
import com.example.ui.browser.TabSwitcherOverlay
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.panels.BookmarksPanel
import com.example.ui.panels.BrowserMenuSheet
import com.example.ui.panels.DevToolsPanel
import com.example.ui.panels.DownloadsPanel
import com.example.ui.panels.HistoryPanel
import com.example.ui.panels.McpHubPanel
import com.example.ui.panels.PasswordVaultPanel
import com.example.ui.panels.PrivacyShieldSheet
import com.example.ui.panels.QrCodeDialog
import com.example.ui.panels.SearchEnginesManagerSheet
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                viewModel.prefetchDnsForPopularSites()
            }

            // Block screenshots automatically in Ghost Mode for maximum privacy
            LaunchedEffect(state.isGhostModeView) {
                if (state.isGhostModeView) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            AyushKhojTheme(preferences = state.preferences) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (state.isBootReady && !state.preferences.hasCompletedOnboarding) {
                        OnboardingScreen(
                            searchEngines = state.searchEngines,
                            initialStyle = state.preferences.homeUiStyle,
                            initialTheme = state.preferences.themePreset,
                            initialSoundEnabled = state.preferences.soundEffectsEnabled,
                            initialTtsEnabled = state.preferences.ttsGuideEnabled,
                            voiceGuide = viewModel.voiceGuide,
                            onPreviewStyle = viewModel::selectHomeUiStyle,
                            onPreviewTheme = viewModel::selectTheme,
                            onComplete = { normalId, ghostId, uiStyle, themePreset, soundEnabled, ttsEnabled ->
                                viewModel.completeOnboarding(
                                    normalEngineId = normalId,
                                    ghostEngineId = ghostId,
                                    homeUiStyle = uiStyle,
                                    themePreset = themePreset,
                                    soundEffectsEnabled = soundEnabled,
                                    ttsGuideEnabled = ttsEnabled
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
                            else -> Unit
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
