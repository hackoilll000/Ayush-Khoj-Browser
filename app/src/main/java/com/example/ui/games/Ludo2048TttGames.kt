package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAetherTokens
import kotlin.random.Random

/**
 * Pure, testable logic helpers shared by the offline arcade games and unit tests.
 */
object OfflineGameLogic {
    fun slideRowLeft(row: List<Int>): Pair<List<Int>, Int> {
        val compact = row.filter { it != 0 }.toMutableList()
        var gained = 0
        var i = 0
        val out = mutableListOf<Int>()
        while (i < compact.size) {
            if (i + 1 < compact.size && compact[i] == compact[i + 1]) {
                val merged = compact[i] * 2
                out.add(merged)
                gained += merged
                i += 2
            } else {
                out.add(compact[i])
                i++
            }
        }
        while (out.size < 4) out.add(0)
        return out to gained
    }

    fun checkTttWinner(board: List<String>): String? {
        val lines = listOf(
            listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
            listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
            listOf(0, 4, 8), listOf(2, 4, 6)
        )
        for (l in lines) {
            val a = board[l[0]]
            if (a.isNotEmpty() && a == board[l[1]] && a == board[l[2]]) return a
        }
        return if (board.none { it.isEmpty() }) "DRAW" else null
    }

    fun pickSmartAiMove(board: List<String>): Int {
        // 1. Try to win
        for (i in board.indices) if (board[i].isEmpty()) {
            val test = board.toMutableList().apply { set(i, "O") }
            if (checkTttWinner(test) == "O") return i
        }
        // 2. Block player win
        for (i in board.indices) if (board[i].isEmpty()) {
            val test = board.toMutableList().apply { set(i, "X") }
            if (checkTttWinner(test) == "X") return i
        }
        // 3. Center or corners
        if (board[4].isEmpty()) return 4
        val openCorners = listOf(0, 2, 6, 8).filter { board[it].isEmpty() }
        if (openCorners.isNotEmpty()) return openCorners.random()
        return board.indexOfFirst { it.isEmpty() }
    }
}

/**
 * Game 3: Quick Ludo dice race (You vs AI bot, track length 28, safe zones & capture bumps).
 */
@Composable
fun QuickLudoGame() {
    val tokens = LocalAetherTokens.current
    val finishPos = 28
    val safeZones = setOf(0, 7, 14, 21, 28)
    var playerPos by remember { mutableIntStateOf(0) }
    var botPos by remember { mutableIntStateOf(0) }
    var lastDice by remember { mutableIntStateOf(1) }
    var statusText by remember { mutableStateOf("Tap Roll Dice to start your race!") }
    var winner by remember { mutableStateOf<String?>(null) }

    fun rollTurn() {
        if (winner != null) {
            playerPos = 0; botPos = 0; winner = null; statusText = "New game! Roll the dice."
            return
        }
        val pRoll = Random.nextInt(1, 7)
        lastDice = pRoll
        if (playerPos + pRoll <= finishPos) playerPos += pRoll
        if (playerPos == botPos && playerPos !in safeZones) {
            botPos = 0
            statusText = "You rolled $pRoll & captured the AI! Safe! "
        } else {
            statusText = "You rolled $pRoll. "
        }
        if (playerPos == finishPos) {
            winner = "You Win! 🎉"
            statusText = "You reached Home first!"
            return
        }
        val bRoll = Random.nextInt(1, 7)
        if (botPos + bRoll <= finishPos) botPos += bRoll
        if (botPos == playerPos && botPos !in safeZones) {
            playerPos = 0
            statusText += "AI rolled $bRoll & bumped you back!"
        } else {
            statusText += "AI rolled $bRoll."
        }
        if (botPos == finishPos) {
            winner = "AI Wins!"
            statusText = "AI reached Home first. Try again!"
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(winner ?: statusText, style = MaterialTheme.typography.titleMedium, color = if (winner != null) tokens.primaryAccent else tokens.textPrimary)
        Surface(shape = RoundedCornerShape(18.dp), color = tokens.surface, border = BorderStroke(1.dp, tokens.hairlineBorder), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Race Progress (Safe zones marked ★)", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                (0..finishPos).chunked(7).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { cell ->
                            val hasP = playerPos == cell
                            val hasB = botPos == cell
                            val isSafe = cell in safeZones
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            hasP && hasB -> Color(0xFF8B5CF6)
                                            hasP -> tokens.primaryAccent
                                            hasB -> tokens.burnEmber
                                            cell == finishPos -> tokens.statusSafe.copy(alpha = 0.25f)
                                            isSafe -> tokens.elevatedSurface
                                            else -> tokens.background
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        hasP && hasB -> "P/A"
                                        hasP -> "YOU"
                                        hasB -> "AI"
                                        isSafe -> "★"
                                        else -> "$cell"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasP || hasB) Color(0xFF0B0E14) else tokens.textSecondary
                                )
                            }
                        }
                        repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Surface(shape = RoundedCornerShape(14.dp), color = tokens.elevatedSurface) {
            Text("Dice: 🎲 $lastDice", style = MaterialTheme.typography.headlineMedium, color = tokens.textPrimary, modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
        }
        Button(
            onClick = { rollTurn() },
            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent),
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(if (winner != null) "Play Again" else "Roll Dice")
        }
    }
}

