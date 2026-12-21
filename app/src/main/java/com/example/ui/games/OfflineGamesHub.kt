package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Grid4x4
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.panels.FullPanelScaffold
import com.example.ui.theme.LocalAetherTokens

enum class OfflineGameId(val title: String, val subtitle: String, val icon: ImageVector) {
    DINO("Dino Run", "Jump obstacles & beat your high score", Icons.AutoMirrored.Outlined.DirectionsRun),
    CARROM("Mini Carrom", "Drag striker with real 2D physics", Icons.Outlined.RadioButtonChecked),
    LUDO("Quick Ludo", "Dice race vs smart AI bot", Icons.Outlined.Casino),
    GAME_2048("Neon 2048", "Slide & merge matching tiles", Icons.Outlined.Grid4x4),
    TIC_TAC_TOE("Tic-Tac-Toe", "Classic 3×3 vs AI opponent", Icons.Outlined.Tag)
}

/**
 * Offline No-Internet Arcade Hub featuring 5 genuinely playable Compose/Canvas games.
 * Opens automatically on network loss with a Retry button, or anytime via Menu -> Offline Games.
 */
@Composable
fun OfflineGamesHub(
    isOffline: Boolean,
    failedUrl: String,
    onRetryConnection: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    var activeGame by remember { mutableStateOf<OfflineGameId?>(null) }

    FullPanelScaffold(
        title = activeGame?.title ?: "Offline Arcade",
        onClose = {
            if (activeGame != null) activeGame = null else onDismiss()
        },
        trailingAction = {
            if (activeGame != null) {
                IconButton(onClick = { activeGame = null }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to Arcade", tint = tokens.textPrimary)
                }
            }
        }
    ) {
        if (activeGame == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isOffline) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = tokens.elevatedSurface,
                        border = BorderStroke(1.dp, tokens.primaryAccent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("offline_banner")
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(CircleShape).background(tokens.primaryAccent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.WifiOff, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(22.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("You have no internet", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                                    Text(
                                        text = if (failedUrl.isNotBlank()) "Couldn't reach $failedUrl" else "Check Wi-Fi or mobile data. Play offline games while you wait!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Button(
                                onClick = onRetryConnection,
                                colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent),
                                modifier = Modifier.fillMaxWidth().testTag("offline_retry_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry Connection")
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Play 5 smooth offline games built right inside Ayush Khoj — zero internet required.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    items(OfflineGameId.entries) { game ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(138.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { activeGame = game }
                                .testTag("offline_game_${game.name.lowercase()}"),
                            shape = RoundedCornerShape(18.dp),
                            color = tokens.surface,
                            border = BorderStroke(0.9.dp, tokens.hairlineBorder)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.linearGradient(listOf(tokens.primaryAccent.copy(alpha = 0.24f), tokens.secondaryAccent.copy(alpha = 0.14f)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(game.icon, contentDescription = game.title, tint = tokens.primaryAccent, modifier = Modifier.size(22.dp))
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(game.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary, maxLines = 1)
                                    Text(game.subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            when (activeGame!!) {
                OfflineGameId.DINO -> DinoRunGame()
                OfflineGameId.CARROM -> MiniCarromGame()
                OfflineGameId.LUDO -> QuickLudoGame()
                OfflineGameId.GAME_2048 -> Neon2048Game()
                OfflineGameId.TIC_TAC_TOE -> TicTacToeGame()
            }
        }
    }
}
