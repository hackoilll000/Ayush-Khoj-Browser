package com.example.ui.browser

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPasteGo
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.core.config.WebsiteLockVisualState
import com.example.engine.OmniboxIntelligence
import com.example.ui.panels.AdultBlockedOverlay
import com.example.ui.panels.RendererCrashOverlay
import com.example.ui.panels.SslWarningOverlay
import com.example.ui.panels.WebsiteLockBanner
import com.example.ui.theme.LocalAetherTokens
import com.example.ui.theme.LuxuryPalettes
import kotlinx.coroutines.launch

@Composable
fun BrowserMainShell(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onVoiceSearch: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val haptics = LocalHapticFeedback.current
    val activeTab = state.activeTab
    val toolbarAtTop = state.preferences.toolbarAtTop
    val isHome = activeTab?.isHome != false
    val useVerticalDrawer = state.preferences.verticalTabDrawerEnabled
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    var isDockExpandedInWeb by remember { mutableStateOf(false) }

    // Automatically collapse the bottom dock into a corner floating circle whenever browsing a site/search
    LaunchedEffect(activeTab?.id, activeTab?.url, isHome) {
        isDockExpandedInWeb = false
    }
    LaunchedEffect(state.isToolbarHidden, isHome) {
        if (!isHome && state.isToolbarHidden) {
            isDockExpandedInWeb = false
        }
    }

    val onTabsAction: () -> Unit = {
        isDockExpandedInWeb = false
        if (useVerticalDrawer) {
            coroutineScope.launch { drawerState.open() }
        } else {
            viewModel.setOverlay(BrowserOverlay.TABS)
        }
    }

    BackHandler(enabled = state.activeOverlay != BrowserOverlay.NONE || !isHome || activeTab?.canGoBack == true) {
        viewModel.goBack()
    }

    BackHandler(enabled = !toolbarAtTop && !isHome && isDockExpandedInWeb && state.activeOverlay == BrowserOverlay.NONE && !state.isFullscreenVideo) {
        isDockExpandedInWeb = false
    }

    if (useVerticalDrawer) {
        BackHandler(enabled = drawerState.isOpen && state.activeOverlay == BrowserOverlay.NONE) {
            coroutineScope.launch { drawerState.close() }
        }
    }

    val renderTopDock: @Composable (Boolean) -> Unit = { visible ->
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically { -it },
            exit = slideOutVertically { -it }
        ) {
            FloatingGlassDock(
                canGoBack = activeTab?.canGoBack == true || !isHome,
                canGoForward = activeTab?.canGoForward == true,
                isHome = isHome,
                tabCount = state.visibleTabs.size,
                isGhost = state.isGhostModeView,
                shieldEnabled = state.preferences.adBlockerEnabled && !viewModel.isCurrentSiteWhitelisted(),
                floatingDock = state.preferences.floatingBottomDock,
                onBack = { viewModel.goBack() },
                onForward = { viewModel.goForward() },
                onHomeOrSearch = {
                    if (isHome) viewModel.openOmnibox() else viewModel.goHome()
                },
                onTabs = onTabsAction,
                onToggleShield = { viewModel.setOverlay(BrowserOverlay.SHIELD) },
                onBurn = { viewModel.burnSession() },
                onMenu = { viewModel.setOverlay(BrowserOverlay.MENU) }
            )
        }
    }

    val shellContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.background)
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            if (toolbarAtTop) {
                // Keep top dock steady when browsing so the WebView height never resizes on scroll
                renderTopDock(!state.isFullscreenVideo)
            }

            // Top address bar shown when browsing a web page (constant height avoids WebView layout jitter)
            if (activeTab != null && !activeTab.isHome && !state.isFullscreenVideo) {
                TopAddressBar(
                    tabUrl = activeTab.url,
                    isSecure = activeTab.url.startsWith("https://"),
                    isLoading = activeTab.isLoading,
                    progress = activeTab.progress,
                    blockedCount = activeTab.blockedCount,
                    websiteLockState = activeTab.websiteLockVisualState,
                    websiteLockBlockedCount = activeTab.websiteLockBlockedCount,
                    onToggleWebsiteLock = viewModel::toggleWebsiteLockOnActiveTab,
                    onOpenOmnibox = viewModel::openOmnibox,
                    onOpenSsl = { viewModel.setOverlay(BrowserOverlay.SSL_INFO) },
                    onOpenShield = { viewModel.setOverlay(BrowserOverlay.SHIELD) },
                    onReloadOrStop = viewModel::reloadOrStop,
                    onSwipeTab = { dir ->
                        if (state.preferences.addressBarSwipeTabs) {
                            if (state.preferences.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            viewModel.switchAdjacentTab(dir)
                        }
                    }
                )
            }

            // Non-intrusive Website Lock / Popup blocked banner
            val lockBanner = state.websiteLockBannerText
            if (!lockBanner.isNullOrBlank() && activeTab?.isHome == false && !state.isFullscreenVideo) {
                WebsiteLockBanner(
                    text = lockBanner,
                    onOpenDetails = { viewModel.setOverlay(BrowserOverlay.SHIELD) }
                )
            }

            // Find in page bar
            AnimatedVisibility(visible = state.activeOverlay == BrowserOverlay.FIND_IN_PAGE && activeTab != null) {
                activeTab?.let { tab ->
                    FindInPageBar(
                        query = tab.findInPageQuery,
                        activeMatch = tab.findActiveMatch,
                        totalMatches = tab.findTotalMatches,
                        onQueryChange = viewModel::updateFindInPage,
                        onPrev = { viewModel.findNext(false) },
                        onNext = { viewModel.findNext(true) },
                        onClose = {
                            viewModel.updateFindInPage("")
                            viewModel.setOverlay(BrowserOverlay.NONE)
                        }
                    )
                }
            }

            // Main Viewport: Home Search Screen OR Hardware-Accelerated WebView (with Split Screen!)
            // Overlaying the bottom dock inside this Box prevents WebView resize jitter & scroll flicker!
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
            ) {
                val secondaryTab = state.secondaryTab
                if (state.isSplitScreen && secondaryTab != null) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                            TabViewportContent(state, activeTab?.id.orEmpty(), viewModel, onVoiceSearch)
                        }
                        HorizontalDivider(thickness = 2.dp, color = tokens.hairlineBorder)
                        Box(modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                            TabViewportContent(state, secondaryTab.id, viewModel, onVoiceSearch)
                        }
                    }
                } else {
                    TabViewportContent(state, activeTab?.id.orEmpty(), viewModel, onVoiceSearch)
                }

                // Floating Liquid Glass Media Control Pill (anchored in lower thumb zone above dock)
                val showMediaPill = tokens.floatingMediaPill &&
                    activeTab != null &&
                    !activeTab.isHome &&
                    !state.isFullscreenVideo &&
                    (activeTab.isPlayingMedia || isLikelyMediaUrl(activeTab.url))
                androidx.compose.animation.AnimatedVisibility(
                    visible = showMediaPill,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(start = 14.dp, bottom = if (isDockExpandedInWeb) 92.dp else 18.dp, end = 82.dp)
                        .zIndex(2.1f),
                    enter = fadeIn(tween(tokens.animDurationMs(200))) + slideInVertically(tween(tokens.animDurationMs(220))) { it / 2 },
                    exit = fadeOut(tween(tokens.animDurationMs(160))) + slideOutVertically(tween(tokens.animDurationMs(180))) { it / 2 }
                ) {
                    if (activeTab != null) {
                        FloatingMediaControlPill(
                            isMuted = activeTab.isMuted,
                            onToggleMute = { viewModel.toggleMuteTab(activeTab.id) },
                            onSelectSpeed = { viewModel.setVideoSpeed(it) }
                        )
                    }
                }

                if (!toolbarAtTop && !state.isFullscreenVideo) {
                    if (!isHome && isDockExpandedInWeb) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(1.5f)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { isDockExpandedInWeb = false }
                        )
                    }

                    CollapsibleBottomDockHost(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .fillMaxWidth()
                            .zIndex(2f),
                        isHome = isHome,
                        isExpandedInWeb = isDockExpandedInWeb,
                        isToolbarHidden = state.isToolbarHidden,
                        canGoBack = activeTab?.canGoBack == true || !isHome,
                        canGoForward = activeTab?.canGoForward == true,
                        tabCount = state.visibleTabs.size,
                        isGhost = state.isGhostModeView,
                        shieldEnabled = state.preferences.adBlockerEnabled && !viewModel.isCurrentSiteWhitelisted(),
                        floatingDock = state.preferences.floatingBottomDock,
                        reducedMotion = tokens.reducedMotion,
                        onExpandOrb = {
                            if (state.preferences.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            isDockExpandedInWeb = true
                        },
                        onCollapseDock = { isDockExpandedInWeb = false },
                        onBack = { viewModel.goBack() },
                        onForward = { viewModel.goForward() },
                        onHomeOrSearch = {
                            isDockExpandedInWeb = false
                            if (isHome) viewModel.openOmnibox() else viewModel.goHome()
                        },
                        onQuickHome = {
                            if (state.preferences.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            viewModel.goHome()
                        },
                        onTabs = onTabsAction,
                        onToggleShield = {
                            isDockExpandedInWeb = false
                            viewModel.setOverlay(BrowserOverlay.SHIELD)
                        },
                        onBurn = {
                            isDockExpandedInWeb = false
                            viewModel.burnSession()
                        },
                        onMenu = {
                            isDockExpandedInWeb = false
                            viewModel.setOverlay(BrowserOverlay.MENU)
                        }
                    )
                }
            }

            if (toolbarAtTop) {
                Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
            }
        }

        // Burning Animation Overlay
        AnimatedVisibility(visible = state.isBurning) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.88f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = tokens.burnEmber,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Clearing session data…",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }

        // Smart Omnibox Full-Screen Overlay
        if (state.activeOverlay == BrowserOverlay.OMNIBOX) {
            OmniboxOverlay(
                state = state,
                onQueryChange = viewModel::onOmniboxQueryChange,
                onSubmit = { q, engine -> viewModel.submitOmnibox(q, engine) },
                onPasteGo = viewModel::pasteAndGo,
                onVoiceSearch = onVoiceSearch,
                onSelectEngine = { engine ->
                    if (state.omniboxQuery.isNotBlank()) {
                        viewModel.searchWithEngine(state.omniboxQuery, engine)
                    } else {
                        if (state.isGhostModeView) viewModel.setDefaultGhostEngine(engine.id)
                        else viewModel.setDefaultNormalEngine(engine.id)
                    }
                },
                onDeleteSuggestion = viewModel::deleteOmniboxSuggestion,
                onDeleteSearchQuery = viewModel::deleteSearchHistoryItem,
                onClearSearchHistory = viewModel::clearAllSearchHistory,
                onDeleteHistory = viewModel::deleteHistoryItem,
                onClose = { viewModel.setOverlay(BrowserOverlay.NONE) }
            )
        }

        // Reader Mode Overlay with on-device "Summarize Page" button!
        if (state.activeOverlay == BrowserOverlay.READER && state.readerArticle != null) {
            ReaderModeOverlay(
                article = state.readerArticle,
                summaryBullets = state.summaryBullets,
                onSummarize = viewModel::summarizeCurrentPage,
                onClose = { viewModel.setOverlay(BrowserOverlay.NONE) }
            )
        }
    }
    }

    if (useVerticalDrawer) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = state.activeOverlay == BrowserOverlay.NONE && !state.isFullscreenVideo && isHome,
            drawerContent = {
                VerticalTabDrawerContent(
                    state = state,
                    onSelectTab = viewModel::selectTab,
                    onCloseTab = viewModel::closeTab,
                    onNewTab = { ghost -> viewModel.openNewTab(isGhost = ghost) },
                    onOpenFullSwitcher = { viewModel.setOverlay(BrowserOverlay.TABS) },
                    onOpenArcade = { viewModel.setOverlay(BrowserOverlay.ARCADE) },
                    onDismiss = { coroutineScope.launch { drawerState.close() } }
                )
            }
        ) {
            shellContent()
        }
    } else {
        shellContent()
    }
}

