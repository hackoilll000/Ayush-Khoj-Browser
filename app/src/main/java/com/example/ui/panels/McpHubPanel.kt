package com.example.ui.panels

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mcp.BrowserMcpServer
import com.example.ui.browser.BrowserUiState
import com.example.ui.browser.BrowserViewModel
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAetherTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun McpHubPanel(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val context = LocalContext.current
    val mcpServer = viewModel.mcpServer
    val serverStatus by mcpServer.status.collectAsStateWithLifecycle()
    val logs by mcpServer.activityLog.collectAsStateWithLifecycle()

    var revealToken by remember { mutableStateOf(false) }
    var currentToken by remember { mutableStateOf(mcpServer.getOrCreateToken()) }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    fun copyText(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    FullPanelScaffold(
        title = "MCP AI Bridge",
        onClose = onDismiss,
        trailingAction = {
            if (logs.isNotEmpty()) {
                IconButton(onClick = { mcpServer.clearLogs() }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear logs", tint = tokens.textSecondary)
                }
            }
        }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(tokens.cornerRadiusDp.dp),
                    color = tokens.surface,
                    border = BorderStroke(
                        0.8.dp,
                        if (serverStatus.isRunning) tokens.statusSafe.copy(alpha = 0.55f) else tokens.hairlineBorder
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        (if (serverStatus.isRunning) tokens.statusSafe else tokens.primaryAccent).copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Hub,
                                    contentDescription = null,
                                    tint = if (serverStatus.isRunning) tokens.statusSafe else tokens.primaryAccent
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (serverStatus.isRunning) tokens.statusSafe else tokens.textTertiary)
                                    )
                                    Text(
                                        text = if (serverStatus.isRunning) "Local Server Active" else "Server Off (Default)",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.textPrimary
                                    )
                                }
                                Text(
                                    text = "Loopback-only 127.0.0.1 · ${serverStatus.requestCount} calls",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                            Switch(
                                checked = state.preferences.mcpEnabled,
                                onCheckedChange = { viewModel.setMcpEnabled(it) },
                                modifier = Modifier.testTag("mcp_enable_switch")
                            )
                        }

                        serverStatus.lastError?.let { err ->
                            Text(err, style = MaterialTheme.typography.labelSmall, color = tokens.statusBlocked)
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)

                        // Endpoint row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Endpoint URL", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                                Text(
                                    serverStatus.endpointUrl,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = tokens.textPrimary
                                )
                            }
                            IconButton(onClick = { copyText("MCP Endpoint", serverStatus.endpointUrl) }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy endpoint", tint = tokens.primaryAccent, modifier = Modifier.size(19.dp))
                            }
                        }

                        // Bearer token row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Bearer Token (AES-256 Keystore)", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                                Text(
                                    text = if (revealToken) currentToken else "${currentToken.take(6)}••••••••••••••••••••",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row {
                                IconButton(onClick = { revealToken = !revealToken }) {
                                    Icon(
                                        if (revealToken) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Reveal token",
                                        tint = tokens.textSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(onClick = { copyText("MCP Token", currentToken) }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy token", tint = tokens.primaryAccent, modifier = Modifier.size(19.dp))
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { copyText("MCP Config JSON", mcpServer.buildClientConfigJson(state.preferences.mcpPort)) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.primaryAccent,
                                    contentColor = tokens.onPrimaryAccent
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Copy JSON")
                            }
                            OutlinedButton(
                                onClick = {
                                    currentToken = mcpServer.rotateToken()
                                    Toast.makeText(context, "Token rotated", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Rotate Token")
                            }
                        }
                    }
                }
            }

            // Security note
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.elevatedSurface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = tokens.statusSafe, modifier = Modifier.size(18.dp))
                        Text(
                            "Bound strictly to 127.0.0.1 (unreachable from Wi-Fi/Internet). Every request requires your 256-bit Bearer token. Ghost tabs and passwords are never exposed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }

            item {
                Text(
                    "Exposed MCP Tools (${BrowserMcpServer.TOOL_DESCRIPTIONS.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(BrowserMcpServer.TOOL_DESCRIPTIONS) { (name, desc) ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.surface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            name,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                color = tokens.primaryAccent
                            )
                        )
                        Text(desc, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                    }
                }
            }

            item {
                Text(
                    "Activity Log",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (logs.isEmpty()) {
                item {
                    Text(
                        "No MCP requests yet. Enable the server and connect a local AI client.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textTertiary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(logs, key = { it.id }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.surface,
                        border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                entry.status,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = when (entry.status) {
                                    "OK", "ON" -> tokens.statusSafe
                                    "401", "DENY", "ERR" -> tokens.statusBlocked
                                    else -> tokens.textTertiary
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.method, style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
                                Text(entry.detail, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                timeFmt.format(Date(entry.timestampMs)),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = tokens.textTertiary
                            )
                        }
                    }
                }
            }
        }
    }
}
