package com.example.game.ui

import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private enum class FlightPhase { MENU, PLAYING, PAUSED, CRASHED }

private data class FlightGate(
    var x: Float,
    val center: Float,
    val opening: Float,
    val seed: Float,
    var passed: Boolean = false
)

private data class FlightSpark(
    var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float
)

private class FlightSimulation {
    var width = 0f
    var height = 0f
    var planeX = 0f
    var planeY = 0f
    var velocityY = 0f
    var angle = 0f
    var time = 0f
    var distance = 0f
    var score = 0
    var speed = 0f
    var holding = false
    var crashed = false
    var shake = 0f
    var gateTimer = 0f
    var lastGapCenter = 0f
    var world = 0
    val gates = mutableListOf<FlightGate>()
    val sparks = mutableListOf<FlightSpark>()
    private val random = Random(System.nanoTime())

    fun resize(w: Float, h: Float) {
        if (w <= 0f || h <= 0f) return
        val first = width <= 0f || height <= 0f
        width = w
        height = h
        if (first) reset() else planeX = width * 0.265f
    }

    fun reset() {
        if (width <= 0f || height <= 0f) return
        planeX = width * 0.265f
        planeY = height * 0.46f
        velocityY = 0f
        angle = -3f
        time = 0f
        distance = 0f
        score = 0
        speed = width * 0.58f
        holding = false
        crashed = false
        shake = 0f
        gateTimer = 0.85f
        lastGapCenter = height * 0.49f
        world = 0
        gates.clear()
        sparks.clear()
        repeat(2) { spawnGate(width * (1.02f + it * 0.92f)) }
    }

    private fun spawnGate(x: Float) {
        val progress = (distance / 1800f).coerceIn(0f, 1f)
        val gap = height * (0.34f - progress * 0.055f)
        val safeTop = height * 0.24f + gap * 0.5f
        val safeBottom = height * 0.76f - gap * 0.5f
        val shift = height * (0.16f + progress * 0.045f)
        lastGapCenter = (lastGapCenter + (random.nextFloat() * 2f - 1f) * shift).coerceIn(safeTop, safeBottom)
        gates.add(FlightGate(x, lastGapCenter, gap, random.nextFloat() * 1000f))
    }

    fun update(rawDt: Float) {
        if (width <= 0f || height <= 0f) return
        val dt = rawDt.coerceIn(0f, 0.05f)
        if (dt <= 0f) return
        time += dt
        if (crashed) {
            val fading = sparks.iterator()
            while (fading.hasNext()) {
                val spark = fading.next()
                spark.life -= dt
                spark.x += spark.vx * dt
                spark.y += spark.vy * dt
                if (spark.life <= 0f) fading.remove()
            }
            shake = (shake - dt * 28f).coerceAtLeast(0f)
            return
        }
        val progress = (distance / 2200f).coerceIn(0f, 1f)
        speed = width * (0.58f + progress * 0.20f)
        velocityY += (if (holding) -height * 5.2f else height * 2.05f) * dt
        velocityY = velocityY.coerceIn(-height * 0.72f, height * 0.88f)
        planeY += velocityY * dt
        val targetAngle = (velocityY / (height * 0.72f) * 34f).coerceIn(-32f, 48f)
        angle += (targetAngle - angle) * min(1f, dt * 7.5f)
        distance += dt * (12f + progress * 8f)
        world = (distance / 480f).toInt() % 4

        gateTimer -= dt
        if (gateTimer <= 0f) {
            val lastX = gates.lastOrNull()?.x ?: width
            spawnGate(max(width + width * 0.12f, lastX + width * (0.82f - progress * 0.12f)))
            gateTimer = (1.25f - progress * 0.25f).coerceAtLeast(0.88f)
        }

        val gateWidth = (width * 0.19f).coerceIn(62f, 112f)
        val halfW = width * 0.045f
        val halfH = height * 0.018f
        val left = planeX - halfW
        val right = planeX + halfW
        val top = planeY - halfH
        val bottom = planeY + halfH

        val iterator = gates.iterator()
        while (iterator.hasNext()) {
            val gate = iterator.next()
            gate.x -= speed * dt
            val gapTop = gate.center - gate.opening * 0.5f
            val gapBottom = gate.center + gate.opening * 0.5f
            if (right > gate.x && left < gate.x + gateWidth && (top < gapTop || bottom > gapBottom)) {
                crash()
                return
            }
            if (!gate.passed && gate.x + gateWidth < planeX) {
                gate.passed = true
                score++
            }
            if (gate.x + gateWidth < -20f) iterator.remove()
        }

        if (planeY < halfH + height * 0.015f || planeY > height - halfH - height * 0.025f) {
            crash()
            return
        }

        if (holding && random.nextFloat() < dt * 18f) {
            sparks.add(FlightSpark(planeX - width * 0.055f, planeY, -speed * 0.16f, (random.nextFloat() - 0.5f) * height * 0.12f, 0.35f))
        }
        val sparkIterator = sparks.iterator()
        while (sparkIterator.hasNext()) {
            val spark = sparkIterator.next()
            spark.life -= dt
            spark.x += spark.vx * dt
            spark.y += spark.vy * dt
            if (spark.life <= 0f) sparkIterator.remove()
        }
        shake = (shake - dt * 28f).coerceAtLeast(0f)
    }

