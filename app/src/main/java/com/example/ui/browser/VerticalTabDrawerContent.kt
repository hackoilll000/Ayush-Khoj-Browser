package com.example.ui.browser

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAetherTokens

/**
 * Sleek slide-in Vertical Tab Drawer / Sidebar enabled in Layout Modes.
 */
@Composable
fun VerticalTabDrawerContent(
    state: BrowserUiState,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onOpenFullSwitcher: () -> Unit,
    onOpenArcade: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    ModalDrawerSheet(
        modifier = Modifier.width(292.dp),
        drawerContainerColor = tokens.surface,
        drawerContentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tabs (${state.visibleTabs.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close drawer", tint = tokens.textSecondary)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onNewTab(false); onDismiss() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Tab", maxLines = 1)
                }
                Surface(
                    onClick = { onNewTab(true); onDismiss() },
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.elevatedSurface,
                    border = BorderStroke(0.8.dp, tokens.burnEmber.copy(alpha = 0.5f)),
                    modifier = Modifier.height(40.dp)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.VisibilityOff, contentDescription = "Ghost Tab", tint = tokens.burnEmber, modifier = Modifier.size(16.dp))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.visibleTabs, key = { it.id }) { tab ->
                    val isActive = tab.id == state.activeTabId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTab(tab.id); onDismiss() },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isActive) tokens.primaryAccent.copy(alpha = 0.14f) else tokens.elevatedSurface,
                        border = BorderStroke(
                            width = if (isActive) 1.dp else 0.5.dp,
                            color = if (isActive) tokens.primaryAccent.copy(alpha = 0.6f) else tokens.hairlineBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (tab.isPinned) {
                                Icon(Icons.Outlined.PushPin, contentDescription = "Pinned", tint = tokens.primaryAccent, modifier = Modifier.size(14.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (tab.isHome) "New Tab" else tab.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal),
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (tab.isHome) "Home" else tab.url,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onCloseTab(tab.id) }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close tab", tint = tokens.textTertiary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Surface(
                onClick = { onDismiss(); onOpenFullSwitcher() },
                shape = RoundedCornerShape(12.dp),
                color = tokens.elevatedSurface,
                border = BorderStroke(0.6.dp, tokens.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.GridView, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(18.dp))
                    Text("Workspaces & Full Tab Grid", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                }
            }

            Surface(
                onClick = { onOpenArcade(); onDismiss() },
                shape = RoundedCornerShape(12.dp),
                color = tokens.elevatedSurface,
                border = BorderStroke(0.6.dp, tokens.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.SportsEsports, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(18.dp))
                    Text("Offline Games Arcade", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                }
            }
        }
    }
}