@Composable
private fun TabViewportContent(
    state: BrowserUiState,
    tabId: String,
    viewModel: BrowserViewModel,
    onVoiceSearch: () -> Unit
) {
    val tab = state.tabs.firstOrNull { it.id == tabId } ?: return
    when {
        tab.isHome -> {
            HomeSearchScreen(
                state = state,
                onOpenOmnibox = viewModel::openOmnibox,
                onPasteAndGo = viewModel::pasteAndGo,
                onVoiceSearch = onVoiceSearch,
                onOpenQr = { viewModel.setOverlay(BrowserOverlay.QR_CODE) },
                onToggleAiSearch = viewModel::toggleAiSearchMode,
                onToggleStealth = viewModel::toggleStealthOnionMode,
                onSelectSearchEngine = { engine ->
                    if (state.isGhostModeView) viewModel.setDefaultGhostEngine(engine.id)
                    else viewModel.setDefaultNormalEngine(engine.id)
                },
                onOpenAllEngines = { viewModel.setOverlay(BrowserOverlay.SEARCH_ENGINES) },
                onOpenSpeedDial = { url -> viewModel.navigateToUrl(url) },
                onAddShortcut = { title, url -> viewModel.addBookmark(title, url, isSpeedDial = true) },
                onEditShortcut = { bm, title, url -> viewModel.editBookmark(bm, title, url) },
                onTogglePinShortcut = { bm -> viewModel.toggleBookmarkSpeedDial(bm) },
                onDeleteShortcuts = { ids -> ids.forEach { viewModel.deleteBookmark(it) } },
                onOpenShield = { viewModel.setOverlay(BrowserOverlay.SHIELD) },
                onSwitchMode = { ghost -> viewModel.toggleGhostModeView(ghost) },
                onOpenWorkspaces = { viewModel.setOverlay(BrowserOverlay.TABS) },
                onOpenAbout = { viewModel.setOverlay(BrowserOverlay.ABOUT_CREATOR) },
                onOpenDownloads = { viewModel.setOverlay(BrowserOverlay.DOWNLOADS) },
                onTapFeedback = { viewModel.playSound(com.example.core.audio.BrowserSound.TAP) }
            )
        }
        tab.adultBlockedDomain != null -> {
            AdultBlockedOverlay(
                domain = tab.adultBlockedDomain,
                category = tab.adultBlockedCategory ?: "Restricted 18+ Content",
                onGoHome = viewModel::dismissAdultBlockedAndGoHome
            )
        }
        tab.sslErrorHost != null -> {
            SslWarningOverlay(
                host = tab.sslErrorHost,
                message = tab.sslErrorMessage ?: "Untrusted TLS certificate",
                onGoBack = viewModel::dismissSslErrorAndGoBack
            )
        }
        tab.rendererCrashed -> {
            RendererCrashOverlay(
                onRecover = viewModel::recoverCrashedActiveTab,
                onGoHome = viewModel::goHome
            )
        }
        else -> {
            val hostContext = LocalContext.current
            val engine = remember(tab.id, tab.isSleeping, tab.rendererCrashed) {
                viewModel.getOrCreateWebEngine(tab.id)
            }
            if (engine != null && !engine.isEngineDestroyed()) {
                key(tab.id, engine) {
                    DisposableEffect(engine, hostContext) {
                        engine.attachActivityContext(hostContext)
                        if (!engine.isEngineDestroyed()) engine.onResume()
                        onDispose {
                            if (!engine.isEngineDestroyed()) engine.onPause()
                        }
                    }
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            engine.attachActivityContext(ctx)
                            runCatching {
                                (engine.webView.parent as? ViewGroup)?.removeView(engine.webView)
                                engine.webView.visibility = android.view.View.VISIBLE
                                engine.webView.requestLayout()
                            }
                            engine.webView
                        },
                        update = { wv ->
                            if (engine.isEngineDestroyed()) return@AndroidView
                            engine.attachActivityContext(hostContext)
                            runCatching {
                                val targetZoom = state.preferences.webTextZoomPercent.coerceIn(50, 200)
                                if (wv.settings.textZoom != targetZoom) {
                                    wv.settings.textZoom = targetZoom
                                }
                                if (wv.visibility != android.view.View.VISIBLE) {
                                    wv.visibility = android.view.View.VISIBLE
                                    wv.requestLayout()
                                    wv.invalidate()
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopAddressBar(
    tabUrl: String,
    isSecure: Boolean,
    isLoading: Boolean,
    progress: Int,
    blockedCount: Int,
    websiteLockState: WebsiteLockVisualState,
    websiteLockBlockedCount: Int,
    onToggleWebsiteLock: () -> Unit,
    onOpenOmnibox: () -> Unit,
    onOpenSsl: () -> Unit,
    onOpenShield: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSwipeTab: (Int) -> Unit
) {
    val tokens = LocalAetherTokens.current
    var dragAccum by remember { mutableFloatStateOf(0f) }
    val displayHost = remember(tabUrl) {
        OmniboxIntelligence.extractHost(tabUrl).ifBlank { tabUrl }
    }

    val lockColor = when (websiteLockState) {
        WebsiteLockVisualState.UNLOCKED -> tokens.textSecondary
        WebsiteLockVisualState.LOCKED -> tokens.primaryAccent
        WebsiteLockVisualState.LOCKED_BLOCKED_ATTEMPT -> tokens.burnEmber
    }

    val isLiquidBar = tokens.liquidGlassTopBar ||
        tokens.homeStyle == com.example.core.config.HomeUiStyle.LIQUID_GLASS ||
        tokens.designStyle == com.example.core.config.DesignStylePreset.LIQUID_GLASS
    val barBg = if (isLiquidBar) tokens.background.copy(alpha = 0.90f) else tokens.surface
    val pillBg = if (isLiquidBar) tokens.glassSurface.copy(alpha = maxOf(tokens.glassSurface.alpha, 0.90f)) else tokens.elevatedSurface
    val pillBorder = when {
        tokens.aiAccentLining && websiteLockState == WebsiteLockVisualState.LOCKED -> tokens.aiLiningColor.copy(alpha = 0.65f)
        isLiquidBar -> tokens.specularHighlight.copy(alpha = if (tokens.isLight) 0.85f else 0.28f)
        else -> tokens.hairlineBorder
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(barBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isLiquidBar) 12.dp else 10.dp, vertical = if (isLiquidBar) 8.dp else 8.dp)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { _, delta -> dragAccum += delta },
                        onDragEnd = {
                            if (dragAccum > 120f) onSwipeTab(-1)
                            else if (dragAccum < -120f) onSwipeTab(1)
                            dragAccum = 0f
                        }
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .then(
                        if (isLiquidBar) {
                            Modifier.shadow(
                                elevation = if (tokens.isLight) 6.dp else 10.dp,
                                shape = RoundedCornerShape(999.dp),
                                ambientColor = Color.Black.copy(alpha = if (tokens.isLight) 0.12f else 0.35f)
                            )
                        } else Modifier
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .drawWithContent {
                        drawContent()
                        if (isLiquidBar) {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        if (tokens.aiAccentLining) tokens.aiLiningColor.copy(alpha = 0.45f) else tokens.specularHighlight,
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(24f, 1.5f),
                                end = Offset(size.width - 24f, 1.5f),
                                strokeWidth = 1.6f
                            )
                        }
                    }
                    .clickable(onClick = onOpenOmnibox)
                    .testTag("top_address_pill"),
                shape = RoundedCornerShape(999.dp),
                color = pillBg,
                border = BorderStroke(if (isLiquidBar) 0.9.dp else 0.6.dp, pillBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = onOpenSsl, modifier = Modifier.testTag("ssl_padlock_button")) {
                        Icon(
                            imageVector = if (isSecure) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = "SSL Certificate",
                            tint = if (isSecure) tokens.statusSafe else tokens.statusBlocked,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = displayHost,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onReloadOrStop, modifier = Modifier.testTag("reload_stop_button")) {
                        Icon(
                            imageVector = if (isLoading) Icons.Outlined.Close else Icons.Outlined.Refresh,
                            contentDescription = if (isLoading) "Stop" else "Reload",
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 3-State Universal Website Lock Button (Unlocked / Locked / Locked + Blocked Attempt)
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onToggleWebsiteLock)
                    .testTag("website_lock_button"),
                shape = RoundedCornerShape(999.dp),
                color = if (websiteLockState == WebsiteLockVisualState.UNLOCKED) tokens.elevatedSurface else lockColor.copy(alpha = 0.16f),
                border = BorderStroke(
                    width = if (websiteLockState == WebsiteLockVisualState.UNLOCKED) 0.6.dp else 1.2.dp,
                    color = if (websiteLockState == WebsiteLockVisualState.UNLOCKED) tokens.hairlineBorder else lockColor
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (websiteLockState == WebsiteLockVisualState.UNLOCKED) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                        contentDescription = when (websiteLockState) {
                            WebsiteLockVisualState.UNLOCKED -> "Lock Website"
                            WebsiteLockVisualState.LOCKED -> "Website Locked"
                            WebsiteLockVisualState.LOCKED_BLOCKED_ATTEMPT -> "Website Locked — External navigation blocked"
                        },
                        tint = lockColor,
                        modifier = Modifier.size(17.dp)
                    )
                    if (websiteLockState == WebsiteLockVisualState.LOCKED_BLOCKED_ATTEMPT && websiteLockBlockedCount > 0) {
                        Text(
                            text = "$websiteLockBlockedCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = lockColor
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenShield)
                    .testTag("toolbar_shield_button"),
                shape = RoundedCornerShape(999.dp),
                color = tokens.elevatedSurface,
                border = BorderStroke(0.6.dp, tokens.hairlineBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = "Privacy Shield",
                        tint = tokens.statusSafe,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "$blockedCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textPrimary
                    )
                }
            }
        }
        if (isLoading) {
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                modifier = Modifier.fillMaxWidth().height(2.5.dp),
                color = tokens.primaryAccent,
                trackColor = Color.Transparent
            )
        } else {
            HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
        }
    }
}

/**
 * Coordinates the bottom navigation dock:
 * - On the Home screen (`isHome == true`), shows the full dock bar.
 * - Whenever a user visits any website or search page (`isHome == false`), automatically collapses into a
 *   sleek circular floating orb anchored at the bottom-right corner (`floating_dock_fab`).
 * - Tapping the orb expands the full dock back out; tapping Minimize, outside, or navigating collapses it again.
 */
@Composable
internal fun CollapsibleBottomDockHost(
    isHome: Boolean,
    isExpandedInWeb: Boolean,
    isToolbarHidden: Boolean,
    canGoBack: Boolean,
    canGoForward: Boolean,
    tabCount: Int,
    isGhost: Boolean,
    shieldEnabled: Boolean,
    floatingDock: Boolean,
    reducedMotion: Boolean,
    onExpandOrb: () -> Unit,
    onCollapseDock: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHomeOrSearch: () -> Unit,
    onQuickHome: () -> Unit,
    onTabs: () -> Unit,
    onToggleShield: () -> Unit,
    onBurn: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAetherTokens.current
    if (isHome) {
        AnimatedVisibility(
            modifier = modifier,
            visible = !isToolbarHidden,
            enter = slideInVertically(tween(tokens.animDurationMs(220))) { it },
            exit = slideOutVertically(tween(tokens.animDurationMs(180))) { it }
        ) {
            FloatingGlassDock(
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                isHome = true,
                tabCount = tabCount,
                isGhost = isGhost,
                shieldEnabled = shieldEnabled,
                floatingDock = floatingDock,
                onBack = onBack,
                onForward = onForward,
                onHomeOrSearch = onHomeOrSearch,
                onTabs = onTabs,
                onToggleShield = onToggleShield,
                onBurn = onBurn,
                onMenu = onMenu
            )
        }
    } else {
        AnimatedContent(
            modifier = modifier,
            targetState = isExpandedInWeb,
            transitionSpec = {
                val dur = if (reducedMotion) 0 else tokens.animDurationMs(220)
                (scaleIn(
                    initialScale = 0.78f,
                    transformOrigin = TransformOrigin(0.92f, 0.90f),
                    animationSpec = tween(dur)
                ) + fadeIn(animationSpec = tween(dur))) togetherWith
                    (scaleOut(
                        targetScale = 0.78f,
                        transformOrigin = TransformOrigin(0.92f, 0.90f),
                        animationSpec = tween(dur)
                    ) + fadeOut(animationSpec = tween(dur)))
            },
            label = "bottom_dock_collapse"
        ) { expanded ->
            if (expanded) {
                FloatingGlassDock(
                    canGoBack = canGoBack,
                    canGoForward = canGoForward,
                    isHome = false,
                    tabCount = tabCount,
                    isGhost = isGhost,
                    shieldEnabled = shieldEnabled,
                    floatingDock = floatingDock,
                    showCollapseButton = true,
                    onCollapse = onCollapseDock,
                    onBack = onBack,
                    onForward = onForward,
                    onHomeOrSearch = onHomeOrSearch,
                    onTabs = onTabs,
                    onToggleShield = onToggleShield,
                    onBurn = onBurn,
                    onMenu = onMenu
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(end = 16.dp, bottom = 16.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    FloatingCornerDockOrb(
                        tabCount = tabCount,
                        isGhost = isGhost,
                        shieldEnabled = shieldEnabled,
                        onExpand = onExpandOrb,
                        onQuickTabs = onTabs,
                        onQuickHome = onQuickHome
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FloatingCornerDockOrb(
    tabCount: Int,
    isGhost: Boolean,
    shieldEnabled: Boolean,
    onExpand: () -> Unit,
    onQuickTabs: () -> Unit,
    onQuickHome: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val accent = if (isGhost) tokens.burnEmber else tokens.primaryAccent
    val ringBrush = if (isGhost) {
        Brush.linearGradient(listOf(tokens.burnEmber, Color(0xFFF59E0B)))
    } else {
        Brush.linearGradient(listOf(tokens.primaryAccent, tokens.secondaryAccent))
    }

    Box(
        modifier = Modifier
            .size(58.dp)
            .pointerInput(Unit) {
                var dragY = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragY = 0f },
                    onVerticalDrag = { _, dy -> dragY += dy },
                    onDragEnd = {
                        if (dragY < -45f) onQuickTabs()
                        dragY = 0f
                    }
                )
            }
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .minimumInteractiveComponentSize()
                .size(54.dp)
                .shadow(
                    elevation = if (tokens.isLight) 10.dp else 14.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f)
                )
                .clip(CircleShape)
                .combinedClickable(
                    onClick = onExpand,
                    onLongClick = onQuickHome
                )
                .testTag("floating_dock_fab"),
            shape = CircleShape,
            color = tokens.glassSurface.copy(alpha = maxOf(tokens.glassSurface.alpha, 0.95f)),
            border = BorderStroke(1.3.dp, ringBrush)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Apps,
                    contentDescription = "Expand browser dock",
                    tint = accent,
                    modifier = Modifier.size(23.dp)
                )
                if (shieldEnabled) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 9.dp, bottom = 9.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(tokens.statusSafe)
                    )
                }
            }
        }

        // Compact tab-count pill badge anchored on top-right of the orb
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(20.dp),
            shape = CircleShape,
            color = accent,
            border = BorderStroke(1.2.dp, tokens.background)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = tabCount.coerceAtMost(99).toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isGhost) Color.White else tokens.onPrimaryAccent,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Sleek Floating Glassmorphic Navigation Dock with Back, Forward, Home/Search,
 * Tab Counter (with swipe-up gesture for tab grid!), Shields quick toggle, Burn Data, and Menu.
 */
@Composable
private fun FloatingGlassDock(
    canGoBack: Boolean,
    canGoForward: Boolean,
    isHome: Boolean,
    tabCount: Int,
    isGhost: Boolean,
    shieldEnabled: Boolean,
    floatingDock: Boolean,
    showCollapseButton: Boolean = false,
    onCollapse: () -> Unit = {},
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHomeOrSearch: () -> Unit,
    onTabs: () -> Unit,
    onToggleShield: () -> Unit,
    onBurn: () -> Unit,
    onMenu: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val dockHeight = when (tokens.homeStyle) {
        com.example.core.config.HomeUiStyle.MINIMAL_ZEN -> 52.dp
        com.example.core.config.HomeUiStyle.CLASSIC_COMPACT -> 56.dp
        else -> 60.dp
    }
    val dockShape = when (tokens.homeStyle) {
        com.example.core.config.HomeUiStyle.NEON_CYBER -> RoundedCornerShape(14.dp)
        else -> RoundedCornerShape(30.dp)
    }
    val dockBorder = when (tokens.homeStyle) {
        com.example.core.config.HomeUiStyle.NEON_CYBER -> BorderStroke(1.2.dp, tokens.primaryAccent.copy(alpha = 0.65f))
        com.example.core.config.HomeUiStyle.GLASS_LUXURY -> BorderStroke(
            1.dp,
            if (tokens.isLight) Color(0xFF0F172A).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.20f)
        )
        else -> BorderStroke(0.8.dp, if (tokens.isLight) tokens.hairlineBorder else Color.White.copy(alpha = 0.16f))
    }
    val dockContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dockHeight)
                .padding(horizontal = 4.dp)
                .pointerInput(showCollapseButton) {
                    var dragY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dragY = 0f },
                        onVerticalDrag = { _, dy -> dragY += dy },
                        onDragEnd = {
                            if (dragY < -55f) onTabs()
                            else if (showCollapseButton && dragY > 45f) onCollapse()
                            dragY = 0f
                        }
                    )
                },
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, enabled = canGoBack, modifier = Modifier.weight(1f).testTag("nav_back")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = if (canGoBack) tokens.textPrimary else tokens.textTertiary.copy(alpha = 0.5f),
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(onClick = onForward, enabled = canGoForward, modifier = Modifier.weight(1f).testTag("nav_forward")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Forward",
                    tint = if (canGoForward) tokens.textPrimary else tokens.textTertiary.copy(alpha = 0.5f),
                    modifier = Modifier.size(21.dp)
                )
            }
            // Center elevated Home / Search trigger pill
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(42.dp)
                        .clip(if (tokens.homeStyle == com.example.core.config.HomeUiStyle.NEON_CYBER) RoundedCornerShape(10.dp) else CircleShape)
                        .background(Brush.linearGradient(listOf(tokens.primaryAccent, tokens.secondaryAccent)))
                        .clickable(onClick = onHomeOrSearch)
                        .testTag("nav_home"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isHome) Icons.Outlined.Search else Icons.Outlined.Home,
                        contentDescription = if (isHome) "Search" else "Home",
                        tint = tokens.onPrimaryAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            IconButton(onClick = onTabs, modifier = Modifier.weight(1f).testTag("nav_tabs")) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .border(1.7.dp, if (isGhost) tokens.burnEmber else tokens.textPrimary, RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tabCount.coerceAtMost(99).toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (isGhost) tokens.burnEmber else tokens.textPrimary
                    )
                }
            }
            IconButton(onClick = onToggleShield, modifier = Modifier.weight(1f).testTag("nav_shield")) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = "Privacy Shields",
                    tint = if (shieldEnabled) tokens.statusSafe else tokens.textTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onBurn, modifier = Modifier.weight(1f).testTag("nav_burn")) {
                Icon(
                    imageVector = Icons.Outlined.LocalFireDepartment,
                    contentDescription = "Burn Session Data",
                    tint = tokens.burnEmber,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onMenu, modifier = Modifier.weight(1f).testTag("nav_menu")) {
                Icon(
                    imageVector = Icons.Outlined.Menu,
                    contentDescription = "Menu",
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        if (showCollapseButton) {
            Surface(
                modifier = Modifier
                    .padding(end = 16.dp, bottom = 6.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onCollapse)
                    .testTag("collapse_dock_button"),
                shape = RoundedCornerShape(999.dp),
                color = tokens.glassSurface.copy(alpha = maxOf(tokens.glassSurface.alpha, 0.94f)),
                border = BorderStroke(0.8.dp, tokens.hairlineBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = "Minimize dock",
                        tint = tokens.primaryAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Minimize",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary
                    )
                }
            }
        }

        if (floatingDock) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Transparent)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = if (tokens.isLight) 12.dp else 16.dp,
                            shape = dockShape,
                            ambientColor = Color.Black.copy(alpha = if (tokens.isLight) 0.14f else 0.45f)
                        ),
                    shape = dockShape,
                    color = tokens.glassSurface.copy(alpha = maxOf(tokens.glassSurface.alpha, 0.94f)),
                    border = dockBorder
                ) {
                    dockContent()
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                color = tokens.surface,
                border = BorderStroke(0.5.dp, tokens.hairlineBorder)
            ) {
                dockContent()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OmniboxOverlay(
    state: BrowserUiState,
    onQueryChange: (String) -> Unit,
    onSubmit: (String, com.example.data.local.entity.SearchEngineEntity?) -> Unit,
    onPasteGo: () -> Unit,
    onVoiceSearch: () -> Unit,
    onSelectEngine: (com.example.data.local.entity.SearchEngineEntity) -> Unit,
    onDeleteSuggestion: (String) -> Unit,
    onDeleteSearchQuery: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onClose: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    fun dismissImeAndRun(action: () -> Unit) {
        runCatching { keyboardController?.hide() }
        runCatching { focusManager.clearFocus(force = true) }
        action()
    }

    BackHandler { dismissImeAndRun(onClose) }

    var holdDeleteQueryTarget by remember { mutableStateOf<String?>(null) }

    val matchingSearchQueries = remember(state.omniboxQuery, state.preferences.searchHistory) {
        val q = state.omniboxQuery.trim()
        val all = state.preferences.searchHistory.distinctBy { it.lowercase() }
        if (q.isEmpty() || q.startsWith("http://", true) || q.startsWith("https://", true)) {
            all.take(10)
        } else {
            all.filter { it.contains(q, ignoreCase = true) }.take(10)
        }
    }

    val uniqueSuggestions = remember(state.omniboxSuggestions) {
        state.omniboxSuggestions.distinctBy { it.lowercase() }
    }

    val matchingHistory = remember(state.omniboxQuery, state.history) {
        val q = state.omniboxQuery.trim()
        if (q.length < 2) state.history.take(5)
        else state.history.filter { it.title.contains(q, true) || it.url.contains(q, true) }.take(5)
    }
    val matchingBookmarks = remember(state.omniboxQuery, state.bookmarks) {
        val q = state.omniboxQuery.trim()
        if (q.length < 2) emptyList()
        else state.bookmarks.filter { !it.isFolder && (it.title.contains(q, true) || it.url.contains(q, true)) }.take(4)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .windowInsetsPadding(WindowInsets.ime)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = { dismissImeAndRun(onClose) }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Close", tint = tokens.textPrimary)
                }
                OutlinedTextField(
                    value = state.omniboxQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search ${state.activeSearchEngine.name}, URL, or !bang…", color = tokens.textTertiary) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { dismissImeAndRun { onSubmit(state.omniboxQuery, null) } }),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.omniboxQuery.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = tokens.textSecondary)
                                }
                            } else {
                                IconButton(onClick = { dismissImeAndRun(onVoiceSearch) }) {
                                    Icon(Icons.Outlined.Mic, contentDescription = "Voice Search", tint = tokens.primaryAccent)
                                }
                                IconButton(onClick = { dismissImeAndRun(onPasteGo) }) {
                                    Icon(Icons.Outlined.ContentPasteGo, contentDescription = "Paste and Go", tint = tokens.textSecondary)
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .testTag("omnibox_input_field"),
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tokens.primaryAccent,
                        unfocusedBorderColor = tokens.hairlineBorder,
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary,
                        focusedContainerColor = tokens.elevatedSurface,
                        unfocusedContainerColor = tokens.elevatedSurface
                    )
                )
            }

            state.instantAnswer?.let { ans ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.elevatedSurface,
                    border = BorderStroke(1.dp, tokens.primaryAccent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ans.label, style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                        Text(ans.value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = tokens.primaryAccent)
                    }
                }
            }

            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (matchingSearchQueries.isNotEmpty()) {
                    item(key = "header_search_history") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SEARCH HISTORY (Hold or tap × to delete)",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textTertiary
                            )
                            TextButton(onClick = onClearSearchHistory, modifier = Modifier.testTag("clear_search_history_button")) {
                                Text("Clear All", style = MaterialTheme.typography.labelSmall, color = tokens.burnEmber)
                            }
                        }
                    }
                    items(matchingSearchQueries, key = { "sh_$it" }) { q ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { dismissImeAndRun { onSubmit(q, null) } },
                                    onLongClick = {
                                        if (state.preferences.hapticsEnabled) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        holdDeleteQueryTarget = q
                                    }
                                )
                                .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)
                                .testTag("search_history_item"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(18.dp))
                            Text(
                                text = q,
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDeleteSearchQuery(q) },
                                modifier = Modifier.testTag("delete_search_history_item")
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Remove from search history", tint = tokens.textTertiary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                items(uniqueSuggestions, key = { "sug_${it.lowercase()}" }) { sug ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { dismissImeAndRun { onSubmit(sug, null) } },
                                onLongClick = {
                                    if (state.preferences.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    onDeleteSuggestion(sug)
                                }
                            )
                            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                        Text(sug, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteSuggestion(sug) }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Delete suggestion", tint = tokens.textTertiary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                items(matchingBookmarks, key = { "bm_${it.id}" }) { bm ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { dismissImeAndRun { onSubmit(bm.url, null) } }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bm.title, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(bm.url, style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                items(matchingHistory, key = { "hist_${it.id}" }) { h ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { dismissImeAndRun { onSubmit(h.url, null) } },
                                onLongClick = {
                                    if (state.preferences.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    onDeleteHistory(h.id)
                                }
                            )
                            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(h.title, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(h.url, style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onDeleteHistory(h.id) }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Delete visited site", tint = tokens.textTertiary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            holdDeleteQueryTarget?.let { target ->
                AlertDialog(
                    onDismissRequest = { holdDeleteQueryTarget = null },
                    title = { Text("Remove Search History?") },
                    text = { Text("Delete \"$target\" from your search bar history? Your saved bookmarks and site tabs won't be touched.") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                onDeleteSearchQuery(target)
                                holdDeleteQueryTarget = null
                            }
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = null, tint = tokens.statusBlocked, modifier = Modifier.size(16.dp))
                            Text(" Delete", color = tokens.statusBlocked)
                        }
                    },
                    dismissButton = {
                        Row {
                            TextButton(
                                onClick = {
                                    onClearSearchHistory()
                                    holdDeleteQueryTarget = null
                                }
                            ) {
                                Text("Clear All")
                            }
                            TextButton(onClick = { holdDeleteQueryTarget = null }) {
                                Text("Cancel")
                            }
                        }
                    }
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.surface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.searchEngines.forEach { engine ->
                    val accent = LuxuryPalettes.parseHex(engine.accentHex, tokens.primaryAccent)
                    val isActive = engine.id == state.activeSearchEngine.id
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { dismissImeAndRun { onSelectEngine(engine) } },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isActive) tokens.primaryAccent else tokens.elevatedSurface,
                        border = BorderStroke(0.5.dp, if (isActive) tokens.primaryAccent else tokens.hairlineBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isActive) tokens.onPrimaryAccent else accent)
                            )
                            Text(
                                text = engine.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isActive) tokens.onPrimaryAccent else tokens.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FindInPageBar(
    query: String,
    activeMatch: Int,
    totalMatches: Int,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    Surface(color = tokens.elevatedSurface, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Find in page…") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.primaryAccent,
                    unfocusedBorderColor = tokens.hairlineBorder,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary
                )
            )
            Text("$activeMatch/$totalMatches", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
            IconButton(onClick = onPrev) { Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Previous", tint = tokens.textPrimary) }
            IconButton(onClick = onNext) { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Next", tint = tokens.textPrimary) }
            IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, contentDescription = "Close", tint = tokens.textPrimary) }
        }
    }
}

