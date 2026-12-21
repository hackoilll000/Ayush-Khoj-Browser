package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.config.NetworkProfileMode
import com.example.core.config.PerformanceProfileMode
import com.example.core.config.WebsiteLockPolicy
import com.example.core.preferences.PrefKeys
import com.example.privacy.AdultContentProtectionEngine
import com.example.ui.browser.BrowserUiState
import com.example.ui.browser.BrowserViewModel
import com.example.ui.browser.ExternalNavPromptState
import com.example.ui.theme.LocalAetherTokens

@Composable
fun PerformanceCenterScreen(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val perf by viewModel.performanceTelemetry.collectAsStateWithLifecycle()
    val net by viewModel.networkDiagnostics.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshPerformanceCenterMetrics()
    }

    FullPanelScaffold(
        title = "Performance & Gaming Center",
        onClose = onDismiss,
        trailingAction = {
            IconButton(onClick = { viewModel.refreshPerformanceCenterMetrics() }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Telemetry", tint = tokens.textPrimary)
            }
        }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .testTag("performance_center_screen"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Text("BROWSER PROFILE", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PerformanceProfileMode.entries.forEach { profile ->
                        SmallPillChip(
                            text = profile.label,
                            selected = state.preferences.performanceProfileMode == profile,
                            onClick = { viewModel.selectPerformanceProfile(profile) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    state.preferences.performanceProfileMode.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.elevatedSurface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.toggleGamingMode() }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.SportsEsports, contentDescription = null, tint = tokens.primaryAccent)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Gaming Engine Mode", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                                    Text("Prioritizes foreground WebView & disables UI animation drag", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                }
                            }
                            Switch(
                                checked = state.preferences.gamingModeEnabled,
                                onCheckedChange = { viewModel.toggleGamingMode() }
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                        Text("Network Optimization Profile", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NetworkProfileMode.entries.forEach { np ->
                                SmallPillChip(
                                    text = np.label,
                                    selected = state.preferences.networkProfileMode == np,
                                    onClick = { viewModel.selectNetworkProfile(np) }
                                )
                            }
                        }
                    }
                }
            }

            // Live Rendering & System Telemetry
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = tokens.primaryAccent)
                            Text("Rendering & Device Telemetry", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                        }
                        TelemetryRow("UI Frame Rate", if (perf.measuredFps > 0) "${perf.measuredFps} FPS (${"%.1f".format(perf.avgFrameTimeMs)} ms/frame)" else "Measuring…")
                        TelemetryRow("Dropped Frames", "${perf.droppedFramesCount}")
                        TelemetryRow("App Memory (JVM)", "${perf.appUsedMemoryMb} MB / ${perf.appMaxMemoryMb} MB")
                        TelemetryRow("Native Heap", "${perf.nativeHeapMb} MB")
                        TelemetryRow("System RAM", "${perf.systemAvailableRamMb} MB free / ${perf.systemTotalRamMb} MB total")
                        TelemetryRow("Thermal Status", perf.thermalStatusLabel)
                        TelemetryRow("Live WebViews", "${perf.activeWebViewCount} / max ${state.preferences.maxLiveWebViews}")
                    }
                }
            }

            // WebGL / Gaming Capabilities
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Web Graphics & Gaming Capabilities", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                        Text("GPU: ${perf.graphics.gpuRenderer}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        Text("Vendor: ${perf.graphics.gpuVendor}", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CapabilityChip("WebGL", perf.graphics.webGl)
                            CapabilityChip("WebGL2", perf.graphics.webGl2)
                            CapabilityChip("WebGPU", perf.graphics.webGpu)
                            CapabilityChip("Wasm", perf.graphics.webAssembly)
                            CapabilityChip("Gamepad", perf.graphics.gamepadApi)
                            CapabilityChip("PointerLock", perf.graphics.pointerLockApi)
                        }
                    }
                }
            }

            // Real Network Diagnostics
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.NetworkCheck, contentDescription = null, tint = tokens.statusSafe)
                            Text("Network Diagnostics", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                        }
                        TelemetryRow("Connection", "${net.connectionType}${if (net.isMetered) " (Metered)" else ""}")
                        TelemetryRow("DoH Provider", state.preferences.dohProvider.label)
                        TelemetryRow("DNS Cache", "${net.dnsCacheHits} hits / ${net.dnsCacheMisses} misses")
                        TelemetryRow("Last DNS / Connect", "${net.lastDnsMs} ms / ${net.lastConnectMs} ms")
                        TelemetryRow("Last TLS / TTFB", "${net.lastTlsMs} ms / ${net.lastTtfbMs} ms")
                        TelemetryRow("Last Page Load", if (net.lastPageLoadMs > 0) "${net.lastPageLoadMs} ms" else "No page loaded yet")
                        TelemetryRow("HTTP Cache Size", formatFileSize(net.httpCacheSizeBytes))
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryRow(label: String, value: String) {
    val tokens = LocalAetherTokens.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
    }
}