    private fun crash() {
        crashed = true
        holding = false
        shake = 12f
        repeat(22) {
            val a = random.nextFloat() * PI.toFloat() * 2f
            val v = height * (0.22f + random.nextFloat() * 0.42f)
            sparks.add(FlightSpark(planeX, planeY, cos(a) * v, sin(a) * v, 0.7f + random.nextFloat() * 0.5f))
        }
    }
}

private val SkyPalettes = listOf(
    listOf(Color(0xFF123D63), Color(0xFF55B9C4), Color(0xFFFFD18A)),
    listOf(Color(0xFF253B50), Color(0xFF8AAEB2), Color(0xFFE5D2A8)),
    listOf(Color(0xFF123D38), Color(0xFF6EAA83), Color(0xFFFFD58A)),
    listOf(Color(0xFF283A68), Color(0xFF8B9CC6), Color(0xFFFFC58C))
)

@Composable
fun GameScreen() {
    val context = LocalContext.current
    val view = LocalView.current
    val game = remember { FlightSimulation() }
    var phase by remember { mutableStateOf(FlightPhase.MENU) }
    var score by remember { mutableIntStateOf(0) }
    var best by remember { mutableIntStateOf(loadBest(context)) }
    var distance by remember { mutableIntStateOf(0) }
    var frame by remember { mutableLongStateOf(0L) }

    fun start() {
        game.reset()
        score = 0
        distance = 0
        phase = FlightPhase.PLAYING
    }
    fun menu() {
        game.holding = false
        phase = FlightPhase.MENU
    }

    BackHandler(enabled = phase != FlightPhase.MENU) {
        when (phase) {
            FlightPhase.PLAYING -> { game.holding = false; phase = FlightPhase.PAUSED }
            FlightPhase.PAUSED, FlightPhase.CRASHED -> menu()
            FlightPhase.MENU -> Unit
        }
    }

    LaunchedEffect(phase) {
        if (phase == FlightPhase.PLAYING || phase == FlightPhase.CRASHED) {
            var last = 0L
            var hudClock = 0f
            while (phase == FlightPhase.PLAYING || (phase == FlightPhase.CRASHED && game.sparks.isNotEmpty())) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        game.update(dt)
                        hudClock += dt
                        if (hudClock >= 0.12f) {
                            hudClock = 0f
                            score = game.score
                            distance = game.distance.toInt()
                        }
                        if (game.crashed) {
                            score = game.score
                            distance = game.distance.toInt()
                            if (score > best) {
                                best = score
                                saveBest(context, best)
                            }
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            phase = FlightPhase.CRASHED
                        }
                    }
                    last = now
                    frame = now
                }
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF153B57)).pointerInput(phase) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                if (phase == FlightPhase.PLAYING) {
                    game.holding = true
                    try {
                        do {
                            val event = awaitPointerEvent()
                        } while (event.changes.any { it.pressed })
                    } finally {
                        game.holding = false
                    }
                }
            }
        }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION")
            frame
            game.resize(size.width, size.height)
            drawFlightScene(game, phase)
        }

        when (phase) {
            FlightPhase.MENU -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(Modifier.height(20.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("W I N D S P I R E", color = Color(0xFFFFF1D2), fontSize = 31.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        Text("FLY THE OPEN SKY", color = Color(0xFFFFD58A), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("HOLD TO CLIMB", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("RELEASE TO DESCEND", color = Color(0xFFD5E9E9), fontSize = 12.sp, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = { start() },
                            modifier = Modifier.fillMaxWidth().height(58.dp),
                            shape = RoundedCornerShape(30.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE77B4F), contentColor = Color.White)
                        ) {
                            Text("START FLIGHT", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                        }
                        Spacer(Modifier.height(18.dp))
                        Text("BEST FLIGHT     $best GATES", color = Color(0xFFFFE4B3), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    }
                }
            }
            FlightPhase.PLAYING -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text("GATES", color = Color(0xFFDAF3F0), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text(score.toString(), color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Black)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("$distance m", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("BEST $best", color = Color(0xFFFFE0A8), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 92.dp, end = 20.dp).size(42.dp),
                    shape = CircleShape,
                    color = Color(0x66305269),
                    onClick = { game.holding = false; phase = FlightPhase.PAUSED }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Ⅱ", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    "HOLD TO CLIMB  •  RELEASE TO DESCEND",
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp),
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }
            FlightPhase.PAUSED -> FlightModal(
                title = "FLIGHT PAUSED",
                subtitle = "Take a breath. The sky is waiting.",
                primary = "RESUME",
                onPrimary = { phase = FlightPhase.PLAYING },
                secondary = "RESTART",
                onSecondary = { start() },
                onMenu = { menu() }
            )
            FlightPhase.CRASHED -> FlightModal(
                title = "FLIGHT ENDED",
                subtitle = "$score gates cleared   •   $distance m travelled",
                primary = "FLY AGAIN",
                onPrimary = { start() },
                secondary = "MAIN MENU",
                onSecondary = { menu() },
                onMenu = null
            )
        }
    }
}

@Composable
private fun FlightModal(
    title: String,
    subtitle: String,
    primary: String,
    onPrimary: () -> Unit,
    secondary: String,
    onSecondary: () -> Unit,
    onMenu: (() -> Unit)?
) {
    Box(Modifier.fillMaxSize().background(Color(0x99091D2D)), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xF01A3C50),
            tonalElevation = 8.dp
        ) {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, color = Color(0xFFFFF1D2), fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(10.dp))
                Text(subtitle, color = Color(0xFFD4E9E7), fontSize = 13.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onPrimary,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE77B4F))
                ) {
                    Text(primary, color = Color.White, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onSecondary) {
                    Text(secondary, color = Color(0xFFFFD58A), fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                if (onMenu != null) {
                    TextButton(onClick = onMenu) { Text("MAIN MENU", color = Color(0xFFB8D3D4), fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

private fun loadBest(context: Context): Int =
    context.getSharedPreferences("windspire_flight", Context.MODE_PRIVATE).getInt("best_gates", 0)

private fun saveBest(context: Context, value: Int) {
    context.getSharedPreferences("windspire_flight", Context.MODE_PRIVATE)
        .edit().putInt("best_gates", value).apply()
}

private fun DrawScope.drawFlightScene(game: FlightSimulation, phase: FlightPhase) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val palette = SkyPalettes[game.world.coerceIn(0, 3)]
    drawRect(Brush.verticalGradient(listOf(palette[0], palette[1], palette[2]), 0f, h))
    val sunX = w * 0.73f
    val sunY = h * 0.20f
    drawCircle(Color(0x33FFF1CF), h * 0.105f, Offset(sunX, sunY))
    drawCircle(Color(0xAAFFF0C9), h * 0.052f, Offset(sunX, sunY))

    for (i in 0..5) {
        val x = ((i * w * 0.27f - game.time * w * 0.025f) % (w * 1.45f) + w * 1.45f) % (w * 1.45f) - w * 0.18f
        val y = h * (0.19f + (i % 3) * 0.105f)
        drawCloud(x, y, w * (0.13f + (i % 2) * 0.035f), Color(0x55F4FFFF))
    }
    for (layer in 0..2) {
        val baseY = h * (0.69f + layer * 0.085f)
        val path = Path().apply {
            moveTo(0f, h)
            lineTo(0f, baseY)
            for (i in 0..8) {
                val x = w * i / 8f
                val peak = baseY - h * (0.09f + ((i * 7 + layer * 3) % 5) * 0.025f)
                lineTo(x, peak)
                lineTo(x + w / 16f, baseY + h * 0.015f)
            }
            lineTo(w, h)
            close()
        }
        drawPath(path, when (layer) {
            0 -> Color(0x553C7180)
            1 -> Color(0x77406B68)
            else -> Color(0xAA193E43)
        })
    }

    for (i in 0..3) {
        val x = ((i * w * 0.42f - game.time * game.speed * 0.12f) % (w * 1.55f) + w * 1.55f) % (w * 1.55f) - w * 0.18f
        val y = h * (0.52f + (i % 2) * 0.10f)
        drawFloatingIsland(x, y, w * 0.20f, h * 0.055f, Color(0xAA315D59))
    }

    val shakeX = if (game.shake > 0f) sin(game.time * 90f) * game.shake else 0f
    val gateWidth = (w * 0.19f).coerceIn(62f, 112f)
    game.gates.forEach { drawObstacleGate(it.x + shakeX, it.center, it.opening, gateWidth, h, it.seed, game.time) }
    game.sparks.forEach {
        val alpha = (it.life / 0.8f).coerceIn(0f, 1f)
        drawCircle(Color(0xFFFFE0A0).copy(alpha = alpha), 2.5f + alpha * 3f, Offset(it.x, it.y))
    }
    if (phase != FlightPhase.CRASHED || game.sparks.isEmpty()) {
        drawAirplane(game.planeX + shakeX, game.planeY, game.angle, w, h, game.time)
    }
}

private fun DrawScope.drawCloud(x: Float, y: Float, width: Float, color: Color) {
    val r = width * 0.22f
    drawOval(color, Offset(x, y), Size(width, r * 1.05f))
    drawCircle(color, r * 0.95f, Offset(x + width * 0.27f, y - r * 0.22f))
    drawCircle(color, r * 1.2f, Offset(x + width * 0.52f, y - r * 0.32f))
    drawCircle(color, r * 0.82f, Offset(x + width * 0.76f, y - r * 0.08f))
}

private fun DrawScope.drawFloatingIsland(x: Float, y: Float, width: Float, height: Float, color: Color) {
    val top = Path().apply {
        moveTo(x, y)
        cubicTo(x + width * 0.18f, y - height * 0.55f, x + width * 0.76f, y - height * 0.48f, x + width, y)
        cubicTo(x + width * 0.78f, y + height * 0.30f, x + width * 0.24f, y + height * 0.32f, x, y)
        close()
    }
    drawPath(top, color)
    val rock = Path().apply {
        moveTo(x + width * 0.16f, y + height * 0.12f)
        lineTo(x + width * 0.84f, y + height * 0.12f)
        lineTo(x + width * 0.62f, y + height * 1.3f)
        lineTo(x + width * 0.48f, y + height * 1.62f)
        lineTo(x + width * 0.30f, y + height * 1.18f)
        close()
    }
    drawPath(rock, Color(0x88304C50))
}

private fun DrawScope.drawObstacleGate(x: Float, center: Float, opening: Float, width: Float, height: Float, seed: Float, time: Float) {
    val topEnd = center - opening * 0.5f
    val bottomStart = center + opening * 0.5f
    val rock = Brush.horizontalGradient(listOf(Color(0xFF183C42), Color(0xFF426B61), Color(0xFF1A4248)), x, x + width)
    val highlight = Color(0xFF91A88A)
    val topPath = Path().apply {
        moveTo(x, 0f); lineTo(x + width, 0f); lineTo(x + width, topEnd - height * 0.012f)
        lineTo(x + width * 0.84f, topEnd - height * 0.018f)
        lineTo(x + width * 0.69f, topEnd + height * 0.008f)
        lineTo(x + width * 0.51f, topEnd - height * 0.014f)
        lineTo(x + width * 0.32f, topEnd + height * 0.006f)
        lineTo(x + width * 0.15f, topEnd - height * 0.012f)
        lineTo(x, topEnd + height * 0.004f); close()
    }
    val bottomPath = Path().apply {
        moveTo(x, height); lineTo(x + width, height); lineTo(x + width, bottomStart + height * 0.012f)
        lineTo(x + width * 0.82f, bottomStart - height * 0.006f)
        lineTo(x + width * 0.65f, bottomStart + height * 0.015f)
        lineTo(x + width * 0.47f, bottomStart - height * 0.008f)
        lineTo(x + width * 0.28f, bottomStart + height * 0.012f)
        lineTo(x + width * 0.12f, bottomStart - height * 0.004f)
        lineTo(x, bottomStart + height * 0.01f); close()
    }
    drawPath(topPath, rock)
    drawPath(bottomPath, rock)
    drawLine(highlight.copy(alpha = 0.55f), Offset(x + width * 0.08f, topEnd - 5f), Offset(x + width * 0.88f, topEnd - 5f), width = 3f, cap = StrokeCap.Round)
    drawLine(highlight.copy(alpha = 0.45f), Offset(x + width * 0.12f, bottomStart + 6f), Offset(x + width * 0.9f, bottomStart + 6f), width = 3f, cap = StrokeCap.Round)
    val treeY = topEnd - height * 0.035f
    for (i in 0..2) {
        val tx = x + width * (0.18f + i * 0.30f)
        val th = height * (0.025f + ((seed.toInt() + i) % 3) * 0.006f)
        drawLine(Color(0xFF493E31), Offset(tx, treeY), Offset(tx, treeY - th), width = 3.5f, cap = StrokeCap.Round)
        drawCircle(Color(0xFF326B4C), th * 0.52f, Offset(tx, treeY - th))
        drawCircle(Color(0xFF6C9C63), th * 0.32f, Offset(tx - th * 0.3f, treeY - th * 1.1f))
    }
    val vineX = x + width * (0.22f + (seed % 4f) * 0.12f)
    drawLine(Color(0xFF78945B), Offset(vineX, 0f), Offset(vineX + sin(time * 1.5f + seed) * 5f, min(topEnd - 12f, height * 0.19f)), width = 2f, cap = StrokeCap.Round)
}

private fun DrawScope.drawAirplane(x: Float, y: Float, angle: Float, width: Float, height: Float, time: Float) {
    val planeW = (width * 0.13f).coerceIn(58f, 92f)
    val planeH = planeW * 0.54f
    rotate(angle, Offset(x, y)) {
        drawOval(Color(0x33FFFFFF), Offset(x - planeW * 0.58f, y - planeH * 0.42f), Size(planeW * 1.15f, planeH * 0.85f))
        val wing = Path().apply {
            moveTo(x - planeW * 0.18f, y - planeH * 0.02f)
            lineTo(x + planeW * 0.22f, y - planeH * 0.70f)
            lineTo(x + planeW * 0.40f, y - planeH * 0.72f)
            lineTo(x + planeW * 0.30f, y - planeH * 0.04f)
            lineTo(x + planeW * 0.48f, y + planeH * 0.13f)
            lineTo(x + planeW * 0.34f, y + planeH * 0.29f)
            lineTo(x - planeW * 0.18f, y + planeH * 0.15f)
            close()
        }
        drawPath(wing, Color(0xFFB74F35))
        val body = Path().apply {
            moveTo(x - planeW * 0.58f, y)
            cubicTo(x - planeW * 0.22f, y - planeH * 0.31f, x + planeW * 0.30f, y - planeH * 0.25f, x + planeW * 0.57f, y - planeH * 0.02f)
            cubicTo(x + planeW * 0.35f, y + planeH * 0.24f, x - planeW * 0.24f, y + planeH * 0.25f, x - planeW * 0.58f, y)
            close()
        }
        drawPath(body, Brush.verticalGradient(listOf(Color(0xFFFFE8B6), Color(0xFFE5A85F)), y - planeH * 0.3f, y + planeH * 0.3f))
        drawPath(Path().apply {
            moveTo(x - planeW * 0.43f, y - planeH * 0.02f)
            lineTo(x - planeW * 0.61f, y - planeH * 0.39f)
            lineTo(x - planeW * 0.40f, y - planeH * 0.34f)
            lineTo(x - planeW * 0.19f, y - planeH * 0.02f)
            close()
        }, Color(0xFFB84F37))
        drawCircle(Color(0xFF24495A), planeH * 0.16f, Offset(x + planeW * 0.25f, y - planeH * 0.055f))
        drawCircle(Color(0xFFBCE3E3), planeH * 0.075f, Offset(x + planeW * 0.28f, y - planeH * 0.09f))
        val propX = x + planeW * 0.58f
        drawLine(Color(0xFF573D2B), Offset(propX, y - planeH * 0.44f), Offset(propX, y + planeH * 0.44f), width = 3f, cap = StrokeCap.Round)
        val propAngle = sin(time * 38f) * planeH * 0.32f
        drawLine(Color(0xFFFFF2D2), Offset(propX - propAngle, y - planeH * 0.36f), Offset(propX + propAngle, y + planeH * 0.36f), width = 3f, cap = StrokeCap.Round)
    }
}
