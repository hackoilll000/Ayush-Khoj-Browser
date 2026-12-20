package com.example.ui.browser

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPasteGo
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.engine.OmniboxIntelligence
import com.example.ui.theme.LocalAetherTokens
import com.example.ui.theme.LuxuryPalettes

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

    BackHandler(enabled = state.activeOverlay != BrowserOverlay.NONE || activeTab?.isHome == false || activeTab?.canGoBack == true) {
        viewModel.goBack()
    }

    val renderDock: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = !state.isToolbarHidden && !state.isFullscreenVideo,
            enter = slideInVertically { if (toolbarAtTop) -it else it },
            exit = slideOutVertically { if (toolbarAtTop) -it else it }
        ) {
            FloatingGlassDock(
                canGoBack = activeTab?.canGoBack == true || activeTab?.isHome == false,
                canGoForward = activeTab?.canGoForward == true,
                isHome = activeTab?.isHome != false,
                tabCount = state.visibleTabs.size,
                isGhost = state.isGhostModeView,
                shieldEnabled = state.preferences.adBlockerEnabled && !viewModel.isCurrentSiteWhitelisted(),
                floatingDock = state.preferences.floatingBottomDock,
                onBack = { viewModel.goBack() },
                onForward = { viewModel.goForward() },
                onHomeOrSearch = {
                    if (activeTab?.isHome == true) viewModel.openOmnibox() else viewModel.goHome()
                },
                onTabs = { viewModel.setOverlay(BrowserOverlay.TABS) },
                onToggleShield = { viewModel.setOverlay(BrowserOverlay.SHIELD) },
                onBurn = { viewModel.burnSession() },
                onMenu = { viewModel.setOverlay(BrowserOverlay.MENU) }
            )
        }
    }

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
                renderDock()
            }

            // Top address bar shown when browsing a web page
            AnimatedVisibility(
                visible = activeTab != null && !activeTab.isHome && !state.isToolbarHidden && !state.isFullscreenVideo,
                enter = slideInVertically { -it },
                exit = slideOutVertically { -it }
            ) {
                activeTab?.let { tab ->
                    TopAddressBar(
                        tabUrl = tab.url,
                        isSecure = tab.url.startsWith("https://"),
                        isLoading = tab.isLoading,
                        progress = tab.progress,
                        blockedCount = tab.blockedCount,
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
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (state.isSplitScreen && state.secondaryTab != null) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            TabViewportContent(state, activeTab?.id.orEmpty(), viewModel, onVoiceSearch)
                        }
                        HorizontalDivider(thickness = 2.dp, color = tokens.hairlineBorder)
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            TabViewportContent(state, state.secondaryTab!!.id, viewModel, onVoiceSearch)
                        }
                    }
                } else {
                    TabViewportContent(state, activeTab?.id.orEmpty(), viewModel, onVoiceSearch)
                }
            }

            if (!toolbarAtTop) {
                renderDock()
            } else {
                Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
            }
        }

        // Burning Animation Overlay
        AnimatedVisibility(visible = state.isBurning) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.88f)),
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