@Composable
private fun CapabilityChip(name: String, supported: Boolean) {
    val tokens = LocalAetherTokens.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (supported) tokens.statusSafe.copy(alpha = 0.14f) else tokens.elevatedSurface,
        border = BorderStroke(0.5.dp, if (supported) tokens.statusSafe.copy(alpha = 0.4f) else tokens.hairlineBorder)
    ) {
        Text(
            text = if (supported) "$name ✓" else "$name —",
            style = MaterialTheme.typography.labelSmall,
            color = if (supported) tokens.statusSafe else tokens.textTertiary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun AdultProtectionDashboardScreen(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val prefs = state.preferences
    var pinInput by remember { mutableStateOf("") }
    val blockedHistory = remember(state.preferences.totalAdultBlocksCount) {
        AdultContentProtectionEngine.getBlockedHistory()
    }

    FullPanelScaffold(title = "18+ Content Protection", onClose = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .testTag("adult_protection_screen"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.elevatedSurface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    val isMinorLocked = prefs.userProfileMode.isMinorLocked
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.toggleAdultProtection(!prefs.adultContentProtectionEnabled) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isMinorLocked) "18+ Website & Video Filter (Locked ON)" else "18+ Website & Video Filter",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary
                                )
                                Text(
                                    when {
                                        isMinorLocked -> "Locked ON by Minor Mode — cannot be turned off"
                                        prefs.adultContentProtectionEnabled -> "Active · Blocks explicit domains & enforces SafeSearch"
                                        else -> "Optional · Currently OFF"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (prefs.adultContentProtectionEnabled) tokens.statusSafe else tokens.textTertiary
                                )
                            }
                            Switch(
                                checked = prefs.adultContentProtectionEnabled,
                                onCheckedChange = { enable -> viewModel.toggleAdultProtection(enable) },
                                enabled = !(isMinorLocked && prefs.adultContentProtectionEnabled),
                                modifier = Modifier.testTag("adult_protection_master_switch")
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.togglePref(PrefKeys.ADULT_SAFESEARCH, !prefs.adultSafeSearchEnabled) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isMinorLocked) "Strict SafeSearch & YouTube Restricted (Locked ON)" else "Strict SafeSearch & YouTube Restricted Mode",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    if (isMinorLocked) "Forced ON for child safety in Minor Mode" else "Enforces safe filters on supported search engines and YouTube",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMinorLocked) tokens.statusSafe else tokens.textTertiary
                                )
                            }
                            Switch(
                                checked = prefs.adultSafeSearchEnabled,
                                onCheckedChange = { viewModel.togglePref(PrefKeys.ADULT_SAFESEARCH, it) },
                                enabled = !(isMinorLocked && prefs.adultSafeSearchEnabled),
                                modifier = Modifier.testTag("adult_safesearch_switch")
                            )
                        }
                        Text(
                            "Total 18+ Blocks Logged: ${prefs.totalAdultBlocksCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.primaryAccent
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Optional Guardian PIN Lock", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Text(
                            if (prefs.adultPinLockEnabled) "PIN Protection Active (required to turn OFF 18+ filter)" else "Add a local PBKDF2-protected PIN to lock this setting.",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it.filter(Char::isDigit).take(8) },
                            label = { Text("4–8 Digit Guardian PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.setAdultGuardianPin(pinInput); pinInput = "" },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Save PIN") }
                            if (prefs.adultPinLockEnabled) {
                                OutlinedButton(
                                    onClick = { viewModel.clearAdultGuardianPin() },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("Remove PIN") }
                            }
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("BLOCKED ATTEMPTS LOG (${blockedHistory.size})", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                    TextButton(onClick = { AdultContentProtectionEngine.clearHistory() }) { Text("Clear Log") }
                }
            }

            items(blockedHistory, key = { it.id }) { event ->
                Surface(shape = RoundedCornerShape(12.dp), color = tokens.surface, border = BorderStroke(0.5.dp, tokens.hairlineBorder)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(event.domain, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                            Text(event.category, style = MaterialTheme.typography.labelSmall, color = tokens.statusBlocked)
                        }
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = tokens.statusBlocked, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AdultPinVerifyDialog(
    onVerify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter Guardian PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("18+ Content Protection is locked. Enter your Guardian PIN to disable it.")
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(8) },
                    label = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onVerify(pin) }) { Text("Verify") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdultBlockedOverlay(
    domain: String,
    category: String,
    onGoHome: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    Surface(modifier = Modifier.fillMaxSize(), color = tokens.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Outlined.GppGood, contentDescription = null, tint = tokens.statusSafe, modifier = Modifier.size(64.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                "18+ Content Protection Active",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Access to '$domain' was blocked ($category). You can review or adjust protection settings anytime.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onGoHome,
                modifier = Modifier.height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
            ) {
                Text("Return to Safe Home")
            }
        }
    }
}

