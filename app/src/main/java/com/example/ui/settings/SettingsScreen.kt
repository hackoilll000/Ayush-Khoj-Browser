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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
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
import com.example.core.config.NetworkProfileMode
import com.example.core.config.PerformanceProfileMode
import com.example.core.config.SoundPack
import com.example.core.config.TabSwitcherStyle
import com.example.core.config.ThemePreset
import com.example.core.config.ToolbarDensity
import com.example.core.config.UserAgentPreset
import com.example.core.config.WebsiteLockPolicy
import com.example.core.preferences.PrefKeys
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
                    subtitle = "${prefs.homeUiStyle.label} · ${prefs.themePreset.label} · ${prefs.fontPreset.label}",
                    onClick = { viewModel.setOverlay(BrowserOverlay.CUSTOMIZATION) }
                )
            }
            item {
                SettingsNavCard(
                    icon = Icons.Outlined.Replay,
                    title = "Reset Appearance to Default",
                    subtitle = "Restore Obsidian Pro palette, Clean Discovery layout & stock typography",
                    onClick = { viewModel.resetAppearanceToDefaults() }
                )
            }
            item {
                SettingsNavCard(
                    icon = Icons.Outlined.Bolt,
                    title = "Performance, Network & Gaming Center",
                    subtitle = "${prefs.performanceProfileMode.label} · ${prefs.networkProfileMode.label}${if (prefs.gamingModeEnabled) " · Gaming ON" else ""}",
                    onClick = { viewModel.setOverlay(BrowserOverlay.PERFORMANCE_CENTER) }
                )
            }
            item {
                SettingsNavCard(
                    icon = Icons.Outlined.GppGood,
                    title = "18+ Content Protection",
                    subtitle = when {
                        prefs.userProfileMode.isMinorLocked -> "Locked ON (Minor Mode) · Blocked: ${prefs.totalAdultBlocksCount}"
                        prefs.adultContentProtectionEnabled -> "Active · Blocked: ${prefs.totalAdultBlocksCount}"
                        else -> "Optional · Currently OFF"
                    },
                    onClick = { viewModel.setOverlay(BrowserOverlay.ADULT_PROTECTION) }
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.togglePref(PrefKeys.AI_FILTER_BETA, !prefs.aiContentFilterBetaEnabled) }
                            .padding(vertical = 4.dp),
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
                            onCheckedChange = { viewModel.togglePref(PrefKeys.AI_FILTER_BETA, it) }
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
                    ) { viewModel.togglePref(PrefKeys.SOUND_EFFECTS, it) }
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
                    ) { viewModel.togglePref(PrefKeys.HAPTICS, it) }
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
                        viewModel.togglePref(PrefKeys.SEARCH_SUGGESTIONS, it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Swipe Address Bar to Switch Tabs", "Slide horizontally across URL bar", prefs.addressBarSwipeTabs) {
                        viewModel.togglePref(PrefKeys.ADDRESS_SWIPE_TABS, it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Auto-Hide Toolbars on Scroll", "Immersive full-screen reading", prefs.autoHideToolbarsOnScroll) {
                        viewModel.togglePref(PrefKeys.AUTO_HIDE_TOOLBARS, it)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { viewModel.clearAllSearchHistory() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear Search Bar History (${prefs.searchHistory.size})")
                    }
                }
            }

            item { SectionLabel("HARDWARE LOCKDOWN, STEALTH & SESSIONS") }
            item {
                SettingsCard {
                    SettingToggle(
                        "Force Stop Camera, Mic & Location",
                        "Zero device/GPS leaks · Websites see masked ID: खोज यूजर (खोज)",
                        prefs.forceHardwareLockdownEnabled
                    ) { viewModel.togglePref(PrefKeys.FORCE_HARDWARE_LOCKDOWN, it) }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.toggleStealthOnionMode() }
                            .padding(vertical = 8.dp),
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
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle(
                        "Unified Login Across Search Engines",
                        "Stay signed in to YouTube, Google, GitHub, etc. when switching between search engines",
                        prefs.keepUnifiedSessionsEnabled
                    ) { viewModel.togglePref(PrefKeys.UNIFIED_SESSIONS, it) }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle(
                        "Smart OAuth 2.0 SSO Cookies",
                        "Allows Google/Microsoft Sign-In redirects across websites without re-login",
                        prefs.smartOAuthCookiesEnabled
                    ) { viewModel.togglePref(PrefKeys.SMART_OAUTH_COOKIES, it) }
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

            item { SectionLabel("PERFORMANCE, NETWORK & GAMING") }
            item {
                SettingsCard {
                    Text("Performance Profile", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PerformanceProfileMode.entries.forEach { prof ->
                            SmallPillChip(prof.label, prefs.performanceProfileMode == prof) { viewModel.selectPerformanceProfile(prof) }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Network Profile", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NetworkProfileMode.entries.forEach { np ->
                            SmallPillChip(np.label, prefs.networkProfileMode == np) { viewModel.selectNetworkProfile(np) }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Gaming Engine Mode", "Prioritizes active game tab & WebGL audio", prefs.gamingModeEnabled) {
                        viewModel.toggleGamingMode()
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("DNS TTL Cache", "Cache DoH/DNS lookups in memory", prefs.dnsCacheEnabled) {
                        viewModel.togglePref(PrefKeys.DNS_CACHE_ENABLED, it)
                    }
                }
            }

            item { SectionLabel("WEBSITE LOCK & POPUP PROTECTION") }
            item {
                SettingsCard {
                    Text("Default Website Lock Policy", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WebsiteLockPolicy.entries.forEach { pol ->
                            SmallPillChip(pol.label, prefs.websiteLockDefaultPolicy == pol) { viewModel.updateWebsiteLockPolicyOnActiveTab(pol) }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Block Unwanted Popups", "Stop unsolicited new windows & clickunders", prefs.blockUnwantedPopups) {
                        viewModel.togglePref(PrefKeys.BLOCK_POPUPS, it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Block Suspicious Redirects", "Intercept automatic cross-site ad redirects", prefs.blockSuspiciousRedirects) {
                        viewModel.togglePref(PrefKeys.BLOCK_REDIRECTS, it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Ask Before External Navigation", "Prompt before opening another domain in a new window", prefs.askBeforeExternalNavigation) {
                        viewModel.togglePref(PrefKeys.ASK_EXTERNAL_NAV, it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Phishing & Scam Protection", "Warn & block deceptive homograph/scam hosts", prefs.phishingProtectionEnabled) {
                        viewModel.togglePref(PrefKeys.PHISHING_PROTECTION, it)
                    }
                }
            }

            item { SectionLabel("USER PROFILE MODE") }
            item {
                SettingsCard {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Active Mode: ${prefs.userProfileMode.label}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                        Text(
                            text = when {
                                prefs.userProfileMode.isMinorLocked -> "18+ Protection is locked ON for child safety."
                                prefs.userProfileMode.isSeniorLike -> "Large readable UI fonts and 130% web zoom enabled."
                                prefs.userProfileMode == com.example.core.config.UserProfileMode.ADULT -> "Adult browsing mode — 18+ Protection is optional."
                                else -> "Default mode — full customization, no restrictions, 18+ filter OFF by default."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            com.example.core.config.UserProfileMode.selectableModes.forEach { mode ->
                                val selected = mode == prefs.userProfileMode ||
                                    (mode == com.example.core.config.UserProfileMode.SENIOR && prefs.userProfileMode.isSeniorLike) ||
                                    (mode == com.example.core.config.UserProfileMode.MINOR && prefs.userProfileMode.isMinorLocked)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { viewModel.selectUserProfileMode(mode, showToast = true) }
                                        .testTag("settings_profile_${mode.id}"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) tokens.primaryAccent else tokens.elevatedSurface,
                                    border = BorderStroke(0.7.dp, if (selected) tokens.primaryAccent else tokens.hairlineBorder)
                                ) {
                                    Box(
                                        modifier = Modifier.heightIn(min = 48.dp).padding(vertical = 10.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = when (mode) {
                                                com.example.core.config.UserProfileMode.MINOR -> "Minor"
                                                com.example.core.config.UserProfileMode.SENIOR -> "Old"
                                                else -> mode.label
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) tokens.onPrimaryAccent else tokens.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { SectionLabel("18+ CONTENT PROTECTION") }
            item {
                val isMinorLocked = prefs.userProfileMode.isMinorLocked
                SettingsCard {
                    SettingToggle(
                        title = if (isMinorLocked) "18+ Content Filter (Locked ON)" else "18+ Content Filter (Optional)",
                        subtitle = if (isMinorLocked) "Locked by Minor Mode — cannot be turned off" else "Block explicit adult websites & media sources",
                        checked = prefs.adultContentProtectionEnabled
                    ) { viewModel.toggleAdultProtection(it) }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle(
                        title = if (isMinorLocked) "SafeSearch & Restricted Mode (Locked ON)" else "Enforce SafeSearch & Restricted Mode",
                        subtitle = if (isMinorLocked) "Locked ON by Minor Mode" else "Keep search results & supported platforms safe",
                        checked = prefs.adultSafeSearchEnabled
                    ) { viewModel.togglePref(PrefKeys.ADULT_SAFESEARCH, it) }
                }
            }

            item { SectionLabel("UNIVERSAL MEDIA & PRIVATE STORAGE") }
            item {
                SettingsCard {
                    SettingToggle("Long-Press Media Context Menu", "Detect images, GIFs & videos on long press", prefs.mediaLongPressMenuEnabled) {
                        viewModel.togglePref(PrefKeys.MEDIA_LONG_PRESS, it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Image & GIF Downloads", "Show download option for images and GIFs", prefs.mediaImageDownloadEnabled) {
                        viewModel.togglePref(PrefKeys.MEDIA_IMAGE_DL, it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Video Downloads (Direct Streams)", "Allow downloading accessible MP4/WebM sources", prefs.mediaVideoDownloadEnabled) {
                        viewModel.togglePref(PrefKeys.MEDIA_VIDEO_DL, it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Show Media Preview & Metadata", "Display resolution & file size in context menu", prefs.mediaShowPreview) {
                        viewModel.togglePref(PrefKeys.MEDIA_SHOW_PREVIEW, it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Download Completion Notifications", "Notify when private download finishes", prefs.mediaDownloadNotifications) {
                        viewModel.togglePref(PrefKeys.MEDIA_NOTIFICATIONS, it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Private In-App Storage Only", "Save files inside private vault unless exported", prefs.privateStorageDefaultOnly) {
                        viewModel.togglePref(PrefKeys.PRIVATE_STORAGE_ONLY, it)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(onClick = { viewModel.clearDownloadCache() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Clear Download Cache (${com.example.ui.panels.formatFileSize(state.downloadCacheBytes)})")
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
                        viewModel.togglePref(PrefKeys.ULTRA_DATA_SAVER, it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Background Media Playback", "Continue audio when minimized", prefs.backgroundMediaPlayback) {
                        viewModel.togglePref(PrefKeys.BG_MEDIA, it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Fast DNS Prefetching", "Pre-resolve popular domains for faster loads", prefs.fastDnsPrefetchEnabled) {
                        viewModel.togglePref(PrefKeys.FAST_DNS_PREFETCH, it)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                    SettingToggle("Burn History on Session Burn", "Also erase history when tapping Burn", prefs.burnHistory) {
                        viewModel.togglePref(PrefKeys.BURN_HISTORY, it)
                    }
                }
            }

            item { SectionLabel("IN-APP UPDATES (GITHUB RELEASES)") }
            item {
                SettingsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SystemUpdate,
                            contentDescription = "Software Update",
                            tint = tokens.primaryAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Ayush Khoj v${com.example.BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary
                            )
                            Text(
                                state.otaStatusNote ?: "Repo: ${BrowserConfig.GITHUB_OWNER}/${BrowserConfig.REPO_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.checkForUpdates(manual = true) },
                        enabled = !state.otaCheckInProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_updates_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.primaryAccent,
                            contentColor = tokens.onPrimaryAccent
                        )
                    ) {
                        Text(if (state.otaCheckInProgress) "Checking GitHub Releases…" else "Check for Updates")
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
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
