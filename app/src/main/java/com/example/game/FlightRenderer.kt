package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin

private data class SkyPalette(
    val top: Color,
    val horizon: Color,
    val glow: Color,
    val far: Color,
    val near: Color,
    val rock: Color,
    val rockLight: Color,
    val accent: Color
)

private val palettes = listOf(
    SkyPalette(Color(0xFF123D61), Color(0xFF55B8BD), Color(0xFFFFD49B), Color(0xFF467D8B), Color(0xFF1D5260), Color(0xFF294C52), Color(0xFF789B91), Color(0xFFFFD18A)),
    SkyPalette(Color(0xFF263D55), Color(0xFF8EADB2), Color(0xFFEED5AA), Color(0xFF607D83), Color(0xFF304F59), Color(0xFF35444B), Color(0xFF9A9A83), Color(0xFFE9C78D)),
    SkyPalette(Color(0xFF123E37), Color(0xFF6DA77C), Color(0xFFFFD58C), Color(0xFF3E8067), Color(0xFF174D3F), Color(0xFF29483E), Color(0xFF83A66D), Color(0xFFD9E49A)),
    SkyPalette(Color(0xFF283A68), Color(0xFF9CA9CB), Color(0xFFFFC68D), Color(0xFF687CA4), Color(0xFF354B75), Color(0xFF3E4966), Color(0xFFA4A0A0), Color(0xFFFFD89B))
)

fun DrawScope.drawFlightWorld(game: FlightGameEngine) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val p = palettes[game.world.coerceIn(0, palettes.lastIndex)]
    val shakeX = if (game.shake > 0f) sin(game.elapsed * 91f) * game.shake else 0f
    val shakeY = if (game.shake > 0f) cos(game.elapsed * 79f) * game.shake * 0.55f else 0f

    drawRect(Brush.verticalGradient(listOf(p.top, p.horizon, p.glow), 0f, h))
    val sun = Offset(w * 0.76f, h * 0.19f)
    drawCircle(p.glow.copy(alpha = 0.12f), h * 0.14f, sun)
    drawCircle(p.glow.copy(alpha = 0.25f), h * 0.075f, sun)
    drawCircle(p.glow.copy(alpha = 0.94f), h * 0.042f, sun)

    // Three parallax cloud bands keep the world moving even between hazards.
    for (i in 0..7) {
        val band = i % 3
        val speed = listOf(0.035f, 0.075f, 0.13f)[band]
        val span = w * 1.5f
        val x = ((i * w * 0.235f - game.elapsed * game.speed * speed) % span + span) % span - w * 0.18f
        val y = h * (0.18f + (i % 4) * 0.095f)
        val cw = w * (0.16f + (i % 3) * 0.025f)
        drawCloud(x, y, cw, Color.White.copy(alpha = 0.12f + band * 0.035f))
    }

    // Distant mountain silhouettes.
    for (layer in 0..2) {
        val base = h * (0.68f + layer * 0.075f)
        val drift = game.elapsed * game.speed * (0.025f + layer * 0.035f)
        val path = Path().apply {
            moveTo(0f, h)
            lineTo(0f, base)
            for (i in 0..10) {
                val x = i * w / 10f
                val wave = sin(i * 2.1f + layer * 1.7f)
                val peak = base - h * (0.075f + ((i * 7 + layer * 3) % 5) * 0.025f)
                lineTo(x - drift % (w / 10f), peak + wave * h * 0.018f)
                lineTo(x + w / 20f, base + h * 0.012f)
            }
            lineTo(w, h)
            close()
        }
        drawPath(path, when (layer) {
            0 -> p.far.copy(alpha = 0.34f)
            1 -> p.near.copy(alpha = 0.56f)
            else -> p.near.copy(alpha = 0.92f)
        })
    }

    // Foreground gameplay objects.
    game.hazards.forEach { hazard ->
        val x = hazard.x + shakeX
        val gapCenter = game.currentGapCenter(hazard)
        val gapTop = gapCenter - hazard.gapHeight * 0.5f
        val gapBottom = gapCenter + hazard.gapHeight * 0.5f
        drawHazardColumn(x, 0f, hazard.width, gapTop, hazard.style, true, p, game.elapsed)
        drawHazardColumn(x, gapBottom, hazard.width, h - gapBottom, hazard.style, false, p, game.elapsed)
        // Small warning glints on the edges make the safe corridor readable at speed.
        drawLine(p.accent.copy(alpha = 0.34f), Offset(x + 5f, gapTop), Offset(x + hazard.width - 5f, gapTop), 2f, cap = StrokeCap.Round)
        drawLine(p.accent.copy(alpha = 0.34f), Offset(x + 5f, gapBottom), Offset(x + hazard.width - 5f, gapBottom), 2f, cap = StrokeCap.Round)
    }

    game.particles.forEach { particle ->
        val alpha = (particle.life / 0.7f).coerceIn(0f, 1f)
        drawCircle(Color(particle.tint).copy(alpha = alpha), particle.size * alpha, Offset(particle.x + shakeX, particle.y + shakeY))
    }

    if (!game.crashed || game.particles.isEmpty()) {
        drawAirplane(game.playerX + shakeX, game.playerY + shakeY, game.angle, w, game.elapsed, game.holding)
    }

    // Soft bottom haze frames the play area without hiding collision boundaries.
    drawRect(
        Brush.verticalGradient(listOf(Color.Transparent, p.near.copy(alpha = 0.20f)), startY = h * 0.78f, endY = h),
        topLeft = Offset.Zero,
        size = Size(w, h)
    )
}

