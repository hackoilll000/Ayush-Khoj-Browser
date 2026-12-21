package com.example.ui.browser

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.config.TabSwitcherStyle
import com.example.engine.BrowserTab
import com.example.engine.OmniboxIntelligence
import com.example.ui.theme.LocalAetherTokens

@Composable
fun TabSwitcherOverlay(
    state: BrowserUiState,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onToggleGhost: (Boolean) -> Unit,
    onSelectWorkspace: (Long) -> Unit,
    onUndoClose: () -> Unit,
    onToggleSplit: () -> Unit,
    onBurn: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val tokens = LocalAetherTokens.current
    val visibleTabs = state.visibleTabs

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
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: Normal vs Ghost switcher + Split + Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onToggleGhost(false) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (!state.isGhostModeView) tokens.primaryAccent else tokens.elevatedSurface
                    ) {
                        Text(
                            text = "Tabs (${state.tabs.count { !it.isGhost }})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (!state.isGhostModeView) tokens.onPrimaryAccent else tokens.textSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onToggleGhost(true) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (state.isGhostModeView) tokens.burnEmber else tokens.elevatedSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VisibilityOff,
                                contentDescription = null,
                                tint = if (state.isGhostModeView) Color.White else tokens.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Ghost",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (state.isGhostModeView) Color.White else tokens.textSecondary
                            )
                        }
                    }
                }

                Row {
                    IconButton(onClick = onToggleSplit) {
                        Icon(Icons.Outlined.Splitscreen, contentDescription = "Split Screen", tint = if (state.isSplitScreen) tokens.primaryAccent else tokens.textPrimary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close Tab Switcher", tint = tokens.textPrimary)
                    }
                }
            }

            // Workspaces Strip
            if (!state.isGhostModeView && state.workspaces.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.workspaces.forEach { ws ->
                        val active = ws.id == state.preferences.activeWorkspaceId
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectWorkspace(ws.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) tokens.elevatedSurface else Color.Transparent,
                            border = androidx.compose.foundation.BorderStroke(
                                0.5.dp,
                                if (active) tokens.primaryAccent else tokens.hairlineBorder
                            )
                        ) {
                            Text(
                                text = ws.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) tokens.textPrimary else tokens.textSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Tabs Grid, Carousel, or List
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (state.preferences.tabSwitcherStyle) {
                    TabSwitcherStyle.VERTICAL_LIST -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(visibleTabs, key = { it.id }) { tab ->
                                TabListRow(
                                    tab = tab,
                                    isActive = tab.id == state.activeTabId,
                                    onSelect = { onSelectTab(tab.id) },
                                    onClose = { onCloseTab(tab.id) },
                                    onTogglePin = { onTogglePin(tab.id) },
                                    onToggleMute = { onToggleMute(tab.id) },
                                    onDuplicate = { onDuplicate(tab.id) }
                                )
                            }
                        }
                    }
                    TabSwitcherStyle.HORIZONTAL_CAROUSEL -> {
                        LazyRow(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(visibleTabs, key = { it.id }) { tab ->
                                TabGridCard(
                                    tab = tab,
                                    isActive = tab.id == state.activeTabId,
                                    onSelect = { onSelectTab(tab.id) },
                                    onClose = { onCloseTab(tab.id) },
                                    onTogglePin = { onTogglePin(tab.id) },
                                    onToggleMute = { onToggleMute(tab.id) },
                                    onDuplicate = { onDuplicate(tab.id) },
                                    modifier = Modifier
                                        .width(264.dp)
                                        .fillMaxHeight(0.76f)
                                )
                            }
                        }
                    }
                    TabSwitcherStyle.BOTTOM_STRIP -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(visibleTabs, key = { it.id }) { tab ->
                                    TabGridCard(
                                        tab = tab,
                                        isActive = tab.id == state.activeTabId,
                                        onSelect = { onSelectTab(tab.id) },
                                        onClose = { onCloseTab(tab.id) },
                                        onTogglePin = { onTogglePin(tab.id) },
                                        onToggleMute = { onToggleMute(tab.id) },
                                        onDuplicate = { onDuplicate(tab.id) },
                                        modifier = Modifier
                                            .width(210.dp)
                                            .height(176.dp)
                                    )
                                }
                            }
                        }
                    }
                    TabSwitcherStyle.CARD_GRID -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(visibleTabs, key = { it.id }) { tab ->
                                TabGridCard(
                                    tab = tab,
                                    isActive = tab.id == state.activeTabId,
                                    onSelect = { onSelectTab(tab.id) },
                                    onClose = { onCloseTab(tab.id) },
                                    onTogglePin = { onTogglePin(tab.id) },
                                    onToggleMute = { onToggleMute(tab.id) },
                                    onDuplicate = { onDuplicate(tab.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(176.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Undo closed tab bar
            state.lastClosedTab?.let { closed ->
                Surface(
                    color = tokens.elevatedSurface,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Closed: ${closed.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onUndoClose) {
                            Icon(Icons.Outlined.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Undo")
                        }
                    }
                }
            }

            // Bottom action row: Burn + New Tab
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBurn, modifier = Modifier.testTag("tab_switcher_burn")) {
                    Icon(Icons.Outlined.LocalFireDepartment, contentDescription = "Burn All", tint = tokens.burnEmber)
                }
                Button(
                    onClick = onNewTab,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("new_tab_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.isGhostModeView) "New Ghost Tab" else "New Tab", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TabGridCard(
    tab: BrowserTab,
    isActive: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onDuplicate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAetherTokens.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(16.dp),
        color = tokens.surface,
        border = androidx.compose.foundation.BorderStroke(
            width = if (isActive) 1.5.dp else 0.5.dp,
            color = if (isActive) tokens.primaryAccent else tokens.hairlineBorder
        )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.elevatedSurface)
                    .padding(start = 10.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (tab.isHome) "New Tab" else tab.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close tab", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(tokens.background),
                contentAlignment = Alignment.Center
            ) {
                val bmp = tab.thumbnail
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = tab.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = if (tab.isHome) "AYUSH KHOJ" else OmniboxIntelligence.extractHost(tab.url).ifBlank { "WEB" }.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textTertiary,
                        maxLines = 1
                    )
                }
                if (tab.isSleeping) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                    ) {
                        Text("SLEEPING", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB4BCC8), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = onTogglePin) {
                    Icon(Icons.Outlined.PushPin, contentDescription = "Pin", tint = if (tab.isPinned) tokens.primaryAccent else tokens.textTertiary, modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = onToggleMute) {
                    Icon(if (tab.isMuted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Mute", tint = if (tab.isMuted) tokens.burnEmber else tokens.textTertiary, modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate", tint = tokens.textTertiary, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun TabListRow(
    tab: BrowserTab,
    isActive: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onDuplicate: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) tokens.elevatedSurface else tokens.surface,
        border = androidx.compose.foundation.BorderStroke(if (isActive) 1.dp else 0.5.dp, if (isActive) tokens.primaryAccent else tokens.hairlineBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(if (tab.isHome) "New Tab" else tab.title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (tab.isSleeping) "Sleeping · RAM saved" else (tab.url.ifBlank { "Home Command Center" }), style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onTogglePin) { Icon(Icons.Outlined.PushPin, contentDescription = "Pin", tint = if (tab.isPinned) tokens.primaryAccent else tokens.textTertiary, modifier = Modifier.size(16.dp)) }
            IconButton(onClick = onToggleMute) { Icon(if (tab.isMuted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Mute", tint = tokens.textTertiary, modifier = Modifier.size(16.dp)) }
            IconButton(onClick = onDuplicate) { Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate", tint = tokens.textTertiary, modifier = Modifier.size(16.dp)) }
            IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, contentDescription = "Close", tint = tokens.textSecondary, modifier = Modifier.size(18.dp)) }
        }
    }
}