@Composable
fun SslWarningOverlay(
    host: String,
    message: String,
    onGoBack: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    Surface(modifier = Modifier.fillMaxSize(), color = tokens.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = tokens.statusBlocked, modifier = Modifier.size(64.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                "Connection Not Private",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = tokens.statusBlocked,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Ayush Khoj blocked '$host': $message",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = onGoBack, modifier = Modifier.height(48.dp)) {
                Text("Go Back to Safety")
            }
        }
    }
}

@Composable
fun RendererCrashOverlay(
    onRecover: () -> Unit,
    onGoHome: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    Surface(modifier = Modifier.fillMaxSize(), color = tokens.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(56.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text("Tab Renderer Crashed Safely", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            Text("The webpage ran out of memory or stopped responding. Your other tabs remain safe.", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onGoHome, modifier = Modifier.height(48.dp)) { Text("Home") }
                Button(onClick = onRecover, modifier = Modifier.height(48.dp)) { Text("Reload Tab") }
            }
        }
    }
}

@Composable
fun ExternalNavigationPromptDialog(
    prompt: ExternalNavPromptState,
    onStay: () -> Unit,
    onAllowOnce: () -> Unit,
    onAllowForTab: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    AlertDialog(
        onDismissRequest = onStay,
        title = {
            Text(if (prompt.isWebsiteLock) "External website navigation detected" else "Popup or Redirect Blocked")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (prompt.isWebsiteLock) {
                        "Website Lock prevented this tab from leaving its locked origin."
                    } else {
                        "An unsolicited redirect or popup tried to open:"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(shape = RoundedCornerShape(10.dp), color = tokens.elevatedSurface) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        Text(prompt.destinationDomain, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                        Text(prompt.destinationUrl, style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text(prompt.reason, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onStay,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
                ) { Text("Stay on Current Website") }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onAllowOnce, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Allow Once", maxLines = 1)
                    }
                    OutlinedButton(onClick = onAllowForTab, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Allow Tab", maxLines = 1)
                    }
                }
            }
        }
    )
}

@Composable
fun WebsiteLockBanner(
    text: String,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAetherTokens.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenDetails)
            .testTag("website_lock_blocked_banner"),
        shape = RoundedCornerShape(12.dp),
        color = tokens.elevatedSurface,
        border = BorderStroke(0.8.dp, tokens.burnEmber.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = tokens.burnEmber, modifier = Modifier.size(18.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary, modifier = Modifier.weight(1f))
            Text("Review", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.primaryAccent)
        }
    }
}