private fun DrawScope.drawCloud(x: Float, y: Float, width: Float, tint: Color) {
    val r = width * 0.21f
    drawOval(tint, Offset(x, y), Size(width, r * 0.78f))
    drawCircle(tint, r * 0.86f, Offset(x + width * 0.25f, y - r * 0.2f))
    drawCircle(tint, r * 1.16f, Offset(x + width * 0.52f, y - r * 0.38f))
    drawCircle(tint, r * 0.82f, Offset(x + width * 0.78f, y - r * 0.08f))
}

private fun DrawScope.drawHazardColumn(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    style: HazardStyle,
    fromTop: Boolean,
    palette: SkyPalette,
    time: Float
) {
    if (height <= 0f) return
    val body = Path().apply {
        if (fromTop) {
            moveTo(x, y)
            lineTo(x + width, y)
            lineTo(x + width, height - height * 0.025f)
            lineTo(x + width * 0.82f, height - height * 0.055f)
            lineTo(x + width * 0.66f, height + height * 0.005f)
            lineTo(x + width * 0.48f, height - height * 0.035f)
            lineTo(x + width * 0.29f, height + height * 0.008f)
            lineTo(x + width * 0.13f, height - height * 0.045f)
            lineTo(x, height - height * 0.018f)
        } else {
            moveTo(x, y + height)
            lineTo(x + width, y + height)
            lineTo(x + width, y + height * 0.035f)
            lineTo(x + width * 0.82f, y + height * 0.065f)
            lineTo(x + width * 0.65f, y - height * 0.005f)
            lineTo(x + width * 0.47f, y + height * 0.04f)
            lineTo(x + width * 0.28f, y - height * 0.008f)
            lineTo(x + width * 0.12f, y + height * 0.05f)
            lineTo(x, y + height * 0.02f)
        }
        close()
    }
    val endY = if (fromTop) y + height else y + height
    drawPath(
        body,
        Brush.horizontalGradient(
            listOf(palette.rock.copy(alpha = 0.96f), palette.rockLight.copy(alpha = 0.96f), palette.rock.copy(alpha = 0.98f)),
            x, x + width
        )
    )
    drawPath(body, palette.top.copy(alpha = 0.25f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))

    val edgeY = if (fromTop) y + height - 3f else y + 3f
    drawLine(palette.glow.copy(alpha = 0.45f), Offset(x + width * 0.12f, edgeY), Offset(x + width * 0.88f, edgeY), 3f, cap = StrokeCap.Round)

    when (style) {
        HazardStyle.STONE -> {
            for (i in 0..3) {
                val fx = x + width * (0.18f + i * 0.19f)
                val fy = if (fromTop) y + height * (0.28f + (i % 2) * 0.12f) else y + height * (0.64f - (i % 2) * 0.12f)
                drawLine(palette.rockLight.copy(alpha = 0.26f), Offset(fx, fy), Offset(fx + width * 0.12f, fy + height * 0.035f), 2f)
            }
        }
        HazardStyle.THORN -> {
            val baseY = if (fromTop) y + height else y
            for (i in 0..4) {
                val tx = x + width * (0.12f + i * 0.19f)
                val direction = if (fromTop) 1f else -1f
                val spike = Path().apply {
                    moveTo(tx - width * 0.07f, baseY)
                    lineTo(tx, baseY + direction * (width * 0.20f))
                    lineTo(tx + width * 0.07f, baseY)
                    close()
                }
                drawPath(spike, palette.near)
            }
        }
        HazardStyle.RUIN -> {
            val bandCount = (height / 95f).toInt().coerceIn(1, 5)
            for (i in 0 until bandCount) {
                val fy = if (fromTop) y + height * (0.35f + i * 0.12f) else y + height * (0.65f - i * 0.12f)
                drawLine(palette.glow.copy(alpha = 0.22f), Offset(x + width * 0.16f, fy), Offset(x + width * 0.84f, fy), 3f)
            }
            drawCircle(palette.accent.copy(alpha = 0.42f), width * 0.055f, Offset(x + width * 0.5f, if (fromTop) endY - 18f else y + 18f))
        }
        HazardStyle.CRYSTAL -> {
            val sparkleX = x + width * (0.22f + (sin(time * 2f + x) * 0.5f + 0.5f) * 0.56f)
            val sparkleY = if (fromTop) y + height * 0.78f else y + height * 0.22f
            drawCircle(palette.accent.copy(alpha = 0.8f), 3.5f, Offset(sparkleX, sparkleY))
            drawLine(palette.accent.copy(alpha = 0.4f), Offset(sparkleX - 7f, sparkleY), Offset(sparkleX + 7f, sparkleY), 1.5f)
            drawLine(palette.accent.copy(alpha = 0.4f), Offset(sparkleX, sparkleY - 7f), Offset(sparkleX, sparkleY + 7f), 1.5f)
        }
    }
}