@Composable
private fun ReaderModeOverlay(
    article: com.example.engine.ReaderArticle,
    summaryBullets: List<String>,
    onSummarize: () -> Unit,
    onClose: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    BackHandler(onBack = onClose)
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        color = tokens.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Reader · ${article.estimatedMinutes} min read",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textSecondary
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSummarize,
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("reader_summarize_button")
                    ) {
                        Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Summarize", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close Reader", tint = tokens.textPrimary)
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (summaryBullets.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = tokens.elevatedSurface,
                        border = BorderStroke(0.8.dp, tokens.primaryAccent.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Bolt, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(16.dp))
                                Text("Key Takeaways (On-Device)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.primaryAccent)
                            }
                            summaryBullets.forEach { bullet ->
                                Text("• $bullet", style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp), color = tokens.textPrimary)
                            }
                        }
                    }
                }
                Text(article.siteName, style = MaterialTheme.typography.labelMedium, color = tokens.primaryAccent)
                Text(article.title, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                if (article.byline.isNotBlank()) {
                    Text(article.byline, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                }
                article.contentParagraphs.forEach { para ->
                    Text(para, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 29.sp), color = tokens.textPrimary.copy(alpha = 0.92f))
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

private fun isLikelyMediaUrl(url: String): Boolean {
    val lower = url.lowercase()
    return lower.contains("youtube.com/watch") ||
        lower.contains("m.youtube.com/watch") ||
        lower.contains("youtu.be/") ||
        lower.contains("youtube.com/shorts") ||
        lower.contains("vimeo.com/") ||
        lower.contains("dailymotion.com/video") ||
        lower.contains("twitch.tv/") ||
        lower.contains("open.spotify.com/") ||
        lower.contains("soundcloud.com/")
}

@Composable
private fun FloatingMediaControlPill(
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onSelectSpeed: (Float) -> Unit
) {
    val tokens = LocalAetherTokens.current
    val speeds = remember { listOf(1.0f, 1.25f, 1.5f, 2.0f) }
    var speedIdx by remember { mutableIntStateOf(0) }
    val currentSpeed = speeds[speedIdx]
    val borderColor = if (tokens.aiAccentLining) tokens.aiLiningColor.copy(alpha = 0.55f) else tokens.specularHighlight

    Surface(
        modifier = Modifier
            .shadow(
                elevation = if (tokens.isLight) 8.dp else 12.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = Color.Black.copy(alpha = if (tokens.isLight) 0.14f else 0.42f)
            )
            .drawWithContent {
                drawContent()
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, tokens.specularHighlight, Color.Transparent)
                    ),
                    start = Offset(20f, 1.5f),
                    end = Offset(size.width - 20f, 1.5f),
                    strokeWidth = 1.6f
                )
            }
            .testTag("floating_media_control_pill"),
        shape = RoundedCornerShape(999.dp),
        color = tokens.glassSurface.copy(alpha = maxOf(tokens.glassSurface.alpha, 0.93f)),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.testTag("media_pill_mute_button")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                    contentDescription = if (isMuted) "Unmute tab audio" else "Mute tab audio",
                    tint = if (isMuted) tokens.burnEmber else tokens.statusSafe,
                    modifier = Modifier.size(19.dp)
                )
            }
            Box(
                modifier = Modifier
                    .height(20.dp)
                    .size(width = 1.dp, height = 20.dp)
                    .background(tokens.hairlineBorder)
            )
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                        speedIdx = (speedIdx + 1) % speeds.size
                        onSelectSpeed(speeds[speedIdx])
                    }
                    .testTag("media_pill_speed_button"),
                shape = RoundedCornerShape(999.dp),
                color = Color.Transparent
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Speed,
                        contentDescription = "Cycle video playback speed",
                        tint = tokens.primaryAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (currentSpeed == 1.0f) "1×" else if (currentSpeed == 2.0f) "2×" else "${currentSpeed}×",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary
                    )
                }
            }
        }
    }
}

