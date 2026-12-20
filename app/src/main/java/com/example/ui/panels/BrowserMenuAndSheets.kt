package com.example.ui.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.OmniboxIntelligence
import com.example.ui.browser.BrowserOverlay
import com.example.ui.browser.BrowserUiState
import com.example.ui.browser.BrowserViewModel
import com.example.ui.theme.LocalAetherTokens
import com.example.ui.theme.LuxuryPalettes

private data class MenuActionItem(val label: String, val icon: ImageVector, val onClick: () -> Unit)

@Composable
fun BrowserMenuSheet(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val activeTab = state.activeTab
    val onWebPage = activeTab != null && !activeTab.isHome

    val actions = remember(onWebPage, activeTab?.isDesktopMode, state.preferences.forcedDarkModeGlobal, state.isSplitScreen) {
        buildList {
            add(MenuActionItem("Search Engines", Icons.Outlined.Search) { viewModel.setOverlay(BrowserOverlay.SEARCH_ENGINES) })
            add(MenuActionItem("Bookmarks", Icons.Outlined.Bookmarks) { viewModel.setOverlay(BrowserOverlay.BOOKMARKS) })
            add(MenuActionItem("History", Icons.Outlined.History) { viewModel.setOverlay(BrowserOverlay.HISTORY) })
            add(MenuActionItem("Downloads", Icons.Outlined.Download) { viewModel.setOverlay(BrowserOverlay.DOWNLOADS) })
            add(MenuActionItem("MCP Bridge", Icons.Outlined.Hub) { viewModel.setOverlay(BrowserOverlay.MCP_HUB) })
            add(MenuActionItem("Passwords", Icons.Outlined.Key) { viewModel.setOverlay(BrowserOverlay.PASSWORD_VAULT) })
            add(MenuActionItem(if (state.preferences.stealthOnionModeEnabled) "Stealth ON" else "Stealth", Icons.Outlined.VpnKey) { viewModel.toggleStealthOnionMode(); onDismiss() })
            add(MenuActionItem("Privacy Shield", Icons.Outlined.Shield) { viewModel.setOverlay(BrowserOverlay.SHIELD) })
            add(MenuActionItem("QR Code", Icons.Outlined.QrCode2) { viewModel.setOverlay(BrowserOverlay.QR_CODE) })
            add(MenuActionItem("Userscripts", Icons.Outlined.Extension) { viewModel.setOverlay(BrowserOverlay.USERSCRIPTS) })
            add(MenuActionItem("DevTools", Icons.Outlined.Code) { viewModel.setOverlay(BrowserOverlay.DEVTOOLS) })
            add(MenuActionItem(if (state.isSplitScreen) "Exit Split" else "Split Screen", Icons.Outlined.Splitscreen) { viewModel.toggleSplitScreen() })
            add(MenuActionItem("Dark Mode", Icons.Outlined.DarkMode) { viewModel.toggleForcedDarkModeGlobal() })
            add(MenuActionItem("Customize", Icons.Outlined.Palette) { viewModel.setOverlay(BrowserOverlay.CUSTOMIZATION) })
            add(MenuActionItem("Settings", Icons.Outlined.Settings) { viewModel.setOverlay(BrowserOverlay.SETTINGS) })
            add(MenuActionItem("About", Icons.Outlined.Info) { viewModel.setOverlay(BrowserOverlay.ABOUT_CREATOR) })
            add(MenuActionItem("Ghost Tab", Icons.Outlined.VisibilityOff) { viewModel.openNewTab(isGhost = true) })
            if (onWebPage) {
                add(MenuActionItem("Bookmark", Icons.Outlined.BookmarkAdd) { viewModel.toggleBookmarkCurrentPage(); onDismiss() })
                add(MenuActionItem("Reader", Icons.Outlined.AutoStories) { viewModel.openReaderMode() })
                add(MenuActionItem("Translate", Icons.Outlined.Translate) { viewModel.translateCurrentPage() })
                add(MenuActionItem("Find Page", Icons.Outlined.FindInPage) { viewModel.setOverlay(BrowserOverlay.FIND_IN_PAGE) })
                add(MenuActionItem(if (activeTab?.isDesktopMode == true) "Mobile Site" else "Desktop", Icons.Outlined.DesktopWindows) { viewModel.toggleDesktopMode(); onDismiss() })
                add(MenuActionItem("Video Speed", Icons.Outlined.Speed) { viewModel.setOverlay(BrowserOverlay.VIDEO_SPEED) })
                add(MenuActionItem("Zap Element", Icons.Outlined.CleaningServices) { viewModel.activateElementZapper() })
                add(MenuActionItem("Share URL", Icons.Outlined.Share) { viewModel.shareCurrentPage(); onDismiss() })
                add(MenuActionItem("Save PDF", Icons.Outlined.PictureAsPdf) { viewModel.saveCurrentPageAsPdf(); onDismiss() })
                add(MenuActionItem("Screenshot", Icons.Outlined.Screenshot) { viewModel.saveCurrentScreenshot(); onDismiss() })
                add(MenuActionItem("Offline MHT", Icons.Outlined.SaveAlt) { viewModel.saveCurrentOfflineMhtml(); onDismiss() })
                add(MenuActionItem("Add Shortcut", Icons.Outlined.InstallMobile) { viewModel.pinCurrentWebApp(); onDismiss() })
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .windowInsetsPadding(WindowInsets.navigationBars),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = tokens.surface,
            border = androidx.compose.foundation.BorderStroke(0.5.dp, tokens.hairlineBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ayush Khoj Menu", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = tokens.textSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(if (onWebPage) 360.dp else 220.dp)
                ) {
                    items(actions) { item ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = item.onClick)
                                .padding(vertical = 8.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.elevatedSurface)
                                    .border(0.5.dp, tokens.hairlineBorder, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(item.icon, contentDescription = item.label, tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchEnginesManagerSheet(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    var showAddForm by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("https://example.com/search?q=%s") }
    var newKeyword by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("") }

    val engines = remember(state.searchEngines, filter) {
        if (filter.isBlank()) state.searchEngines
        else state.searchEngines.filter { it.name.contains(filter, true) || it.bangCommand.contains(filter, true) }
    }

    FullPanelScaffold(
        title = "Search Engines (${state.searchEngines.size})",
        onClose = onDismiss,
        trailingAction = {
            IconButton(onClick = { showAddForm = !showAddForm }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add Custom Engine", tint = tokens.textPrimary)
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            if (showAddForm) {
                Surface(
                    color = tokens.elevatedSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Add Custom Search Engine", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = newKeyword, onValueChange = { newKeyword = it }, label = { Text("Shortcut (e.g. myeng)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = newUrl, onValueChange = { newUrl = it }, label = { Text("URL with %s placeholder") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                viewModel.addCustomSearchEngine(newName, newUrl, newKeyword)
                                newName = ""; newKeyword = ""; showAddForm = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
                        ) { Text("Save Engine") }
                    }
                }
            }

            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                placeholder = { Text("Search DuckDuckGo, Google, Startpage, Perplexity…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(engines, key = { it.id }) { engine ->
                    val accent = LuxuryPalettes.parseHex(engine.accentHex, tokens.textPrimary)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            if (engine.isDefaultNormal) 1.dp else 0.5.dp,
                            if (engine.isDefaultNormal) tokens.primaryAccent else tokens.hairlineBorder
                        )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(engine.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = accent)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(engine.name, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                    Text("${engine.bangCommand} · ${if (engine.isDefaultNormal) "Normal Default" else if (engine.isDefaultGhost) "Ghost Default" else "Available"}", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                                }
                                if (!engine.isBuiltIn) {
                                    IconButton(onClick = { viewModel.deleteCustomSearchEngine(engine) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = tokens.statusBlocked, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SmallPillChip(
                                    text = if (engine.isDefaultNormal) "Default ✓" else "Set Default",
                                    selected = engine.isDefaultNormal,
                                    onClick = { viewModel.setDefaultNormalEngine(engine.id) }
                                )
                                SmallPillChip(
                                    text = if (engine.isDefaultGhost) "Ghost ✓" else "Set Ghost",
                                    selected = engine.isDefaultGhost,
                                    onClick = { viewModel.setDefaultGhostEngine(engine.id) }
                                )
                                SmallPillChip(
                                    text = if (engine.isEnabledInQuickBar) "Quick Bar ON" else "Quick Bar OFF",
                                    selected = engine.isEnabledInQuickBar,
                                    onClick = { viewModel.toggleEngineQuickBar(engine) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacyShieldSheet(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val host = OmniboxIntelligence.extractHost(state.activeTab?.url.orEmpty())
    val whitelisted = viewModel.isCurrentSiteWhitelisted()

    FullPanelScaffold(
        title = "Privacy Shield",
        onClose = onDismiss,
        trailingAction = {
            IconButton(onClick = { viewModel.updateAdFilterLists() }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Update Filters", tint = tokens.textPrimary)
            }
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.elevatedSurface,
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            StatBlock("Ads Blocked", "${state.preferences.totalAdsBlocked}", tokens.statusSafe)
                            StatBlock("Trackers Killed", "${state.preferences.totalTrackersKilled}", tokens.textPrimary)
                            StatBlock("Data Saved", "${state.preferences.totalBytesSaved / 1024} KB", tokens.textSecondary)
                        }
                        if (host.isNotBlank()) {
                            HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(host, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                    Text(if (whitelisted) "Shield paused for this site" else "Protected on this site", style = MaterialTheme.typography.labelSmall, color = if (whitelisted) tokens.burnEmber else tokens.statusSafe)
                                }
                                Switch(checked = !whitelisted, onCheckedChange = { viewModel.toggleWhitelistForCurrentSite() })
                            }
                        }
                    }
                }
            }

            item {
                ShieldToggleRow("Stealth Onion Mode (Hide Location & Device)", state.preferences.stealthOnionModeEnabled) { viewModel.toggleStealthOnionMode() }
                Text(
                    state.stealthStatus.summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.stealthStatus.isLocalProxyReachable) tokens.statusSafe else tokens.textTertiary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                ShieldToggleRow("Keep Logins Across All Search Engines", state.preferences.keepUnifiedSessionsEnabled) { viewModel.togglePref("keep_unified_sessions", it) }
                ShieldToggleRow("Smart OAuth 2.0 SSO Cookies (Google/MS)", state.preferences.smartOAuthCookiesEnabled) { viewModel.togglePref("smart_oauth_cookies", it) }
                ShieldToggleRow("Ad & Tracker Blocker", state.preferences.adBlockerEnabled) { viewModel.togglePref("ad_blocker_enabled", it) }
                ShieldToggleRow("Cosmetic Ad Collapsing", state.preferences.cosmeticFilteringEnabled) { viewModel.togglePref("cosmetic_filter_enabled", it) }
                ShieldToggleRow("Auto-Dismiss Cookie Popups", state.preferences.cookieConsentAutoBlock) { viewModel.togglePref("cookie_autoblock_enabled", it) }
                ShieldToggleRow("URL Tracking Stripper", state.preferences.urlTrackingStripperEnabled) { viewModel.togglePref("url_stripper_enabled", it) }
                ShieldToggleRow("Global Privacy Control (GPC)", state.preferences.globalPrivacyControlEnabled) { viewModel.togglePref("gpc_enabled", it) }
                ShieldToggleRow("Anti-Fingerprinting Noise", state.preferences.antiFingerprintNoiseEnabled) { viewModel.togglePref("anti_fingerprint_enabled", it) }
                ShieldToggleRow("Strict Block Third-Party Cookies", state.preferences.blockThirdPartyCookies) { viewModel.togglePref("block_3p_cookies", it) }
                ShieldToggleRow("Strict HTTPS-Only Mode", state.preferences.httpsOnlyMode) { viewModel.togglePref("https_only_mode", it) }
                ShieldToggleRow("AI Content Filter (BETA · ${state.preferences.totalAiBlocksRemoved})", state.preferences.aiContentFilterBetaEnabled) { viewModel.togglePref("ai_content_filter_beta", it) }
            }

            item {
                Text("FILTER SUBSCRIPTIONS", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
            }
            items(state.filterLists, key = { it.id }) { fl ->
                Surface(shape = RoundedCornerShape(12.dp), color = tokens.surface, border = androidx.compose.foundation.BorderStroke(0.5.dp, tokens.hairlineBorder)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fl.name, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
                            Text("${fl.category.uppercase()} · ${fl.ruleCount} rules", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                        }
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = tokens.statusSafe, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SslCertificateDialog(
    state: BrowserUiState,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val info = state.activeTab?.sslInfo
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(24.dp).clickable(enabled = false) {},
            shape = RoundedCornerShape(20.dp),
            color = tokens.surface,
            border = androidx.compose.foundation.BorderStroke(0.5.dp, tokens.hairlineBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = if (info?.isSecure == true) tokens.statusSafe else tokens.statusBlocked)
                    Text("Connection Security", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                }
                Text(info?.protocolNote ?: "No active page", style = MaterialTheme.typography.titleMedium, color = if (info?.isSecure == true) tokens.statusSafe else tokens.statusBlocked)
                Text("Host: ${info?.host ?: "-"}", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                Text("Issued By: ${info?.issuedBy ?: "-"}", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                Text("Valid Until: ${info?.validUntil ?: "-"}", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
fun VideoSpeedSheet(
    currentSpeed: Float,
    onSpeedSelect: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().clickable(enabled = false) {}.windowInsetsPadding(WindowInsets.navigationBars),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color = tokens.surface
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Playback Speed: ${"%.2f".format(currentSpeed)}x", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                Slider(value = currentSpeed, onValueChange = onSpeedSelect, valueRange = 0.25f..4.0f)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf(0.5f, 1.0f, 1.5f, 2.0f, 3.0f).forEach { spd ->
                        SmallPillChip(text = "${spd}x", selected = currentSpeed == spd, onClick = { onSpeedSelect(spd) })
                    }
                }
            }
        }
    }
}

@Composable
fun FullPanelScaffold(
    title: String,
    onClose: () -> Unit,
    trailingAction: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = tokens.textPrimary)
                }
                Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary, modifier = Modifier.weight(1f))
                trailingAction?.invoke()
            }
            HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
            Spacer(modifier = Modifier.height(10.dp))
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) { content() }
        }
    }
}

@Composable
fun SmallPillChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val tokens = LocalAetherTokens.current
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) tokens.primaryAccent else tokens.elevatedSurface,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, if (selected) tokens.primaryAccent else tokens.hairlineBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) tokens.onPrimaryAccent else tokens.textSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun StatBlock(label: String, value: String, color: Color) {
    val tokens = LocalAetherTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
    }
}

@Composable
private fun ShieldToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val tokens = LocalAetherTokens.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
