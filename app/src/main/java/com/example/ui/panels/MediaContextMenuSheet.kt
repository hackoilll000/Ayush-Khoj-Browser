package com.example.ui.panels

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.preferences.BrowserPreferences
import com.example.downloads.DetectedMediaInfo
import com.example.downloads.DetectedMediaType
import com.example.ui.theme.LocalAetherTokens

@Composable
fun MediaContextMenuSheet(
    info: DetectedMediaInfo,
    prefs: BrowserPreferences,
    onDownload: (selectedUrl: String) -> Unit,
    onOpenInNewTab: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onShareUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    var selectedUrl by remember(info.primaryUrl) { mutableStateOf(info.primaryUrl) }
    var showVideoDetails by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    val typeLabel = when (info.type) {
        DetectedMediaType.GIF -> "GIF"
        DetectedMediaType.VIDEO -> "Video"
        else -> "Image"
    }
    val typeIcon = when (info.type) {
        DetectedMediaType.GIF -> Icons.Outlined.GifBox
        DetectedMediaType.VIDEO -> Icons.Outlined.PlayCircle
        else -> Icons.Outlined.Image
    }
    val downloadEnabledInPrefs = when (info.type) {
        DetectedMediaType.GIF -> prefs.mediaGifDownloadEnabled
        DetectedMediaType.VIDEO -> prefs.mediaVideoDownloadEnabled
        else -> prefs.mediaImageDownloadEnabled
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .windowInsetsPadding(WindowInsets.navigationBars)
                .testTag("media_context_menu_sheet"),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = tokens.surface,
            border = BorderStroke(0.6.dp, tokens.hairlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header + Preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (prefs.mediaShowPreview && info.type != DetectedMediaType.VIDEO && selectedUrl.startsWith("http")) {
                        AsyncImage(
                            model = selectedUrl,
                            contentDescription = info.fileName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.elevatedSurface)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.elevatedSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(typeIcon, contentDescription = typeLabel, tint = tokens.primaryAccent, modifier = Modifier.size(28.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            info.fileName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${info.domain} · ${info.formatFormatLabel()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (prefs.mediaShowMetadata) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(info.formatResolution(), style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                                Text("·", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                                if (info.isResolving) {
                                    CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp, color = tokens.primaryAccent)
                                } else {
                                    Text(info.formatSize(), style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                                }
                            }
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = tokens.textSecondary)
                    }
                }

                // Private storage guarantee badge
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = tokens.statusSafe, modifier = Modifier.size(14.dp))
                    Text(
                        "Saves inside Ayush Khoj Private Library (hidden from Gallery unless exported)",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.statusSafe
                    )
                }

                // Multi-source quality / format selector if available
                if (info.candidates.size > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Detected Sources (${info.candidates.size})", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            info.candidates.take(6).forEach { candidate ->
                                SmallPillChip(
                                    text = candidate.label,
                                    selected = selectedUrl == candidate.url,
                                    onClick = { selectedUrl = candidate.url }
                                )
                            }
                        }
                    }
                }

                if (!info.isDownloadable && !info.restrictionReason.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.elevatedSurface,
                        border = BorderStroke(0.5.dp, tokens.burnEmber.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = info.restrictionReason,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (showVideoDetails) {
                    Surface(shape = RoundedCornerShape(12.dp), color = tokens.elevatedSurface) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Media Format: ${info.mimeType}", style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                            Text("Resolution: ${info.formatResolution()}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            if (info.durationSeconds > 0.0) {
                                Text("Duration: ${info.durationSeconds.toInt()}s", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            }
                            Text("URL: $selectedUrl", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)

                // Primary Download Button
                if (info.isDownloadable && downloadEnabledInPrefs) {
                    Button(
                        onClick = { onDownload(selectedUrl) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("media_menu_download_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Download $typeLabel", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }

                // Secondary Native Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenInNewTab(selectedUrl); onDismiss() },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Open", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onCopyUrl(selectedUrl); onDismiss() },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Copy", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onShareUrl(selectedUrl); onDismiss() },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Share", maxLines = 1)
                    }
                }

                if (info.type == DetectedMediaType.VIDEO) {
                    OutlinedButton(
                        onClick = { showVideoDetails = !showVideoDetails },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (showVideoDetails) "Hide Video Information" else "Video Information")
                    }
                }
            }
        }
    }
}
