package com.example.ui.settings

import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Copyright
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.config.BrowserConfig
import com.example.core.security.RuntimeIntegrityGuard
import com.example.ui.panels.FullPanelScaffold
import com.example.ui.theme.LocalAetherTokens

/**
 * Official About & Creator page for Ayush Khoj Browser.
 * Built by Ayush Mondal, Class 9th — with bundled portrait, browser research fixes,
 * copyright ownership, anti-copying notice, and AI Filter Beta disclaimer.
 */
@Composable
fun AboutCreatorScreen(onDismiss: () -> Unit) {
    val tokens = LocalAetherTokens.current
    val context = LocalContext.current
    val verifiedIdentity = androidx.compose.runtime.remember {
        RuntimeIntegrityGuard.sealAndVerifyCreatorIdentity()
    }
    val youtubeRed = Color(0xFFCC0000)

    FullPanelScaffold(title = "About & Creator", onClose = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .testTag("about_creator_screen"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            // Creator Hero Card with Ayush Mondal's Photo
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = tokens.surface,
                    border = BorderStroke(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
                        )
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    brush = Brush.verticalGradient(
                                        listOf(Color.White, Color(0xFF7B8494))
                                    ),
                                    shape = CircleShape
                                )
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(tokens.elevatedSurface)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.creator_ayush_mondal),
                                contentDescription = stringResource(R.string.cd_creator_photo),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.BottomCenter,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.elevatedSurface,
                            border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                        ) {
                            Text(
                                text = "CREATOR & DEVELOPER",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                                color = tokens.primaryAccent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "${verifiedIdentity?.creatorName ?: BrowserConfig.AUTHOR_NAME}",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp
                            ),
                            color = tokens.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Student of ${verifiedIdentity?.creatorGrade ?: BrowserConfig.AUTHOR_GRADE}",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Ayush Khoj (${BrowserConfig.CODE_NAME}) was conceived, designed, and built by ${verifiedIdentity?.creatorName ?: BrowserConfig.AUTHOR_NAME} of ${verifiedIdentity?.creatorGrade ?: BrowserConfig.AUTHOR_GRADE} to create a cleaner, faster, privacy-first personal search browser free from tracking bloat and cluttered interfaces.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${BrowserConfig.APP_DISPLAY_NAME} · v${com.example.BuildConfig.VERSION_NAME} · ${verifiedIdentity?.packageId ?: BrowserConfig.PACKAGE_ID}${if (verifiedIdentity != null) " · AES-256 Verified" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textTertiary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Official YouTube Channel Card with Red Subscribe Button
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.surface,
                    border = BorderStroke(0.9.dp, youtubeRed.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(youtubeRed),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "YouTube Channel",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Official YouTube Channel",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = "${BrowserConfig.YOUTUBE_HANDLE} · Updates, demos & tutorials",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                        Button(
                            onClick = {
                                val opened = runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, BrowserConfig.YOUTUBE_SUBSCRIBE_URL.toUri())
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                    true
                                }.getOrDefault(false)
                                if (!opened) {
                                    Toast.makeText(context, "Unable to open YouTube link", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("about_youtube_subscribe_button"),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = youtubeRed,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Subscribe on YouTube",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Text(
                            text = "Opens YouTube with the official Subscribe confirmation dialog so you stay in full control.",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textTertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Browser Engineering Analysis: Problems Solved
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.surface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Speed, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(18.dp))
                            Text("Problems Solved Across Modern Browsers", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                        }
                        FixRow("Heavy Legacy Browsers", "High RAM drain, telemetry, and cluttered top bars fixed with Sleeping Tabs, zero telemetry & floating bottom dock.")
                        HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                        FixRow("Rigid Mobile Browsers", "Limited customization fixed with 23+ search engines, custom %s shortcuts & full Settings Customization Studio.")
                        HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                        FixRow("Cluttered Search Interfaces", "Rewards, crypto, and news-feed bloat removed for a pure, ultra-clean centered search experience.")
                        HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                        FixRow("Unified Logins & Stealth", "Keep sessions synced across every search engine switch, plus one-tap Stealth Onion Mode to mask device fingerprints.")
                        HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
                        FixRow("AI Overviews & Slop", "Optional AI & Synthetic Content Filter (BETA) uses web-only search views & DOM heuristics to reduce synthetic clutter.")
                    }
                }
            }

            // Copyright & Anti-Copying Legal Notice
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.surface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Copyright, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(18.dp))
                            Text("Copyright & Ownership", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                        }
                        Text(BrowserConfig.COPYRIGHT_NOTICE, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                        Text(BrowserConfig.NO_COPY_NOTICE, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                        Text(
                            "Repo: ${BrowserConfig.REPO_NAME}\nUnauthorized cloning, rebranding, or redistribution of Ayush Khoj's original code, logo, UI design, or creator photograph is strictly prohibited.",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textTertiary
                        )
                    }
                }
            }

            // AI Filter Beta Disclaimer
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.surface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.FilterAlt, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(18.dp))
                            Text("AI Content Filter · BETA TESTING", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                        }
                        Text(
                            "This optional filter reduces suspected AI-generated summary cards, AI Overviews (via web-only parameters), and known content-farm domains. Because it relies on on-device heuristics, it cannot detect 100% of synthetic or inaccurate information and may occasionally hide legitimate content.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }

            // Independent Browser & Open Source Disclaimer
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.surface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Gavel, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(18.dp))
                            Text("Legal & Trademark Disclaimer", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                        }
                        Text(
                            "Ayush Khoj is an independent browser project built from scratch and is not affiliated with, endorsed by, or sponsored by any third-party browser vendor or search provider. Built with standard open-source libraries including AndroidX, Jetpack Compose, Kotlin, Room, DataStore, OkHttp, Moshi, ZXing, and Coil.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }

            // Privacy Promise
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.surface,
                    border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                ) {
                    Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = tokens.statusSafe, modifier = Modifier.size(22.dp))
                        Text(
                            "Zero personal telemetry. All browsing data stays locally on your device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FixRow(title: String, detail: String) {
    val tokens = LocalAetherTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
    }
}
