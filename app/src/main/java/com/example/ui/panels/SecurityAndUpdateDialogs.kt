package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.core.config.BrowserConfig
import com.example.core.security.IntegrityCheckResult
import com.example.ui.browser.HarmfulSitePromptState
import com.example.ui.theme.LocalAetherTokens
import com.example.update.OtaDownloadProgress
import com.example.update.OtaReleaseCandidate

/**
 * High-priority Pre-Load Malicious Website & Dangerous Download Warning Pop-Out.
 * Displayed immediately before any flagged website renders or drops executable payloads.
 */
@Composable
fun HarmfulSiteWarningDialog(
    prompt: HarmfulSitePromptState,
    onCloseSite: () -> Unit,
    onProceedAnyway: () -> Unit
) {
    val tokens = LocalAetherTokens.current

    AlertDialog(
        onDismissRequest = onCloseSite,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = "Harmful website warning",
                tint = tokens.statusBlocked,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = if (prompt.isDangerousDownload) {
                    "Unverified or potentially harmful download"
                } else {
                    "This website might be super harmful"
                },
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.statusBlocked,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("harmful_site_dialog_title")
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.elevatedSurface,
                    border = BorderStroke(0.6.dp, tokens.statusBlocked.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = prompt.domain.ifBlank { "Suspicious Destination" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = prompt.url,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textTertiary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = prompt.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                Text(
                    text = if (prompt.isDangerousDownload) {
                        "Do you want to download this file anyway or cancel?"
                    } else {
                        "Do you want to proceed or close the site?"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.textPrimary
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCloseSite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("harmful_close_site_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primaryAccent,
                        contentColor = tokens.onPrimaryAccent
                    )
                ) {
                    Text(if (prompt.isDangerousDownload) "Cancel Download" else "Close the Site", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onProceedAnyway,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("harmful_proceed_anyway_button"),
                    border = BorderStroke(1.dp, tokens.statusBlocked.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.statusBlocked)
                ) {
                    Text(if (prompt.isDangerousDownload) "Download Anyway" else "Proceed Anyway")
                }
            }
        }
    )
}

/**
 * GitHub Releases In-App OTA Update Pop-Out showing remote version, changelog,
 * live APK download progress, and direct Package Installer trigger.
 */
@Composable
fun GitHubOtaUpdateDialog(
    candidate: OtaReleaseCandidate,
    downloadProgress: OtaDownloadProgress?,
    errorMessage: String?,
    needsInstallPermission: Boolean,
    onUpdateNow: () -> Unit,
    onOpenInstallPermission: () -> Unit,
    onLater: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val isDownloading = downloadProgress != null

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onLater() },
        properties = DialogProperties(
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = !isDownloading
        ),
        icon = {
            Icon(
                imageVector = if (isDownloading) Icons.Outlined.SystemUpdate else Icons.Outlined.NewReleases,
                contentDescription = "Software Update",
                tint = tokens.primaryAccent,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Update Available · v${candidate.remoteVersion}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("ota_dialog_title")
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Installed: v${candidate.currentVersion} -> Latest: ${candidate.tagName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.primaryAccent,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.elevatedSurface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 96.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = candidate.releaseTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary
                        )
                        Text(
                            text = candidate.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }

                if (candidate.expectedSha256 != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Security,
                            contentDescription = null,
                            tint = tokens.statusSafe,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "SHA-256 verification enforced automatically",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.statusSafe
                        )
                    }
                }

                if (downloadProgress != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = downloadProgress.stageLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textPrimary
                        )
                        if (downloadProgress.totalBytes > 0L) {
                            LinearProgressIndicator(
                                progress = { downloadProgress.fraction },
                                modifier = Modifier.fillMaxWidth(),
                                color = tokens.primaryAccent
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = tokens.primaryAccent
                            )
                        }
                        Text(
                            text = downloadProgress.formattedProgress,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.statusBlocked
                    )
                }
            }
        },
        confirmButton = {
            if (needsInstallPermission) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenInstallPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ota_permission_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.primaryAccent,
                            contentColor = tokens.onPrimaryAccent
                        )
                    ) {
                        Text("Allow App Installs & Continue")
                    }
                    OutlinedButton(
                        onClick = onLater,
                        enabled = !isDownloading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ota_update_later_button")
                    ) {
                        Text("Later")
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onLater,
                        enabled = !isDownloading,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("ota_update_later_button")
                    ) {
                        Text("Later", maxLines = 1)
                    }
                    Button(
                        onClick = onUpdateNow,
                        enabled = !isDownloading,
                        modifier = Modifier
                            .weight(1.25f)
                            .heightIn(min = 48.dp)
                            .testTag("ota_update_now_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.primaryAccent,
                            contentColor = tokens.onPrimaryAccent
                        )
                    ) {
                        Text(if (isDownloading) "Downloading…" else "Update Now", maxLines = 1)
                    }
                }
            }
        }
    )
}

/**
 * Full-screen Anti-Tampering Lock Screen shown when APK signature, package identity,
 * encrypted creator claim, or bundled branding assets fail verification.
 */
@Composable
fun SecurityTamperLockScreen(result: IntegrityCheckResult) {
    val tokens = LocalAetherTokens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = tokens.surface,
            border = BorderStroke(1.dp, tokens.statusBlocked.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.GppBad,
                    contentDescription = "Integrity verification failed",
                    tint = tokens.statusBlocked,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "Security Verification Failed",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = tokens.statusBlocked,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = result.failureReason ?: "Unauthorized modification detected.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Official builds of ${BrowserConfig.APP_DISPLAY_NAME} are strictly signed and protected by ${BrowserConfig.AUTHOR_NAME}. Execution has been halted to protect your data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