@Composable
private fun TabViewportContent(
    state: BrowserUiState,
    tabId: String,
    viewModel: BrowserViewModel,
    onVoiceSearch: () -> Unit
) {
    val tab = state.tabs.firstOrNull { it.id == tabId } ?: return
    if (tab.isHome) {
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
            onOpenShield = { viewModel.setOverlay(BrowserOverlay.SHIELD) },
            onSwitchMode = { ghost -> viewModel.toggleGhostModeView(ghost) },
            onOpenWorkspaces = { viewModel.setOverlay(BrowserOverlay.TABS) },
            onOpenAbout = { viewModel.setOverlay(BrowserOverlay.ABOUT_CREATOR) },
            onTapFeedback = { viewModel.playSound(com.example.core.audio.BrowserSound.TAP) }
        )
    } else {
        val engine = remember(tab.id) { viewModel.getOrCreateWebEngine(tab.id) }
        if (engine != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = {
                    (engine.webView.parent as? ViewGroup)?.removeView(engine.webView)
                    engine.webView
                },
                update = { wv ->
                    wv.settings.textZoom = state.preferences.webTextZoomPercent.coerceIn(50, 200)
                }
            )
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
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
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenOmnibox)
                    .testTag("top_address_pill"),
                shape = RoundedCornerShape(999.dp),
                color = tokens.elevatedSurface,
                border = BorderStroke(0.6.dp, tokens.hairlineBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                    modifier = Modifier.padding(horizontal = 11.dp),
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
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHomeOrSearch: () -> Unit,
    onTabs: () -> Unit,
    onToggleShield: () -> Unit,
    onBurn: () -> Unit,
    onMenu: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val dockContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 6.dp)
                .pointerInput(Unit) {
                    var dragY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dragY = 0f },
                        onVerticalDrag = { _, dy -> dragY += dy },
                        onDragEnd = {
                            if (dragY < -55f) onTabs()
                            dragY = 0f
                        }
                    )
                },
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, enabled = canGoBack, modifier = Modifier.testTag("nav_back")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = if (canGoBack) tokens.textPrimary else tokens.textTertiary.copy(alpha = 0.5f),
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(onClick = onForward, enabled = canGoForward, modifier = Modifier.testTag("nav_forward")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Forward",
                    tint = if (canGoForward) tokens.textPrimary else tokens.textTertiary.copy(alpha = 0.5f),
                    modifier = Modifier.size(21.dp)
                )
            }
            // Center elevated Home / Search trigger pill
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(42.dp)
                    .clip(CircleShape)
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
            IconButton(onClick = onTabs, modifier = Modifier.testTag("nav_tabs")) {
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
            IconButton(onClick = onToggleShield, modifier = Modifier.testTag("nav_shield")) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = "Privacy Shields",
                    tint = if (shieldEnabled) tokens.statusSafe else tokens.textTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onBurn, modifier = Modifier.testTag("nav_burn")) {
                Icon(
                    imageVector = Icons.Outlined.LocalFireDepartment,
                    contentDescription = "Burn Session Data",
                    tint = tokens.burnEmber,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onMenu, modifier = Modifier.testTag("nav_menu")) {
                Icon(
                    imageVector = Icons.Outlined.Menu,
                    contentDescription = "Menu",
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(21.dp)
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
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = if (tokens.isLight) 12.dp else 16.dp,
                        shape = RoundedCornerShape(30.dp),
                        ambientColor = Color.Black.copy(alpha = if (tokens.isLight) 0.14f else 0.45f)
                    ),
                shape = RoundedCornerShape(30.dp),
                color = tokens.glassSurface,
                border = BorderStroke(0.8.dp, if (tokens.isLight) tokens.hairlineBorder else Color.White.copy(alpha = 0.16f))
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

@Composable
private fun OmniboxOverlay(
    state: BrowserUiState,
    onQueryChange: (String) -> Unit,
    onSubmit: (String, com.example.data.local.entity.SearchEngineEntity?) -> Unit,
    onPasteGo: () -> Unit,
    onVoiceSearch: () -> Unit,
    onSelectEngine: (com.example.data.local.entity.SearchEngineEntity) -> Unit,
    onClose: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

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
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Close", tint = tokens.textPrimary)
                }
                OutlinedTextField(
                    value = state.omniboxQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search ${state.activeSearchEngine.name}, URL, or !bang…", color = tokens.textTertiary) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { onSubmit(state.omniboxQuery, null) }),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.omniboxQuery.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = tokens.textSecondary)
                                }
                            } else {
                                IconButton(onClick = onVoiceSearch) {
                                    Icon(Icons.Outlined.Mic, contentDescription = "Voice Search", tint = tokens.primaryAccent)
                                }
                                IconButton(onClick = onPasteGo) {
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
                items(state.omniboxSuggestions) { sug ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSubmit(sug, null) }
                            .padding(horizontal = 20.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                        Text(sug, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                items(matchingBookmarks, key = { "bm_${it.id}" }) { bm ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSubmit(bm.url, null) }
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
                            .clickable { onSubmit(h.url, null) }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(h.title, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(h.url, style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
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
                            .clickable { onSelectEngine(engine) },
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
    Surface(
        modifier = Modifier
            .fillMaxSize()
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
