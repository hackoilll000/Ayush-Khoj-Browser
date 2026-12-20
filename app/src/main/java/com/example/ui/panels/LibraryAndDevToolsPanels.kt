package com.example.ui.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.config.DownloadCategory
import com.example.ui.browser.BrowserUiState
import com.example.ui.browser.BrowserViewModel
import com.example.ui.theme.LocalAetherTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BookmarksPanel(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    var search by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var showHtml by remember { mutableStateOf(false) }
    var addTitle by remember { mutableStateOf("") }
    var addUrl by remember { mutableStateOf("https://") }
    var htmlBuffer by remember { mutableStateOf("") }

    val filtered = remember(state.bookmarks, search) {
        if (search.isBlank()) state.bookmarks
        else state.bookmarks.filter { it.title.contains(search, true) || it.url.contains(search, true) }
    }

    FullPanelScaffold(
        title = "Bookmarks (${state.bookmarks.size})",
        onClose = onDismiss,
        trailingAction = {
            Row {
                SmallPillChip("HTML", selected = showHtml, onClick = {
                    showHtml = !showHtml
                    if (showHtml) htmlBuffer = viewModel.exportBookmarksHtml()
                })
                IconButton(onClick = { showAdd = !showAdd }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add Bookmark", tint = tokens.textPrimary)
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            if (showHtml) {
                Surface(shape = RoundedCornerShape(14.dp), color = tokens.elevatedSurface, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Netscape HTML Import / Export", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        OutlinedTextField(value = htmlBuffer, onValueChange = { htmlBuffer = it }, modifier = Modifier.fillMaxWidth().height(120.dp))
                        Button(onClick = { viewModel.importBookmarksHtml(htmlBuffer); showHtml = false }, modifier = Modifier.fillMaxWidth()) {
                            Text("Import Bookmarks")
                        }
                    }
                }
            }
            if (showAdd) {
                Surface(shape = RoundedCornerShape(14.dp), color = tokens.elevatedSurface, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = addTitle, onValueChange = { addTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = addUrl, onValueChange = { addUrl = it }, label = { Text("URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = { viewModel.addBookmark(addTitle, addUrl, false); addTitle = ""; addUrl = "https://"; showAdd = false },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Save Bookmark") }
                    }
                }
            }
            OutlinedTextField(value = search, onValueChange = { search = it }, placeholder = { Text("Search bookmarks…") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(filtered, key = { it.id }) { bm ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                            if (bm.url.isNotBlank()) viewModel.navigateToUrl(bm.url)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.surface,
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, tokens.hairlineBorder)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bm.title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(bm.url, style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { viewModel.toggleBookmarkSpeedDial(bm) }) {
                                Icon(if (bm.isSpeedDial) Icons.Outlined.Star else Icons.Outlined.StarBorder, contentDescription = "Speed Dial", tint = if (bm.isSpeedDial) tokens.primaryAccent else tokens.textTertiary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { viewModel.deleteBookmark(bm.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = tokens.statusBlocked, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryPanel(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    var query by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }
    val items = remember(state.history, query) {
        if (query.isBlank()) state.history
        else state.history.filter { it.title.contains(query, true) || it.url.contains(query, true) }
    }

    FullPanelScaffold(title = "History (${state.history.size})", onClose = onDismiss) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallPillChip("Clear 15m", false) { viewModel.deleteHistorySince(15) }
                SmallPillChip("Clear 1h", false) { viewModel.deleteHistorySince(60) }
                SmallPillChip("Clear Today", false) { viewModel.deleteHistorySince(24 * 60) }
                SmallPillChip("Clear All", false) { viewModel.clearAllHistory() }
            }
            OutlinedTextField(value = query, onValueChange = { query = it }, placeholder = { Text("Search history…") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(items, key = { it.id }) { h ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { viewModel.navigateToUrl(h.url) },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.surface,
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, tokens.hairlineBorder)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(h.title, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${h.domain} · ${fmt.format(Date(h.visitedAt))}", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary, maxLines = 1)
                            }
                            IconButton(onClick = { viewModel.deleteHistoryItem(h.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Remove", tint = tokens.textTertiary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadsPanel(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    var category by remember { mutableStateOf(DownloadCategory.ALL) }
    var showNew by remember { mutableStateOf(false) }
    var newUrl by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }

    val filtered = remember(state.downloads, category) {
        if (category == DownloadCategory.ALL) state.downloads
        else state.downloads.filter { it.category == category.id }
    }

    FullPanelScaffold(
        title = "Downloads",
        onClose = onDismiss,
        trailingAction = {
            IconButton(onClick = { showNew = !showNew }) { Icon(Icons.Outlined.Add, contentDescription = "New Download", tint = tokens.textPrimary) }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            if (showNew) {
                Surface(shape = RoundedCornerShape(14.dp), color = tokens.elevatedSurface, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newUrl, onValueChange = { newUrl = it }, label = { Text("Direct file URL (https://…)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Custom filename (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(onClick = { viewModel.enqueueManualDownload(newUrl, newName); newUrl = ""; newName = ""; showNew = false }, modifier = Modifier.fillMaxWidth()) {
                            Text("Start Download")
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DownloadCategory.entries.forEach { cat ->
                    SmallPillChip(cat.label, selected = cat == category, onClick = { category = cat })
                }
            }
            if (filtered.isEmpty()) {
                Text("No downloads yet. Tap + to add a direct URL or download any file while browsing.", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary, modifier = Modifier.padding(vertical = 24.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { dl ->
                        val ratio = if (dl.totalBytes > 0) (dl.downloadedBytes.toFloat() / dl.totalBytes).coerceIn(0f, 1f) else 0f
                        Surface(shape = RoundedCornerShape(14.dp), color = tokens.surface, border = androidx.compose.foundation.BorderStroke(0.5.dp, tokens.hairlineBorder)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dl.fileName, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${dl.status.uppercase()} · ${dl.downloadedBytes / 1024} KB" + if (!dl.sha256Checksum.isNullOrBlank()) " · SHA256:${dl.sha256Checksum}" else "", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                                    }
                                    if (dl.status == "downloading") {
                                        IconButton(onClick = { viewModel.pauseDownload(dl.id) }) { Icon(Icons.Outlined.Pause, contentDescription = "Pause", tint = tokens.textPrimary) }
                                    } else if (dl.status != "completed") {
                                        IconButton(onClick = { viewModel.resumeDownload(dl.id) }) { Icon(Icons.Outlined.PlayArrow, contentDescription = "Resume", tint = tokens.primaryAccent) }
                                    }
                                    IconButton(onClick = { viewModel.removeDownload(dl.id) }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = tokens.statusBlocked) }
                                }
                                if (dl.status == "downloading" || dl.status == "paused") {
                                    LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserscriptsPanel(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var match by remember { mutableStateOf("*://*/*") }
    var js by remember { mutableStateOf("") }
    var css by remember { mutableStateOf("") }

    FullPanelScaffold(
        title = "Userscripts (${state.userscripts.size})",
        onClose = onDismiss,
        trailingAction = { IconButton(onClick = { showAdd = !showAdd }) { Icon(Icons.Outlined.Add, contentDescription = "Add Userscript", tint = tokens.textPrimary) } }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            if (showAdd) {
                Surface(shape = RoundedCornerShape(14.dp), color = tokens.elevatedSurface, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Script Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = match, onValueChange = { match = it }, label = { Text("@match pattern") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = js, onValueChange = { js = it }, label = { Text("JavaScript Code") }, modifier = Modifier.fillMaxWidth().height(80.dp))
                        OutlinedTextField(value = css, onValueChange = { css = it }, label = { Text("Optional UserCSS") }, modifier = Modifier.fillMaxWidth().height(64.dp))
                        Button(onClick = { viewModel.addUserscript(name, match, js, css); name = ""; js = ""; css = ""; showAdd = false }, modifier = Modifier.fillMaxWidth()) {
                            Text("Save Script")
                        }
                    }
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(state.userscripts, key = { it.id }) { sc ->
                    Surface(shape = RoundedCornerShape(14.dp), color = tokens.surface, border = androidx.compose.foundation.BorderStroke(0.5.dp, tokens.hairlineBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sc.name, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                Text(sc.description.ifBlank { sc.matchPatterns }, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                                Text("${sc.runAt} · v${sc.version}", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                            }
                            if (!sc.isBuiltIn) {
                                IconButton(onClick = { viewModel.deleteCustomUserscript(sc.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = tokens.statusBlocked)
                                }
                            }
                            Switch(checked = sc.isEnabled, onCheckedChange = { viewModel.toggleUserscript(sc) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DevToolsPanel(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var jsCommand by remember { mutableStateOf("document.title") }
    val tabs = listOf("Console", "Network", "Source", "Storage", "DOM")

    FullPanelScaffold(title = "Mobile DevTools", onClose = onDismiss) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { idx, label ->
                    SmallPillChip(label, selected = selectedTab == idx) {
                        selectedTab = idx
                        if (idx >= 2) viewModel.refreshDevToolsSnapshots()
                    }
                }
            }
            when (selectedTab) {
                0 -> Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = jsCommand, onValueChange = { jsCommand = it }, label = { Text("JS Console") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = { viewModel.evaluateConsoleCommand(jsCommand) }, colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)) {
                            Text("Run")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.consoleLogs, key = { it.id }) { log ->
                            Surface(shape = RoundedCornerShape(8.dp), color = tokens.surface) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text("[${log.level}] ${log.source}", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                                    Text(log.message, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace), color = tokens.textPrimary)
                                }
                            }
                        }
                    }
                }
                1 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.networkLogs, key = { it.id }) { req ->
                        Surface(shape = RoundedCornerShape(8.dp), color = tokens.surface) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.host, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary, maxLines = 1)
                                    Text(req.url, style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(if (req.blocked) "BLOCKED" else "OK", style = MaterialTheme.typography.labelSmall, color = if (req.blocked) tokens.statusBlocked else tokens.statusSafe)
                            }
                        }
                    }
                }
                2 -> Text(state.pageSource.ifBlank { "Open a webpage first to view source." }, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp), color = tokens.textPrimary, modifier = Modifier.fillMaxSize().background(tokens.surface).padding(10.dp).verticalScroll(rememberScrollState()))
                3 -> Text(state.storageDump.ifBlank { "No storage snapshot yet." }, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp), color = tokens.textPrimary, modifier = Modifier.fillMaxSize().background(tokens.surface).padding(10.dp).verticalScroll(rememberScrollState()))
                4 -> Text(state.domSummary.ifBlank { "No DOM snapshot yet." }, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp), color = tokens.textPrimary, modifier = Modifier.fillMaxSize().background(tokens.surface).padding(10.dp).verticalScroll(rememberScrollState()))
            }
        }
    }
}