private fun DrawScope.drawAirplane(x: Float, y: Float, angle: Float, screenWidth: Float, time: Float, holding: Boolean) {
    val planeW = (screenWidth * 0.145f).coerceIn(58f, 94f)
    val planeH = planeW * 0.55f
    rotate(angle, Offset(x, y)) {
        if (holding) {
            drawOval(Color(0x33FFE2A8), Offset(x - planeW * 0.78f, y - planeH * 0.56f), Size(planeW * 1.5f, planeH * 1.1f))
        }
        // Rear stabilizer and lower wing.
        val tail = Path().apply {
            moveTo(x - planeW * 0.48f, y)
            lineTo(x - planeW * 0.66f, y - planeH * 0.35f)
            lineTo(x - planeW * 0.40f, y - planeH * 0.26f)
            lineTo(x - planeW * 0.20f, y)
            close()
        }
        drawPath(tail, Color(0xFFB94F39))
        val wing = Path().apply {
            moveTo(x - planeW * 0.16f, y - planeH * 0.02f)
            lineTo(x + planeW * 0.10f, y - planeH * 0.82f)
            lineTo(x + planeW * 0.34f, y - planeH * 0.77f)
            lineTo(x + planeW * 0.31f, y - planeH * 0.02f)
            lineTo(x + planeW * 0.48f, y + planeH * 0.22f)
            lineTo(x + planeW * 0.30f, y + planeH * 0.35f)
            lineTo(x - planeW * 0.18f, y + planeH * 0.14f)
            close()
        }
        drawPath(wing, Color(0xFFB95B3E))
        val fuselage = Path().apply {
            moveTo(x - planeW * 0.61f, y + planeH * 0.02f)
            cubicTo(x - planeW * 0.31f, y - planeH * 0.34f, x + planeW * 0.28f, y - planeH * 0.30f, x + planeW * 0.59f, y - planeH * 0.015f)
            cubicTo(x + planeW * 0.34f, y + planeH * 0.27f, x - planeW * 0.28f, y + planeH * 0.27f, x - planeW * 0.61f, y + planeH * 0.02f)
            close()
        }
        drawPath(fuselage, Brush.verticalGradient(listOf(Color(0xFFFFF0CF), Color(0xFFE4A65F)), y - planeH * 0.34f, y + planeH * 0.3f))
        drawPath(fuselage, Color(0xFF754B37).copy(alpha = 0.55f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f))
        drawCircle(Color(0xFF244B5B), planeH * 0.16f, Offset(x + planeW * 0.24f, y - planeH * 0.055f))
        drawCircle(Color(0xFFBFE9E8), planeH * 0.075f, Offset(x + planeW * 0.27f, y - planeH * 0.09f))
        val propX = x + planeW * 0.59f
        val blade = sin(time * 42f) * planeH * 0.36f
        drawLine(Color(0xFF59412F), Offset(propX, y - planeH * 0.43f), Offset(propX, y + planeH * 0.43f), 3f, cap = StrokeCap.Round)
        drawLine(Color(0xFFFFF4D9), Offset(propX - blade, y - planeH * 0.34f), Offset(propX + blade, y + planeH * 0.34f), 3f, cap = StrokeCap.Round)
    }
}
