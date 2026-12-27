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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.FlightGameEngine
import com.example.game.drawFlightWorld
import kotlinx.coroutines.isActive

private enum class ScreenPhase { MENU, PLAYING, PAUSED, CRASHED }

private val Ink = Color(0xFF102B3C)
private val Deep = Color(0xE916394B)
private val Cream = Color(0xFFFFF1D2)
private val Gold = Color(0xFFFFD18A)
private val Coral = Color(0xFFE77950)
private val Mist = Color(0xFFD4E9E7)

@Composable
fun GameScreen() {
    val context = LocalContext.current
    val view = LocalView.current
    val game = remember { FlightGameEngine() }
    var phase by remember { mutableStateOf(ScreenPhase.MENU) }
    var bestDistance by remember { mutableIntStateOf(loadBestDistance(context)) }
    var distance by remember { mutableIntStateOf(0) }
    var gates by remember { mutableIntStateOf(0) }
    var frame by remember { mutableLongStateOf(0L) }

    fun beginFlight() {
        game.start()
        distance = 0
        gates = 0
        phase = ScreenPhase.PLAYING
    }

    fun returnToMenu() {
        game.setHolding(false)
        phase = ScreenPhase.MENU
    }

    BackHandler(enabled = phase != ScreenPhase.MENU) {
        when (phase) {
            ScreenPhase.PLAYING -> {
                game.setHolding(false)
                phase = ScreenPhase.PAUSED
            }
            ScreenPhase.PAUSED, ScreenPhase.CRASHED -> returnToMenu()
            ScreenPhase.MENU -> Unit
        }
    }

    DisposableEffect(view, phase) {
        view.keepScreenOn = phase == ScreenPhase.PLAYING
        onDispose { view.keepScreenOn = false }
    }

    // Fixed 120 Hz physics with VSync rendering. A dropped frame cannot create a giant collision step.
    LaunchedEffect(phase) {
        if (phase == ScreenPhase.PLAYING) {
            var lastFrame = 0L
            var accumulator = 0f
            val fixedStep = 1f / 120f
            while (isActive) {
                var crashedThisFrame = false
                withFrameNanos { now ->
                    if (lastFrame != 0L) {
                        val elapsed = ((now - lastFrame) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        accumulator += elapsed
                        var steps = 0
                        while (accumulator >= fixedStep && steps < 6) {
                            game.update(fixedStep)
                            accumulator -= fixedStep
                            steps++
                            if (game.crashed) break
                        }
                    }
                    lastFrame = now
                    distance = game.distance.toInt()
                    gates = game.gatesCleared
                    frame = now
                    crashedThisFrame = game.crashed
                }
                if (crashedThisFrame) {
                    game.setHolding(false)
                    val result = game.distance.toInt()
                    if (result > bestDistance) {
                        bestDistance = result
                        saveBestDistance(context, result)
                    }
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    phase = ScreenPhase.CRASHED
                    break
                }
            }
        } else if (phase == ScreenPhase.CRASHED) {
            var lastFrame = 0L
            while (isActive && !game.crashAnimationFinished) {
                withFrameNanos { now ->
                    if (lastFrame != 0L) {
                        val dt = ((now - lastFrame) / 1_000_000_000f).coerceIn(0f, 1f / 30f)
                        game.update(dt)
                    }
                    lastFrame = now
                    frame = now
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .onSizeChanged { game.resize(it.width.toFloat(), it.height.toFloat()) }
            .pointerInput(phase) {
                if (phase == ScreenPhase.PLAYING) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        game.setHolding(true)
                        try {
                            do {
                                val event = awaitPointerEvent()
                            } while (event.changes.any { it.pressed })
                        } finally {
                            game.setHolding(false)
                        }
                    }
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION")
            frame
            drawFlightWorld(game)
        }

        when (phase) {
            ScreenPhase.MENU -> MenuScreen(bestDistance = bestDistance, onPlay = { beginFlight() })
            ScreenPhase.PLAYING -> {
                FlightHud(distance = distance, gates = gates, best = bestDistance, onPause = {
                    game.setHolding(false)
                    phase = ScreenPhase.PAUSED
                })
            }
            ScreenPhase.PAUSED -> FlightDialog(
                eyebrow = "TAKE A BREATHER",
                title = "FLIGHT PAUSED",
                detail = "Your route is waiting in the clouds.",
                primary = "RESUME FLIGHT",
                onPrimary = { phase = ScreenPhase.PLAYING },
                secondary = "RESTART",
                onSecondary = { beginFlight() },
                tertiary = "MAIN MENU",
                onTertiary = { returnToMenu() }
            )
            ScreenPhase.CRASHED -> FlightDialog(
                eyebrow = "THE JOURNEY ENDS",
                title = "YOU HIT AN OBSTACLE",
                detail = "${distance} m travelled   •   $gates gates cleared\nBEST  $bestDistance m",
                primary = "FLY AGAIN",
                onPrimary = { beginFlight() },
                secondary = "MAIN MENU",
                onSecondary = { returnToMenu() },
                tertiary = null,
                onTertiary = null
            )
        }
    }
}

@Composable
private fun MenuScreen(bestDistance: Int, onPlay: () -> Unit) {
    Box(
        Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 34.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "W I N D S P I R E",
                color = Cream,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(9.dp))
            Text(
                "A FLIGHT THROUGH THE UNKNOWN",
                color = Gold,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.2.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(34.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0x77204456),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x66D4E9E7))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 19.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("HOLD TO CLIMB", color = Cream, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.7.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("RELEASE TO DESCEND", color = Mist, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("DODGE THE GATES. STAY IN THE SKY.", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp, textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(30.dp))
            Button(
                onClick = onPlay,
                modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(29.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Coral, contentColor = Color.White)
            ) {
                Text("START FLIGHT", fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            }
            Spacer(Modifier.height(18.dp))
            Text("BEST DISTANCE", color = Mist.copy(alpha = 0.76f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(3.dp))
            Text("$bestDistance m", color = Cream, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(
            "ONE TOUCH. ONE FLIGHT. DON'T HIT ANYTHING.",
            modifier = Modifier.align(Alignment.BottomCenter),
            color = Mist.copy(alpha = 0.62f),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.15.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FlightHud(distance: Int, gates: Int, best: Int, onPause: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 24.dp)) {
        Row(
            modifier = Modifier.align(Alignment.TopStart),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            HudValue("DISTANCE", "$distance m")
            HudValue("GATES", gates.toString())
        }
        Column(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalAlignment = Alignment.End
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = Color(0x77304F60),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x66FFFFFF)),
                onClick = onPause
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Ⅱ", color = Cream, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(7.dp))
            Text("BEST $best m", color = Cream.copy(alpha = 0.88f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter),
            shape = RoundedCornerShape(18.dp),
            color = Color(0x66204456),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x44FFFFFF))
        ) {
            Text(
                "HOLD TO CLIMB     •     RELEASE TO DESCEND",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                color = Cream.copy(alpha = 0.9f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun HudValue(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(17.dp),
        color = Color(0x77304F60),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x55FFFFFF))
    ) {
        Column(Modifier.padding(horizontal = 13.dp, vertical = 8.dp)) {
            Text(label, color = Mist.copy(alpha = 0.8f), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Text(value, color = Cream, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun FlightDialog(
    eyebrow: String,
    title: String,
    detail: String,
    primary: String,
    onPrimary: () -> Unit,
    secondary: String,
    onSecondary: () -> Unit,
    tertiary: String?,
    onTertiary: (() -> Unit)?
) {
    Box(
        Modifier.fillMaxSize().background(Color(0x99071927)).padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Deep,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x66D4E9E7)),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 27.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(eyebrow, color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Spacer(Modifier.height(9.dp))
                Text(title, color = Cream, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(detail, color = Mist, fontSize = 13.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onPrimary,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Coral, contentColor = Color.White)
                ) {
                    Text(primary, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                }
                TextButton(onClick = onSecondary) {
                    Text(secondary, color = Gold, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                if (tertiary != null && onTertiary != null) {
                    TextButton(onClick = onTertiary) {
                        Text(tertiary, color = Mist.copy(alpha = 0.85f), fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }
            }
        }
    }
}

private fun loadBestDistance(context: Context): Int =
    context.getSharedPreferences("windspire_flight_v2", Context.MODE_PRIVATE).getInt("best_distance", 0)

private fun saveBestDistance(context: Context, value: Int) {
    context.getSharedPreferences("windspire_flight_v2", Context.MODE_PRIVATE)
        .edit().putInt("best_distance", value).apply()
}
