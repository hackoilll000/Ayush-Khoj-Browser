package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.config.BrowserConfig
import com.example.core.config.BrowserFontPreset
import com.example.core.config.DohProvider
import com.example.core.config.HomeUiStyle
import com.example.core.config.SoundPack
import com.example.core.config.TabSwitcherStyle
import com.example.core.config.ThemePreset
import com.example.core.config.ToolbarDensity
import com.example.core.config.UserAgentPreset
import com.example.ui.browser.BrowserOverlay
import com.example.ui.browser.BrowserUiState
import com.example.ui.browser.BrowserViewModel
import com.example.ui.panels.FullPanelScaffold
import com.example.ui.panels.SmallPillChip
import com.example.ui.theme.LocalAetherTokens
import com.example.ui.theme.LuxuryPalettes

/**
 * Full Settings hub — ALL customization controls live cleanly inside Settings / Customization Studio,
 * keeping the Home Search Screen ultra-clean and distraction-free.
 */
@Composable
fun SettingsScreen(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val prefs = state.preferences

    FullPanelScaffold(title = "Settings", onClose = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                SettingsNavCard(
                    icon = Icons.Outlined.Palette,
                    title = "Customization Studio",
                    subtitle = "${prefs.themePreset.label} · ${prefs.fontPreset.label} · ${prefs.cornerRadiusDp.toInt()}dp radius",
                    onClick = { viewModel.setOverlay(BrowserOverlay.CUSTOMIZATION) }
                )
            }
            item {
                SettingsNavCard(
                    icon = Icons.Outlined.Search,
                    title = "Search Engines (${state.searchEngines.size})",
                    subtitle = "Default: ${state.defaultNormalEngine.name} · Ghost: ${state.defaultGhostEngine.name}",
                    onClick = { viewModel.setOverlay(BrowserOverlay.SEARCH_ENGINES) }
                )
            }
            item {
                SettingsNavCard(
                    icon = Icons.Outlined.Shield,
                    title = "Privacy Shield & Filters",
                    subtitle = "${prefs.totalAdsBlocked + prefs.totalTrackersKilled} blocked · DoH: ${prefs.dohProvider.label}",
                    onClick = { viewModel.setOverlay(BrowserOverlay.SHIELD) }
                )
            }
            item {
                SettingsNavCard(
                    icon = Icons.Outlined.Hub,
                    title = "MCP AI Bridge (Local)",
                    subtitle = if (prefs.mcpEnabled) "Active on 127.0.0.1:${prefs.mcpPort} · Token Auth" else "Off · Connect local AI agents & bots",
                    onClick = { viewModel.setOverlay(BrowserOverlay.MCP_HUB) }
                )
            }
            item {
                SettingsNavCard(
                    icon = Icons.Outlined.Key,
                    title = "Password Vault",
                    subtitle = "Hardware-backed AES-256-GCM saved logins",
                    onClick = { viewModel.setOverlay(BrowserOverlay.PASSWORD_VAULT) }
                )
            }
            item {
                SettingsNavCard(
                    icon = Icons.Outlined.Backup,
                    title = "Encrypted Backup & Restore",
                    subtitle = "Export/import full profile as JSON or AES-256",
                    onClick = { viewModel.setOverlay(BrowserOverlay.BACKUP) }
                )
            }
            item {
                SettingsNavCard(
                    icon = Icons.Outlined.Replay,
                    title = "Replay Welcome & Engine Setup",
                    subtitle = "Re-open onboarding intro and search engine picker",
                    onClick = { viewModel.replayOnboarding() }
                )
            }

            item { SectionLabel("EXPERIMENTAL · BETA TESTING") }
            item {
                SettingsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.FilterAlt, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(18.dp))
                        Text("AI & Synthetic Content Filter", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary, modifier = Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.primaryAccent.copy(alpha = 0.16f),
                            border = BorderStroke(0.5.dp, tokens.primaryAccent.copy(alpha = 0.45f))
                        ) {
                            Text("BETA", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = tokens.primaryAccent, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                        Switch(
                            checked = prefs.aiContentFilterBetaEnabled,
                            onCheckedChange = { viewModel.togglePref("ai_content_filter_beta", it) }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Reduces web-search AI summary cards, known AI content-farm domains & self-labeled synthetic cards. Beta testing: may miss or occasionally hide legitimate content. Hidden so far: ${prefs.totalAiBlocksRemoved}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textTertiary
                    )
                }
            }

            item { SectionLabel("SOUND, HAPTICS & VOICE GUIDE") }
            item {
                SettingsCard {
                    SettingToggle(
                        "Interactive Sound Effects",
                        "Crisp synthesized clicks, chimes & mode transitions",
                        prefs.soundEffectsEnabled
                    ) { viewModel.togglePref("sound_effects_enabled", it) }
                    if (prefs.soundEffectsEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SoundPack.entries.forEach { pack ->
                                SmallPillChip(pack.label, prefs.soundPack == pack) { viewModel.selectSoundPack(pack) }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Sound Volume", style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                            Text("${(prefs.soundVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                        }
                        Slider(value = prefs.soundVolume, onValueChange = viewModel::setSoundVolume, valueRange = 0.1f..1.0f)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle(
                        "Haptic Vibration Feedback",
                        "Subtle tactile feedback on buttons and gestures",
                        prefs.hapticsEnabled
                    ) { viewModel.togglePref("haptics_enabled", it) }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle(
                        "TTS Voice Guide (Optional)",
                        "Off by default. Speaks helpful tips during tutorials & mode switches only when ON.",
                        prefs.ttsGuideEnabled
                    ) { viewModel.setTtsGuideEnabled(it) }
                }
            }

            item { SectionLabel("SEARCH & OMNIBOX") }
            item {
                SettingsCard {
                    SettingToggle("Live Search Suggestions", "Query active search engine as you type", prefs.enableSearchSuggestions) {
                        viewModel.togglePref("enable_search_suggestions", it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Swipe Address Bar to Switch Tabs", "Slide horizontally across URL bar", prefs.addressBarSwipeTabs) {
                        viewModel.togglePref("address_swipe_tabs", it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Auto-Hide Toolbars on Scroll", "Immersive full-screen reading", prefs.autoHideToolbarsOnScroll) {
                        viewModel.togglePref("auto_hide_toolbars", it)
                    }
                }
            }

            item { SectionLabel("STEALTH ONION & UNIFIED SESSIONS") }
            item {
                SettingsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.VpnKey, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Stealth Onion Mode", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                            Text(state.stealthStatus.summary, style = MaterialTheme.typography.labelSmall, color = if (state.stealthStatus.isLocalProxyReachable) tokens.statusSafe else tokens.textTertiary)
                        }
                        Switch(checked = prefs.stealthOnionModeEnabled, onCheckedChange = { viewModel.toggleStealthOnionMode() })
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle(
                        "Unified Login Across Search Engines",
                        "Stay signed in to YouTube, Google, GitHub, etc. when switching between search engines",
                        prefs.keepUnifiedSessionsEnabled
                    ) { viewModel.togglePref("keep_unified_sessions", it) }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle(
                        "Smart OAuth 2.0 SSO Cookies",
                        "Allows Google/Microsoft Sign-In redirects across websites without re-login",
                        prefs.smartOAuthCookiesEnabled
                    ) { viewModel.togglePref("smart_oauth_cookies", it) }
                }
            }

            item { SectionLabel("NETWORK & PRIVACY") }
            item {
                SettingsCard {
                    Text("DNS-over-HTTPS (DoH)", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DohProvider.entries.filter { it != DohProvider.CUSTOM }.forEach { doh ->
                            SmallPillChip(doh.label, prefs.dohProvider == doh) { viewModel.setDohProvider(doh) }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("User-Agent Spoofer", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UserAgentPreset.entries.filter { it != UserAgentPreset.CUSTOM }.forEach { ua ->
                            SmallPillChip(ua.label, prefs.userAgentPreset == ua) { viewModel.setUserAgentPreset(ua) }
                        }
                    }
                }
            }

            item { SectionLabel("MEDIA, READING & PERFORMANCE") }
            item {
                SettingsCard {
                    SettingToggle("Smart Forced Dark Mode", "Darken bright sites while preserving images", prefs.forcedDarkModeGlobal) {
                        viewModel.toggleForcedDarkModeGlobal()
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Ultra Data Saver", "Block heavy images on metered links", prefs.ultraDataSaverEnabled) {
                        viewModel.togglePref("ultra_data_saver", it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Background Media Playback", "Continue audio when minimized", prefs.backgroundMediaPlayback) {
                        viewModel.togglePref("bg_media_playback", it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Fast DNS Prefetching", "Pre-resolve popular domains for faster loads", prefs.fastDnsPrefetchEnabled) {
                        viewModel.togglePref("fast_dns_prefetch", it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Burn History on Session Burn", "Also erase history when tapping Burn", prefs.burnHistory) {
                        viewModel.togglePref("burn_history", it)
                    }
                }
            }

            item { SectionLabel("ABOUT & CREATOR") }
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { viewModel.setOverlay(BrowserOverlay.ABOUT_CREATOR) },
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.surface,
                    border = BorderStroke(0.6.dp, tokens.hairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.creator_ayush_mondal),
                            contentDescription = "Ayush Mondal",
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.BottomCenter,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(1.dp, tokens.primaryAccent.copy(alpha = 0.6f), CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Built by ${BrowserConfig.AUTHOR_NAME}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                            Text("${BrowserConfig.AUTHOR_GRADE} · Copyright, Disclaimers & Info", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        }
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = tokens.textTertiary)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomizationStudioScreen(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val prefs = state.preferences

    FullPanelScaffold(title = "Customization Studio", onClose = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Live Real-Time Preview Card
            item {
                Surface(
                    shape = RoundedCornerShape(tokens.cornerRadiusDp.dp),
                    color = tokens.background,
                    border = BorderStroke(0.75.dp, tokens.hairlineBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("LIVE PREVIEW", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp), color = tokens.textTertiary)
                        Text(
                            BrowserConfig.APP_DISPLAY_NAME.uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black, letterSpacing = 3.sp),
                            color = tokens.textPrimary
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(prefs.cornerRadiusDp.dp),
                            color = tokens.elevatedSurface.copy(alpha = prefs.glassOpacity),
                            border = BorderStroke(0.8.dp, tokens.primaryAccent.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Search with ${state.activeSearchEngine.name}…", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape((prefs.cornerRadiusDp * 0.5f).coerceIn(4f, 12f).dp))
                                        .background(tokens.primaryAccent)
                                )
                            }
                        }
                    }
                }
            }
            item {
                SettingsCard {
                    Text(
                        "Home UI Design Style",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HomeUiStyle.entries.forEach { style ->
                            SmallPillChip(style.label, prefs.homeUiStyle == style) { viewModel.selectHomeUiStyle(style) }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(prefs.homeUiStyle.subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                }
            }
            item {
                SettingsCard {
                    Text(
                        "Premium Color Themes (${ThemePreset.entries.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ThemePreset.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { preset ->
                                val selected = prefs.themePreset == preset
                                val borderColor = if (selected) {
                                    Color(preset.previewAccentHex)
                                } else {
                                    Color(if (preset.isLight) 0x22000000 else 0x28FFFFFF)
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            viewModel.selectTheme(preset)
                                            viewModel.selectAccent("auto")
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(preset.previewSurfaceHex),
                                    border = BorderStroke(if (selected) 2.dp else 0.7.dp, borderColor)
                                ) {
                                    ThemeSwatchTileContent(preset = preset, selected = selected)
                                }
                            }
                        }
                    }
                }
            }
            item {
                SettingsCard {
                    Text("Accent Color", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LuxuryPalettes.accentSwatches.forEach { sw ->
                            val active = prefs.accentHex.equals(sw.hex, true)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(sw.color)
                                    .border(if (active) 2.5.dp else 0.5.dp, if (active) tokens.textPrimary else tokens.hairlineBorder, CircleShape)
                                    .clickable { viewModel.selectAccent(sw.hex) }
                            )
                        }
                    }
                }
            }
            item {
                SettingsCard {
                    Text("Typography", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrowserFontPreset.entries.forEach { fp ->
                            SmallPillChip(fp.label, prefs.fontPreset == fp) { viewModel.selectFont(fp) }
                        }
                    }
                }
            }
            item {
                SettingsCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Corner Radius", style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
                        Text("${prefs.cornerRadiusDp.toInt()} dp", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                    }
                    Slider(value = prefs.cornerRadiusDp, onValueChange = viewModel::setCornerRadius, valueRange = 0f..28f)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Surface Glass Opacity", style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
                        Text("${(prefs.glassOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                    }
                    Slider(value = prefs.glassOpacity, onValueChange = viewModel::setGlassOpacity, valueRange = 0.3f..1.0f)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Web Page Text Zoom", style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
                        Text("${prefs.webTextZoomPercent}%", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                    }
                    Slider(value = prefs.webTextZoomPercent.toFloat(), onValueChange = { viewModel.setWebTextZoom(it.toInt()) }, valueRange = 50f..200f)
                }
            }
            item {
                SettingsCard {
                    Text("Tab Switcher View", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallPillChip("Card Grid", prefs.tabSwitcherStyle == TabSwitcherStyle.CARD_GRID) { viewModel.selectTabSwitcherStyle(TabSwitcherStyle.CARD_GRID) }
                        SmallPillChip("Minimal List", prefs.tabSwitcherStyle == TabSwitcherStyle.VERTICAL_LIST) { viewModel.selectTabSwitcherStyle(TabSwitcherStyle.VERTICAL_LIST) }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Toolbar Density", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ToolbarDensity.entries.forEach { d ->
                            SmallPillChip(d.label, prefs.toolbarDensity == d) { viewModel.selectToolbarDensity(d) }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Speed Dial Columns", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 4, 5).forEach { cols ->
                            SmallPillChip("$cols Columns", prefs.speedDialColumns == cols) { viewModel.setSpeedDialColumns(cols) }
                        }
                    }
                }
            }
            item {
                SettingsCard {
                    Text("Toolbar Position", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallPillChip("Bottom Dock", !prefs.toolbarAtTop) { viewModel.togglePref("toolbar_at_top", false) }
                        SmallPillChip("Top Bar", prefs.toolbarAtTop) { viewModel.togglePref("toolbar_at_top", true) }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Floating Pill Dock", "Sleek detached hovering glass capsule", prefs.floatingBottomDock) {
                        viewModel.togglePref("floating_bottom_dock", it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Ambient Theme Glow", "Subtle radial glow behind brand logo", prefs.spotlightGlowEnabled) {
                        viewModel.togglePref("spotlight_glow_enabled", it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Monochrome Minimal Icons", "Sleek neutral shortcut badges", prefs.monochromeEngineBadges) {
                        viewModel.togglePref("monochrome_engine_badges", it)
                    }
                }
            }
        }
    }
}

@Composable
fun BackupRestoreScreen(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    var password by remember { mutableStateOf("") }
    var importPayload by remember { mutableStateOf("") }

    FullPanelScaffold(title = "Backup & Restore", onClose = onDismiss) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsCard {
                Text("Optional AES-256 Encryption Password", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Leave empty for plain JSON") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { viewModel.generateBackupJson(password.ifBlank { null }) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
                ) { Text("Export Profile & Copy JSON") }
            }
            if (state.exportedBackupJson.isNotBlank()) {
                Text("Last export generated (${state.exportedBackupJson.length} chars, copied to clipboard).", style = MaterialTheme.typography.labelSmall, color = tokens.statusSafe)
            }
            SettingsCard {
                Text("Restore from JSON / Encrypted String", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = importPayload, onValueChange = { importPayload = it }, label = { Text("Paste backup payload here") }, modifier = Modifier.fillMaxWidth().height(120.dp))
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(onClick = { viewModel.restoreBackupJson(importPayload, password.ifBlank { null }) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Restore Profile")
                }
            }
        }
    }
}

@Composable
private fun SettingsNavCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val tokens = LocalAetherTokens.current
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = tokens.surface,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, tokens.hairlineBorder)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tokens.elevatedSurface), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = tokens.textTertiary)
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val tokens = LocalAetherTokens.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = tokens.surface,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, tokens.hairlineBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) { content() }
    }
}

@Composable
private fun SettingToggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val tokens = LocalAetherTokens.current
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SectionLabel(text: String) {
    val tokens = LocalAetherTokens.current
    Text(text, style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
}

@Composable
private fun ThemeSwatchTileContent(preset: ThemePreset, selected: Boolean) {
    val titleColor = if (preset.isLight) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val subColor = if (preset.isLight) Color(0xFF64748B) else Color(0xFF94A3B8)
    Column(
        modifier = Modifier.padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(preset.previewAccentHex), Color(preset.previewAccentEndHex))
                        )
                    )
            )
            if (selected) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = "Selected",
                    tint = Color(preset.previewAccentHex),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(
            text = preset.label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = titleColor
        )
        Text(
            text = if (preset.isLight) "Light" else "Dark",
            style = MaterialTheme.typography.labelSmall,
            color = subColor
        )
    }
}