/**
 * Game 4: Neon 2048 4x4 slide & merge puzzle.
 */
@Composable
fun Neon2048Game() {
    val tokens = LocalAetherTokens.current
    fun spawnTile(grid: List<Int>): List<Int> {
        val empty = grid.mapIndexedNotNull { idx, v -> if (v == 0) idx else null }
        if (empty.isEmpty()) return grid
        val copy = grid.toMutableList()
        copy[empty.random()] = if (Random.nextFloat() < 0.85f) 2 else 4
        return copy
    }

    var grid by remember { mutableStateOf(spawnTile(spawnTile(List(16) { 0 }))) }
    var score by remember { mutableIntStateOf(0) }

    fun move(dir: String) {
        val next = MutableList(16) { 0 }
        var gained = 0
        for (i in 0 until 4) {
            val line = when (dir) {
                "L" -> (0 until 4).map { grid[i * 4 + it] }
                "R" -> (3 downTo 0).map { grid[i * 4 + it] }
                "U" -> (0 until 4).map { grid[it * 4 + i] }
                else -> (3 downTo 0).map { grid[it * 4 + i] }
            }
            val (slid, g) = OfflineGameLogic.slideRowLeft(line)
            gained += g
            when (dir) {
                "L" -> (0 until 4).forEach { next[i * 4 + it] = slid[it] }
                "R" -> (3 downTo 0).forEachIndexed { idx, col -> next[i * 4 + col] = slid[idx] }
                "U" -> (0 until 4).forEach { next[it * 4 + i] = slid[it] }
                else -> (3 downTo 0).forEachIndexed { idx, row -> next[row * 4 + i] = slid[idx] }
            }
        }
        if (next != grid) {
            grid = spawnTile(next)
            score += gained
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Score: $score", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            OutlinedButton(onClick = { score = 0; grid = spawnTile(spawnTile(List(16) { 0 })) }) { Text("Restart") }
        }
        Surface(shape = RoundedCornerShape(18.dp), color = tokens.surface, border = BorderStroke(1.dp, tokens.hairlineBorder), modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (0 until 4).forEach { r ->
                    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (0 until 4).forEach { c ->
                            val v = grid[r * 4 + c]
                            val bg = when {
                                v == 0 -> tokens.elevatedSurface
                                v <= 4 -> Color(0xFF1E3A5F)
                                v <= 16 -> Color(0xFF2563EB)
                                v <= 64 -> Color(0xFF0EA5E9)
                                v <= 256 -> Color(0xFF6366F1)
                                else -> Color(0xFFF59E0B)
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(12.dp)).background(bg), contentAlignment = Alignment.Center) {
                                if (v > 0) Text("$v", fontSize = if (v >= 1024) 18.sp else 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Button(onClick = { move("U") }, shape = RoundedCornerShape(12.dp)) { Text("↑ Up") }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { move("L") }, shape = RoundedCornerShape(12.dp)) { Text("← Left") }
                Button(onClick = { move("D") }, shape = RoundedCornerShape(12.dp)) { Text("↓ Down") }
                Button(onClick = { move("R") }, shape = RoundedCornerShape(12.dp)) { Text("Right →") }
            }
        }
    }
}

/**
 * Game 5: Classic Tic-Tac-Toe 3x3 vs smart AI opponent.
 */
@Composable
fun TicTacToeGame() {
    val tokens = LocalAetherTokens.current
    var board by remember { mutableStateOf(List(9) { "" }) }
    val winner = remember(board) { OfflineGameLogic.checkTttWinner(board) }

    fun tapCell(index: Int) {
        if (winner != null || board[index].isNotEmpty()) return
        val afterPlayer = board.toMutableList().apply { set(index, "X") }
        if (OfflineGameLogic.checkTttWinner(afterPlayer) != null) {
            board = afterPlayer
            return
        }
        val ai = OfflineGameLogic.pickSmartAiMove(afterPlayer)
        if (ai >= 0) afterPlayer[ai] = "O"
        board = afterPlayer
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = when (winner) {
                "X" -> "You Won! 🎉"
                "O" -> "AI Won!"
                "DRAW" -> "It's a Draw!"
                else -> "Your turn (X) vs Smart AI (O)"
            },
            style = MaterialTheme.typography.titleMedium,
            color = if (winner == "X") tokens.statusSafe else tokens.textPrimary
        )
        Column(modifier = Modifier.fillMaxWidth().aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            (0 until 3).forEach { r ->
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    (0 until 3).forEach { c ->
                        val idx = r * 3 + c
                        val mark = board[idx]
                        Surface(
                            modifier = Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(18.dp)).clickable { tapCell(idx) },
                            shape = RoundedCornerShape(18.dp),
                            color = tokens.surface,
                            border = BorderStroke(1.dp, if (mark.isNotEmpty()) tokens.primaryAccent.copy(alpha = 0.5f) else tokens.hairlineBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mark,
                                    fontSize = 42.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (mark == "X") tokens.primaryAccent else tokens.burnEmber
                                )
                            }
                        }
                    }
                }
            }
        }
        Button(
            onClick = { board = List(9) { "" } },
            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent),
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) { Text("New Match") }
    }
}
