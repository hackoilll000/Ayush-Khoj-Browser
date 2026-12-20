package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAetherTokens
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Game 1: Endless Dino Run jumper with smooth 60fps loop, collision detection, and high score.
 */
@Composable
fun DinoRunGame() {
    val tokens = LocalAetherTokens.current
    var running by remember { mutableStateOf(true) }
    var gameOver by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var highScore by remember { mutableIntStateOf(0) }
    var dinoY by remember { mutableFloatStateOf(0f) } // 0 = ground, positive = up
    var velY by remember { mutableFloatStateOf(0f) }
    var cactusX by remember { mutableFloatStateOf(1.1f) } // normalized 0..1 width
    var cactusHeight by remember { mutableFloatStateOf(0.16f) }
    var tick by remember { mutableIntStateOf(0) }

    fun jump() {
        if (gameOver) {
            gameOver = false
            running = true
            score = 0
            dinoY = 0f
            velY = 0f
            cactusX = 1.15f
            return
        }
        if (dinoY <= 0.005f) {
            velY = 0.068f
        }
    }

    LaunchedEffect(running, gameOver) {
        while (running && !gameOver) {
            delay(16L)
            tick++
            // Physics update
            dinoY += velY
            velY -= 0.0042f
            if (dinoY < 0f) {
                dinoY = 0f
                velY = 0f
            }
            val speed = (0.015f + (score / 1800f)).coerceAtMost(0.032f)
            cactusX -= speed
            if (cactusX < -0.08f) {
                cactusX = 1.08f + Random.nextFloat() * 0.25f
                cactusHeight = 0.12f + Random.nextFloat() * 0.09f
            }
            if (tick % 3 == 0) {
                score++
                if (score > highScore) highScore = score
            }
            // Collision check
            val dinoLeft = 0.14f
            val dinoRight = 0.21f
            val cLeft = cactusX
            val cRight = cactusX + 0.045f
            if (cRight > dinoLeft && cLeft < dinoRight && dinoY < cactusHeight * 0.82f) {
                gameOver = true
                running = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Score: $score", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            Text("Best: $highScore", style = MaterialTheme.typography.titleMedium, color = tokens.primaryAccent)
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable { jump() },
            shape = RoundedCornerShape(20.dp),
            color = tokens.surface,
            border = BorderStroke(1.dp, tokens.hairlineBorder)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val groundY = size.height * 0.82f
                    // Ground line
                    drawLine(tokens.hairlineBorder.copy(alpha = 0.7f), Offset(0f, groundY), Offset(size.width, groundY), strokeWidth = 3f)
                    // Dino
                    val dinoW = size.width * 0.07f
                    val dinoH = size.height * 0.18f
                    val dx = size.width * 0.14f
                    val dy = groundY - dinoH - (dinoY * size.height * 0.9f)
                    drawRoundRect(
                        color = tokens.primaryAccent,
                        topLeft = Offset(dx, dy),
                        size = Size(dinoW, dinoH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    // Eye
                    drawCircle(tokens.onPrimaryAccent, radius = 4f, center = Offset(dx + dinoW * 0.72f, dy + dinoH * 0.25f))
                    // Cactus
                    val cw = size.width * 0.045f
                    val ch = size.height * cactusHeight
                    drawRoundRect(
                        color = tokens.burnEmber,
                        topLeft = Offset(size.width * cactusX, groundY - ch),
                        size = Size(cw, ch),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
                if (gameOver) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).background(tokens.background.copy(alpha = 0.82f), RoundedCornerShape(14.dp)).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Game Over!", style = MaterialTheme.typography.titleLarge, color = tokens.statusBlocked)
                        Text("Tap anywhere on the track to retry", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    }
                }
            }
        }
        Button(
            onClick = { jump() },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(if (gameOver) "Restart Run" else "Jump!")
        }
    }
}

private data class CarromDisc(
    val id: Int,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val radius: Float = 0.036f,
    val colorHex: Long,
    var pocketed: Boolean = false
)

/**
 * Game 2: Mini Carrom with real 2D elastic circle-circle collisions, friction, and 4 corner pockets.
 */
@Composable
fun MiniCarromGame() {
    val tokens = LocalAetherTokens.current
    var score by remember { mutableIntStateOf(0) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }
    var simTick by remember { mutableIntStateOf(0) }

    val discs = remember {
        mutableStateListOf(
            CarromDisc(0, 0.5f, 0.82f, radius = 0.044f, colorHex = 0xFFA5C8FF), // Striker
            CarromDisc(1, 0.5f, 0.5f, colorHex = 0xFFFB7185), // Queen
            CarromDisc(2, 0.43f, 0.46f, colorHex = 0xFFF8FAFC),
            CarromDisc(3, 0.57f, 0.46f, colorHex = 0xFFF8FAFC),
            CarromDisc(4, 0.43f, 0.54f, colorHex = 0xFF334155),
            CarromDisc(5, 0.57f, 0.54f, colorHex = 0xFF334155),
            CarromDisc(6, 0.5f, 0.40f, colorHex = 0xFFF8FAFC),
            CarromDisc(7, 0.5f, 0.60f, colorHex = 0xFF334155)
        )
    }

    fun resetBoard() {
        score = 0
        val init = listOf(
            Triple(0.5f, 0.82f, 0xFFA5C8FF),
            Triple(0.5f, 0.5f, 0xFFFB7185),
            Triple(0.43f, 0.46f, 0xFFF8FAFC),
            Triple(0.57f, 0.46f, 0xFFF8FAFC),
            Triple(0.43f, 0.54f, 0xFF334155),
            Triple(0.57f, 0.54f, 0xFF334155),
            Triple(0.5f, 0.40f, 0xFFF8FAFC),
            Triple(0.5f, 0.60f, 0xFF334155)
        )
        discs.forEachIndexed { i, d ->
            val t = init[i]
            discs[i] = d.copy(x = t.first, y = t.second, vx = 0f, vy = 0f, pocketed = false)
        }
    }

    LaunchedEffect(Unit) {
        val pockets = listOf(0.06f to 0.06f, 0.94f to 0.06f, 0.06f to 0.94f, 0.94f to 0.94f)
        while (true) {
            delay(16L)
            var moving = false
            for (i in discs.indices) {
                val d = discs[i]
                if (d.pocketed) continue
                d.x += d.vx
                d.y += d.vy
                d.vx *= 0.965f
                d.vy *= 0.965f
                if (kotlin.math.abs(d.vx) < 0.0005f) d.vx = 0f
                if (kotlin.math.abs(d.vy) < 0.0005f) d.vy = 0f
                if (d.vx != 0f || d.vy != 0f) moving = true

                // Wall bounce
                val minP = 0.04f + d.radius
                val maxP = 0.96f - d.radius
                if (d.x < minP) { d.x = minP; d.vx = -d.vx * 0.85f }
                if (d.x > maxP) { d.x = maxP; d.vx = -d.vx * 0.85f }
                if (d.y < minP) { d.y = minP; d.vy = -d.vy * 0.85f }
                if (d.y > maxP) { d.y = maxP; d.vy = -d.vy * 0.85f }

                // Pocket check
                for ((px, py) in pockets) {
                    if (hypot(d.x - px, d.y - py) < 0.065f) {
                        if (d.id == 0) {
                            d.x = 0.5f; d.y = 0.82f; d.vx = 0f; d.vy = 0f
                        } else {
                            d.pocketed = true
                            score += if (d.id == 1) 50 else 10
                        }
                    }
                }
            }

            // Circle-circle elastic collisions
            for (i in discs.indices) {
                val a = discs[i]
                if (a.pocketed) continue
                for (j in i + 1 until discs.size) {
                    val b = discs[j]
                    if (b.pocketed) continue
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy)
                    val minDist = a.radius + b.radius
                    if (dist > 0.0001f && dist < minDist) {
                        val nx = dx / dist
                        val ny = dy / dist
                        val overlap = (minDist - dist) * 0.5f
                        a.x -= nx * overlap; a.y -= ny * overlap
                        b.x += nx * overlap; b.y += ny * overlap
                        val dvx = a.vx - b.vx
                        val dvy = a.vy - b.vy
                        val rel = dvx * nx + dvy * ny
                        if (rel > 0f) {
                            val impulse = rel * 0.92f
                            a.vx -= impulse * nx; a.vy -= impulse * ny
                            b.vx += impulse * nx; b.vy += impulse * ny
                        }
                    }
                }
            }
            if (!moving && (discs[0].vx == 0f && discs[0].vy == 0f) && discs[0].y < 0.78f) {
                // Gently return striker to baseline after turn settles
                discs[0].x = 0.5f; discs[0].y = 0.82f
            }
            simTick++
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Score: $score", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            Button(onClick = { resetBoard() }, shape = RoundedCornerShape(10.dp)) { Text("Reset Board") }
        }
        Text("Pull back anywhere on the board and release to flick the blue striker!", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset -> dragStart = offset; dragCurrent = offset },
                        onDrag = { change, _ -> change.consume(); dragCurrent = change.position },
                        onDragEnd = {
                            val s = dragStart
                            val c = dragCurrent
                            if (s != null && c != null) {
                                val dx = (s.x - c.x) / size.width.toFloat()
                                val dy = (s.y - c.y) / size.height.toFloat()
                                discs[0].vx = (dx * 0.14f).coerceIn(-0.055f, 0.055f)
                                discs[0].vy = (dy * 0.14f).coerceIn(-0.055f, 0.055f)
                            }
                            dragStart = null; dragCurrent = null
                        },
                        onDragCancel = { dragStart = null; dragCurrent = null }
                    )
                },
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF1E293B),
            border = BorderStroke(6.dp, Color(0xFF334155))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val _t = simTick // observe state tick
                val w = size.width
                val h = size.height
                // 4 corner pockets
                listOf(0.06f to 0.06f, 0.94f to 0.06f, 0.06f to 0.94f, 0.94f to 0.94f).forEach { (px, py) ->
                    drawCircle(Color(0xFF090D14), radius = w * 0.058f, center = Offset(w * px, h * py))
                }
                // Baseline & center circle
                drawLine(Color.White.copy(alpha = 0.25f), Offset(w * 0.16f, h * 0.82f), Offset(w * 0.84f, h * 0.82f), strokeWidth = 3f)
                drawCircle(Color.White.copy(alpha = 0.18f), radius = w * 0.14f, center = Offset(w * 0.5f, h * 0.5f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f))
                // Aim line
                val ds = dragStart
                val dc = dragCurrent
                if (ds != null && dc != null) {
                    val strikerCenter = Offset(discs[0].x * w, discs[0].y * h)
                    drawLine(tokens.primaryAccent.copy(alpha = 0.85f), strikerCenter, strikerCenter + (ds - dc), strokeWidth = 5f)
                }
                // Discs
                discs.filter { !it.pocketed }.forEach { d ->
                    drawCircle(Color(d.colorHex), radius = w * d.radius, center = Offset(d.x * w, d.y * h))
                    drawCircle(Color.Black.copy(alpha = 0.28f), radius = w * d.radius, center = Offset(d.x * w, d.y * h), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f))
                }
                if (_t < 0) return@Canvas
            }
        }
    }
}
