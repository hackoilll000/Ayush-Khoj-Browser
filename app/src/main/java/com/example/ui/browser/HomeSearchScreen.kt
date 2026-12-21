package com.example.ui.browser

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPasteGo
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.config.BackgroundStyle
import com.example.core.config.BrowserConfig
import com.example.core.config.DesignStylePreset
import com.example.core.config.UserProfileMode
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.SearchEngineEntity
import com.example.engine.OmniboxIntelligence
import com.example.ui.components.BrandEmblem
import com.example.ui.theme.LocalAetherTokens
import com.example.ui.theme.LuxuryPalettes
import java.io.File

/**
 * Ultra-refined obsidian-slate minimalist home screen for Ayush Khoj.
 * Supports dynamic Design Styles, custom wallpaper blur/dim, animated gradient backdrop,
 * cohesive search engine pill strip, uniform 4-column squircle shortcut grid with
 * long-press Pin/Edit/Remove/Multi-Select batch menu, and zero cluttered outer glows.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeSearchScreen(
    state: BrowserUiState,
    onOpenOmnibox: () -> Unit,
    onPasteAndGo: () -> Unit,
    onVoiceSearch: () -> Unit,
    onOpenQr: () -> Unit,
    onToggleAiSearch: () -> Unit,
    onToggleStealth: () -> Unit,
    onSelectSearchEngine: (SearchEngineEntity) -> Unit,
    onOpenAllEngines: () -> Unit,
    onOpenSpeedDial: (String) -> Unit,
    onAddShortcut: (String, String) -> Unit,
    onEditShortcut: (BookmarkEntity, String, String) -> Unit,
    onTogglePinShortcut: (BookmarkEntity) -> Unit,
    onDeleteShortcuts: (List<Long>) -> Unit,
    onOpenShield: () -> Unit,
    onSwitchMode: (isGhost: Boolean) -> Unit,
    onOpenWorkspaces: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDownloads: () -> Unit = {},
    onTapFeedback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalAetherTokens.current
    val haptics = LocalHapticFeedback.current
    val prefs = state.preferences
    val isSenior = prefs.userProfileMode == UserProfileMode.SENIOR
    val activeEngine = state.activeSearchEngine
    val activeWorkspace = state.workspaces.firstOrNull { it.id == prefs.activeWorkspaceId }
    val isGhost = state.isGhostModeView || state.activeTab?.isGhost == true

    var showAddDialog by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<BookmarkEntity?>(null) }
    var editTarget by remember { mutableStateOf<BookmarkEntity?>(null) }
    var isMultiSelect by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    fun tap() {
        if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onTapFeedback()
    }

    val modeAccent by animateColorAsState(
        targetValue = if (isGhost) tokens.burnEmber else tokens.primaryAccent,
        animationSpec = tween(if (tokens.reducedMotion) 0 else 220),
        label = "mode_accent"
    )

    val accentBrush = remember(modeAccent, tokens.secondaryAccent, tokens.dynamicGradientEnabled, isGhost) {
        when {
            isGhost -> Brush.linearGradient(listOf(Color(0xFFEA580C), Color(0xFFF59E0B)))
            tokens.dynamicGradientEnabled -> Brush.linearGradient(listOf(modeAccent, tokens.secondaryAccent))
            else -> Brush.linearGradient(listOf(modeAccent, modeAccent))
        }
    }

    val infinite = rememberInfiniteTransition(label = "obsidian_ambient")
    val meshShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mesh_shift"
    )

    val omniboxInteraction = remember { MutableInteractionSource() }
    val omniboxPressed by omniboxInteraction.collectIsPressedAsState()
    val omniboxScale by animateFloatAsState(
        targetValue = if (omniboxPressed && !tokens.reducedMotion) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "omnibox_scale"
    )

    val squircleRadius = when (tokens.designStyle) {
        DesignStylePreset.CYBERPUNK_TERMINAL -> 0.dp
        DesignStylePreset.NEOBRUTALISM -> 8.dp
        else -> 18.dp
    }
    val omniboxShape = RoundedCornerShape(
        if (tokens.designStyle == DesignStylePreset.CYBERPUNK_TERMINAL) 0.dp else 28.dp
    )
    val sortedShortcuts = remember(state.speedDial) {
        state.speedDial.sortedWith(compareBy<BookmarkEntity> { if (it.sortOrder < 0) 0 else 1 }.thenBy { it.sortOrder }.thenBy { it.id })
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (isGhost) {
                    Brush.verticalGradient(listOf(Color(0xFF0A080C), Color(0xFF130D11)))
                } else {
                    Brush.verticalGradient(listOf(tokens.background, tokens.backgroundBottom))
                }
            )
    ) {
        // Optional user custom wallpaper image with live Blur & Dim controls
        if (!isGhost && prefs.backgroundStyle == BackgroundStyle.CUSTOM_IMAGE && !prefs.customWallpaperUri.isNullOrBlank()) {
            val model: Any = remember(prefs.customWallpaperUri) {
                val path = prefs.customWallpaperUri!!
                if (path.startsWith("/")) File(path) else path
            }
            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && prefs.wallpaperBlur > 0.5f) {
                Modifier.blur(prefs.wallpaperBlur.dp)
            } else {
                Modifier
            }
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(blurModifier)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.background.copy(alpha = prefs.wallpaperDim.coerceIn(0f, 0.88f)))
            )
        } else if (!isGhost && prefs.spotlightGlowEnabled) {
            // Subtle diffuse radial slate aura behind the geometric emblem (~25% opacity)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val shift = if (prefs.backgroundStyle == BackgroundStyle.OBSIDIAN_MESH && !tokens.reducedMotion) {
                            (meshShift - 0.5f) * size.width * 0.14f
                        } else {
                            0f
                        }
                        val auraColor = if (tokens.isLight) {
                            tokens.primaryAccent.copy(alpha = 0.09f)
                        } else {
                            Color(0xFF1E293B).copy(alpha = 0.34f)
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(auraColor, Color.Transparent),
                                center = Offset(size.width * 0.5f + shift, size.height * 0.25f),
                                radius = size.maxDimension * 0.38f
                            ),
                            radius = size.maxDimension * 0.38f,
                            center = Offset(size.width * 0.5f + shift, size.height * 0.25f)
                        )
                    }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Low-profile top status & mode bar (30dp visual height micro-pills)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MicroStatusPill(
                    label = "Normal",
                    icon = Icons.Outlined.VerifiedUser,
                    active = !isGhost,
                    activeColor = tokens.primaryAccent,
                    onClick = { onSwitchMode(false) },
                    testTag = "home_normal_mode_button"
                )
                MicroStatusPill(
                    label = "Ghost",
                    icon = Icons.Outlined.VisibilityOff,
                    active = isGhost,
                    activeColor = tokens.burnEmber,
                    onClick = { onSwitchMode(true) },
                    testTag = "home_ghost_mode_button"
                )
            }

            if (tokens.designStyle != DesignStylePreset.MINIMAL_ZEN) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MicroStatusPill(
                        label = if (isGhost) "Zero Trace" else (activeWorkspace?.name ?: "General"),
                        icon = if (isGhost) Icons.Outlined.VisibilityOff else Icons.Outlined.Explore,
                        active = isGhost,
                        activeColor = if (isGhost) tokens.burnEmber else tokens.textSecondary,
                        onClick = { tap(); onOpenWorkspaces() },
                        testTag = "home_workspace_pill"
                    )
                    MicroStatusPill(
                        label = if (prefs.stealthOnionModeEnabled) "Stealth ON" else "Stealth",
                        icon = Icons.Outlined.VpnKey,
                        active = prefs.stealthOnionModeEnabled,
                        activeColor = modeAccent,
                        onClick = onToggleStealth,
                        testTag = "home_stealth_toggle"
                    )
                    MicroStatusPill(
                        label = "${prefs.totalAdsBlocked + prefs.totalTrackersKilled}",
                        icon = Icons.Outlined.Shield,
                        active = false,
                        activeColor = tokens.statusSafe,
                        tintOverride = tokens.statusSafe,
                        onClick = { tap(); onOpenShield() },
                        testTag = "home_shield_pill"
                    )
                    if (prefs.forceHardwareLockdownEnabled) {
                        MicroStatusPill(
                            label = "Cam/Mic OFF",
                            icon = Icons.Outlined.Lock,
                            active = true,
                            activeColor = tokens.statusSafe,
                            onClick = { tap(); onOpenShield() },
                            testTag = "home_hardware_lock_pill"
                        )
                    }
                    if (prefs.aiContentFilterBetaEnabled) {
                        MicroStatusPill(
                            label = "AI Filter",
                            icon = Icons.Outlined.FilterAlt,
                            active = true,
                            activeColor = tokens.primaryAccent,
                            onClick = { tap(); onOpenShield() },
                            testTag = "home_ai_filter_pill"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Clean vector-sharp hexagonal "A" magnifying-glass monogram
            BrandEmblem(size = 76.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isGhost) "Ghost Mode" else BrowserConfig.APP_DISPLAY_NAME,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isSenior) 32.sp else 28.sp,
                    letterSpacing = (-0.5).sp
                ),
                color = if (isGhost) Color(0xFFFFF7ED) else tokens.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isGhost) {
                    "Zero history · Zero cookies · ID: खोज यूजर"
                } else if (prefs.forceHardwareLockdownEnabled) {
                    "Cam/Mic/Loc Force Stopped · ID: खोज यूजर"
                } else {
                    "Search faster · Logins stay connected across engines"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (isGhost) tokens.burnEmber.copy(alpha = 0.88f) else tokens.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Hero Floating 54dp Frosted Pill Omnibox
            Box(modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth().scale(omniboxScale)) {
                if (tokens.hardShadowOffsetDp > 0f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = tokens.hardShadowOffsetDp.dp, y = tokens.hardShadowOffsetDp.dp)
                            .clip(omniboxShape)
                            .background(if (tokens.isLight) Color(0xFF0B0E14) else modeAccent.copy(alpha = 0.6f))
                    )
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(omniboxShape)
                        .clickable(
                            interactionSource = omniboxInteraction,
                            indication = androidx.compose.material3.ripple(color = modeAccent.copy(alpha = 0.2f)),
                            onClick = { tap(); onOpenOmnibox() }
                        )
                        .testTag("center_search_bar"),
                    shape = omniboxShape,
                    color = if (isGhost) Color(0xFF171216) else tokens.glassSurface,
                    border = if (tokens.borderWidthDp > 0f) {
                        BorderStroke(
                            width = if (prefs.aiSearchMode) 1.2.dp else tokens.borderWidthDp.dp,
                            color = if (prefs.aiSearchMode || isGhost) modeAccent.copy(alpha = 0.65f) else tokens.hairlineBorder
                        )
                    } else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isSenior) 64.dp else 54.dp)
                            .padding(start = 8.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Engine badge left
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(tokens.elevatedSurface)
                                .border(0.6.dp, tokens.hairlineBorder, CircleShape)
                                .clickable { tap(); onOpenAllEngines() }
                                .testTag("search_engine_selector_pill"),
                            contentAlignment = Alignment.Center
                        ) {
                            val engineDomain = remember(activeEngine.searchUrlTemplate) {
                                OmniboxIntelligence.extractHost(activeEngine.searchUrlTemplate)
                            }
                            if (engineDomain.isNotBlank()) {
                                AsyncImage(
                                    model = "https://www.google.com/s2/favicons?domain=$engineDomain&sz=128",
                                    contentDescription = activeEngine.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(20.dp).clip(CircleShape)
                                )
                            } else {
                                Text(activeEngine.name.take(1).uppercase(), style = MaterialTheme.typography.labelMedium, color = modeAccent)
                            }
                        }

                        Text(
                            text = when {
                                isGhost -> "Search privately…"
                                prefs.aiSearchMode -> "Ask AI search anything…"
                                else -> "Search ${activeEngine.name} or type URL"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(onClick = { tap(); onToggleAiSearch() }, modifier = Modifier.testTag("home_ai_toggle")) {
                            Icon(
                                imageVector = Icons.Outlined.Bolt,
                                contentDescription = "Toggle AI Search",
                                tint = if (prefs.aiSearchMode) modeAccent else tokens.textTertiary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        IconButton(onClick = { tap(); onVoiceSearch() }, modifier = Modifier.testTag("home_voice_search")) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = "Voice Search",
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accentBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = tokens.onPrimaryAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Lightweight ghost action pills directly below the omnibox
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GhostActionPill("Paste & Go", Icons.Outlined.ContentPasteGo, { tap(); onPasteAndGo() }, "home_paste_go_button")
                GhostActionPill("Downloads", Icons.Outlined.Download, { tap(); onOpenDownloads() }, "home_downloads_button")
                GhostActionPill("QR Share", Icons.Outlined.QrCode2, { tap(); onOpenQr() }, "home_qr_button")
            }

            // Cohesive horizontally scrollable segmented Search Engine Pill Strip
            if (prefs.showQuickSwitchEngineBar && state.searchEngines.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                LazyRow(
                    modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.searchEngines.take(10), key = { it.id }) { engine ->
                        val selected = engine.id == activeEngine.id
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { tap(); onSelectSearchEngine(engine) }
                                .testTag("engine_strip_${engine.id}"),
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) modeAccent.copy(alpha = 0.16f) else tokens.surface.copy(alpha = 0.65f),
                            border = BorderStroke(
                                width = if (selected) 1.dp else 0.7.dp,
                                color = if (selected) modeAccent.copy(alpha = 0.65f) else tokens.hairlineBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (selected) {
                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(modeAccent))
                                }
                                Text(
                                    text = engine.name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) tokens.textPrimary else tokens.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Honest Zero-Trace Ghost info card
            AnimatedVisibility(visible = isGhost, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(top = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1A1112),
                    border = BorderStroke(0.8.dp, tokens.burnEmber.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Zero-Trace Ghost Protection Active", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.burnEmber)
                        Text(
                            "Blocks JS cookies, localStorage, indexedDB, beacons, WebRTC, GPS & screenshots. History is never saved. For IP anonymity, enable Stealth with a local SOCKS5 proxy.",
                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                            color = Color(0xFFE7D6C8)
                        )
                    }
                }
            }

            // Multi-select batch action bar for shortcuts
            AnimatedVisibility(visible = isMultiSelect && !isGhost) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.elevatedSurface,
                    border = BorderStroke(1.dp, tokens.primaryAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(top = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${selectedIds.size} selected", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    if (selectedIds.isNotEmpty()) {
                                        onDeleteShortcuts(selectedIds.toList())
                                        selectedIds = emptySet()
                                        isMultiSelect = false
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = null, tint = tokens.statusBlocked, modifier = Modifier.size(16.dp))
                                Text(" Remove", color = tokens.statusBlocked)
                            }
                            IconButton(onClick = { isMultiSelect = false; selectedIds = emptySet() }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Done", tint = tokens.textSecondary)
                            }
                        }
                    }
                }
            }

            // Uniform 4-column Squircle Shortcut Grid (56x56dp, 18dp radius, #171E2C fill, long-press menu)
            if (!isGhost) {
                Spacer(modifier = Modifier.height(22.dp))
                val cols = prefs.speedDialColumns.coerceIn(3, 5)
                val tiles: List<BookmarkEntity?> = sortedShortcuts + listOf(null)
                Column(
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    tiles.chunked(cols).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            row.forEach { bm ->
                                if (bm != null) {
                                    val selected = bm.id in selectedIds
                                    SquircleShortcutItem(
                                        bookmark = bm,
                                        monochrome = prefs.monochromeEngineBadges,
                                        tileShape = RoundedCornerShape(squircleRadius),
                                        isMultiSelect = isMultiSelect,
                                        isSelected = selected,
                                        onClick = {
                                            tap()
                                            if (isMultiSelect) {
                                                selectedIds = if (selected) selectedIds - bm.id else selectedIds + bm.id
                                            } else {
                                                onOpenSpeedDial(bm.url)
                                            }
                                        },
                                        onLongClick = {
                                            if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            actionTarget = bm
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    AddShortcutSquircle(
                                        tileShape = RoundedCornerShape(squircleRadius),
                                        onClick = { tap(); showAddDialog = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            repeat(cols - row.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = "Built by ${BrowserConfig.AUTHOR_NAME} · ${BrowserConfig.AUTHOR_GRADE}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = tokens.textTertiary,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { tap(); onOpenAbout() }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("home_creator_signature")
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }

    actionTarget?.let { bm ->
        ShortcutActionDialog(
            bookmark = bm,
            onDismiss = { actionTarget = null },
            onTogglePin = { onTogglePinShortcut(bm) },
            onEdit = { editTarget = bm },
            onRemove = { onDeleteShortcuts(listOf(bm.id)) },
            onAddNew = { showAddDialog = true },
            onEnterMultiSelect = {
                isMultiSelect = true
                selectedIds = setOf(bm.id)
            }
        )
    }

    if (showAddDialog) {
        ShortcutEditorDialog(
            dialogTitle = "Add Shortcut",
            confirmLabel = "Add",
            initialTitle = "",
            initialUrl = "",
            onSave = onAddShortcut,
            onDismiss = { showAddDialog = false }
        )
    }

    editTarget?.let { bm ->
        ShortcutEditorDialog(
            dialogTitle = "Edit Shortcut",
            confirmLabel = "Save",
            initialTitle = bm.title,
            initialUrl = bm.url,
            onSave = { title, url -> onEditShortcut(bm, title, url) },
            onDismiss = { editTarget = null }
        )
    }
}

@Composable
private fun MicroStatusPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String,
    tintOverride: Color? = null
) {
    val tokens = LocalAetherTokens.current
    val fg = tintOverride ?: if (active) activeColor else tokens.textSecondary
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(999.dp),
        color = if (active) activeColor.copy(alpha = 0.16f) else tokens.surface.copy(alpha = 0.70f),
        border = BorderStroke(0.8.dp, if (active) activeColor.copy(alpha = 0.55f) else tokens.hairlineBorder)
    ) {
        Row(
            modifier = Modifier.height(30.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium),
                color = if (active && !tokens.isLight) Color(0xFFF8FAFC) else fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GhostActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = LocalAetherTokens.current
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(999.dp),
        color = tokens.surface.copy(alpha = 0.42f),
        border = BorderStroke(0.7.dp, tokens.hairlineBorder)
    ) {
        Row(
            modifier = Modifier.height(30.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tokens.textSecondary, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SquircleShortcutItem(
    bookmark: BookmarkEntity,
    monochrome: Boolean,
    tileShape: RoundedCornerShape,
    isMultiSelect: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAetherTokens.current
    val isPinned = bookmark.sortOrder < 0
    val accent = if (monochrome) tokens.textSecondary else LuxuryPalettes.parseHex(bookmark.iconColorHex, tokens.primaryAccent)
    val host = remember(bookmark.url) { OmniboxIntelligence.extractHost(bookmark.url) }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 2.dp, horizontal = 2.dp)
            .testTag("speed_dial_${bookmark.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = tileShape,
                color = if (tokens.isLight) Color.White else tokens.surface,
                border = BorderStroke(
                    width = if (isSelected) 1.8.dp else tokens.borderWidthDp.coerceAtLeast(0.8f).dp,
                    color = if (isSelected) tokens.primaryAccent else tokens.hairlineBorder
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = bookmark.title.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = accent
                    )
                    if (host.isNotBlank()) {
                        AsyncImage(
                            model = "https://www.google.com/s2/favicons?domain=$host&sz=128",
                            contentDescription = bookmark.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(26.dp).clip(RoundedCornerShape(6.dp))
                        )
                    }
                }
            }
            if (isMultiSelect) {
                Icon(
                    imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (isSelected) "Selected" else "Not selected",
                    tint = if (isSelected) tokens.primaryAccent else tokens.textTertiary,
                    modifier = Modifier.size(18.dp).background(tokens.surface, CircleShape)
                )
            } else if (isPinned) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(tokens.primaryAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.PushPin, contentDescription = "Pinned", tint = tokens.onPrimaryAccent, modifier = Modifier.size(10.dp))
                }
            }
        }
        Text(
            text = bookmark.title,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp),
            color = if (tokens.isLight) tokens.textPrimary else Color(0xFFCBD5E1),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AddShortcutSquircle(
    tileShape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAetherTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp, horizontal = 2.dp)
            .testTag("home_add_shortcut"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = tileShape,
            color = tokens.surface.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, tokens.hairlineBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Add, contentDescription = "Add Shortcut", tint = tokens.primaryAccent, modifier = Modifier.size(22.dp))
            }
        }
        Text(
            text = "Add",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = tokens.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
