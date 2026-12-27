package com.example.game.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.game.engine.GameEngine
import com.example.game.model.Bird
import com.example.game.model.CloudPuff
import com.example.game.model.DistantSpire
import com.example.game.model.Particle
import com.example.game.model.ParticleKind
import com.example.game.model.StarCollectible
import com.example.game.model.VIRTUAL_HEIGHT
import com.example.game.model.WorldTheme
import com.example.game.render.AirplaneRenderer.drawAirplane
import com.example.game.render.ObstacleRenderer.drawObstacle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full multi-layer painterly world renderer with sub-pixel smooth mirror-tiled parallax,
 * zero-allocation scratch paths, dynamic crossfades, animated sunbeams, clouds, distant spires,
 * flocking birds, obstacles, stars, airplane, trails, particles, and atmospheric fog.
 */
object WorldRenderer {
    private val beamPath = Path()
    private val spirePath = Path()
    private val birdPath = Path()
    private val starPath = Path()

    private val strokeBird = Stroke(width = 2.4f, cap = StrokeCap.Round)
    private val strokeStar = Stroke(width = 2.0f)
    private val vignetteEdge = Color(0x2E061E2C)
    private val starOutline = Color(0xFF945E14)
    private val starHaloInner = Color(0xAAFFE480)
    private val starHaloOuter = Color(0x00FFE480)
    private val starGradColors = listOf(Color(0xFFFFFFFF), Color(0xFFFFD859), Color(0xFFE09128))
    private val distantWfColors = listOf(Color(0x66FFFFFF), Color.Transparent)

    fun DrawScope.renderWorld(
        engine: GameEngine,
        backdrops: Map<WorldTheme, ImageBitmap>
    ) {
        val scale = size.height / VIRTUAL_HEIGHT
        val vw = engine.virtualWidth
        val t = engine.elapsedTime
        val cur = engine.currentWorld
        val prev = engine.previousWorld
        val blend = engine.worldBlend

        val shakeX = if (engine.screenShake > 0.2f) sin(t * 72f) * engine.screenShake else 0f
        val shakeY = if (engine.screenShake > 0.2f) cos(t * 63f) * engine.screenShake * 0.7f else 0f

        withTransform({
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            translate(left = shakeX, top = shakeY)
        }) {
            // LAYER 0: Sky fallback gradient + sub-pixel smooth seamless parallax backdrops
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(cur.skyTintTop, cur.skyTintBottom),
                    startY = 0f,
                    endY = VIRTUAL_HEIGHT
                ),
                size = Size(vw + 60f, VIRTUAL_HEIGHT + 60f),
                topLeft = Offset(-30f, -30f)
            )

            if (blend < 1f && prev != cur) {
                backdrops[prev]?.let { drawSeamlessBackdrop(it, engine.scrollX * 0.14f, vw, 1f) }
                backdrops[cur]?.let { drawSeamlessBackdrop(it, engine.scrollX * 0.14f, vw, blend) }
            } else {
                backdrops[cur]?.let { drawSeamlessBackdrop(it, engine.scrollX * 0.14f, vw, 1f) }
            }

            // Soft atmospheric veil so foreground obstacles & terracotta plane pop effortlessly
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        cur.skyTintTop.copy(alpha = 0.08f),
                        cur.fogColor.copy(alpha = 0.16f),
                        cur.fogColor.copy(alpha = 0.42f)
                    ),
                    startY = 0f,
                    endY = VIRTUAL_HEIGHT
                ),
                size = Size(vw, VIRTUAL_HEIGHT)
            )

            // LAYER 1: Diagonal golden sunbeams gently breathing
            drawSunbeams(vw, cur, t)

            // LAYER 2: Far parallax clouds
            val clouds = engine.clouds
            for (i in 0 until clouds.size) {
                val c = clouds[i]
                if (c.layer == 0 && c.x > -240f && c.x < vw + 260f) drawCloud(c, cur)
            }

            // LAYER 3: Distant misty floating spires with shimmering waterfall threads
            val spires = engine.distantSpires
            for (i in 0 until spires.size) {
                val sp = spires[i]
                if (sp.x + sp.width > -40f && sp.x < vw + 80f) drawDistantSpire(sp, cur, t)
            }

            // LAYER 4: Flocking white birds gliding in distance
            val birds = engine.birds
            for (i in 0 until birds.size) {
                val b = birds[i]
                if (b.x > -40f && b.x < vw + 40f) drawBird(b, cur, t)
            }

            // LAYER 5: Midground parallax clouds
            for (i in 0 until clouds.size) {
                val c = clouds[i]
                if (c.layer == 1 && c.x > -240f && c.x < vw + 260f) drawCloud(c, cur)
            }

            // LAYER 6: Gameplay Obstacles
            val obstacles = engine.obstacles
            for (i in 0 until obstacles.size) {
                val obs = obstacles[i]
                if (obs.x + obs.width > -60f && obs.x < vw + 80f) {
                    drawObstacle(obs, t)
                }
            }

            // LAYER 7: Collectible Golden Aether Stars
            val stars = engine.stars
            for (i in 0 until stars.size) {
                val star = stars[i]
                if (!star.collected && star.x > -60f && star.x < vw + 60f) {
                    drawStar(star, t)
                }
            }

            // LAYER 8: Ribbon wingtip trail behind airplane
            drawAirplaneTrail(engine)

            // LAYER 9: Background exhaust, mist & pollen particles
            val particles = engine.particles
            for (i in 0 until particles.size) {
                val p = particles[i]
                if (p.kind == ParticleKind.EXHAUST || p.kind == ParticleKind.WATER_MIST || p.kind == ParticleKind.POLLEN) {
                    drawParticle(p)
                }
            }

            // LAYER 10: The Windspire Adventure Airplane
            drawAirplane(
                x = engine.planeX,
                y = engine.planeY,
                angleDeg = engine.planeAngleDeg,
                propellerPhase = engine.propellerPhase,
                elapsedTime = t,
                isClimbing = engine.isClimbing,
                scale = 1.06f * engine.entityScale
            )

            // Foreground impact / sparkle / wind burst particles
            for (i in 0 until particles.size) {
                val p = particles[i]
                if (p.kind != ParticleKind.EXHAUST && p.kind != ParticleKind.WATER_MIST && p.kind != ParticleKind.POLLEN) {
                    drawParticle(p)
                }
            }

            // LAYER 11: Soft low mist cloud floor & foreground wisps
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, cur.cloudHighlight.copy(alpha = 0.58f), cur.cloudHighlight.copy(alpha = 0.85f)),
                    startY = VIRTUAL_HEIGHT - 125f,
                    endY = VIRTUAL_HEIGHT + 20f
                ),
                topLeft = Offset(-20f, VIRTUAL_HEIGHT - 125f),
                size = Size(vw + 40f, 155f)
            )
            for (i in 0 until clouds.size) {
                val c = clouds[i]
                if (c.layer == 2 && c.x > -300f && c.x < vw + 300f) drawCloud(c, cur, alphaMult = 0.62f)
            }

            // Subtle cinematic corner vignette
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, vignetteEdge),
                    center = Offset(vw * 0.5f, VIRTUAL_HEIGHT * 0.46f),
                    radius = (vw * 0.72f).coerceAtLeast(620f)
                ),
                size = Size(vw, VIRTUAL_HEIGHT)
            )
        }
    }

    /**
     * Sub-pixel smooth mirror-tiled horizontal scrolling with zero hard edge seam or integer jitter.
     */
    private fun DrawScope.drawSeamlessBackdrop(
        bitmap: ImageBitmap,
        scrollPx: Float,
        virtualWidth: Float,
        alpha: Float
    ) {
        val aspect = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
        val tileW = (VIRTUAL_HEIGHT * aspect).coerceAtLeast(100f)
        val dstW = tileW.toInt() + 3
        val dstH = VIRTUAL_HEIGHT.toInt() + 3
        val cycleW = tileW * 2f
        val offset = ((scrollPx % cycleW) + cycleW) % cycleW

        var drawX = -offset
        var tileIndex = 0
        while (drawX < virtualWidth + tileW) {
            val isMirrored = (tileIndex and 1) == 1
            if (isMirrored) {
                withTransform({
                    translate(left = drawX + tileW, top = 0f)
                    scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
                }) {
                    drawImage(
                        image = bitmap,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(bitmap.width, bitmap.height),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(dstW, dstH),
                        alpha = alpha,
                        filterQuality = FilterQuality.Low
                    )
                }
            } else {
                withTransform({
                    translate(left = drawX, top = 0f)
                }) {
                    drawImage(
                        image = bitmap,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(bitmap.width, bitmap.height),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(dstW, dstH),
                        alpha = alpha,
                        filterQuality = FilterQuality.Low
                    )
                }
            }
            drawX += tileW
            tileIndex++
        }
    }

    private fun DrawScope.drawSunbeams(vw: Float, world: WorldTheme, t: Float) {
        val sway = sin(t * 0.32f) * 45f
        val sunCenter = Offset(vw * 0.16f + sway * 0.25f, -40f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(world.sunColor.copy(alpha = 0.28f), Color.Transparent),
                center = sunCenter,
                radius = 680f
            ),
            radius = 680f,
            center = sunCenter
        )

        for (i in 0..2) {
            val bx = vw * (0.04f + i * 0.22f) + sway * (0.5f + i * 0.18f)
            val widthTop = 85f + i * 32f
            val alpha = 0.065f + 0.025f * sin(t * 0.65f + i * 1.4f)
            beamPath.rewind()
            beamPath.moveTo(bx, 0f)
            beamPath.lineTo(bx + widthTop, 0f)
            beamPath.lineTo(bx + widthTop + 440f, VIRTUAL_HEIGHT)
            beamPath.lineTo(bx + 260f, VIRTUAL_HEIGHT)
            beamPath.close()
            drawPath(
                path = beamPath,
                brush = Brush.verticalGradient(
                    colors = listOf(world.sunColor.copy(alpha = alpha * 1.3f), world.sunColor.copy(alpha = 0f)),
                    startY = 0f,
                    endY = VIRTUAL_HEIGHT
                )
            )
        }
    }

    private fun DrawScope.drawCloud(cloud: CloudPuff, world: WorldTheme, alphaMult: Float = 1f) {
        val cx = cloud.x
        val cy = cloud.y
        val s = cloud.scale * 0.85f
        val a = when (cloud.layer) {
            0 -> 0.42f
            1 -> 0.62f
            else -> 0.55f
        } * alphaMult

        drawOval(
            color = world.cloudShadow.copy(alpha = a * 0.65f),
            topLeft = Offset(cx - 88f * s, cy - 8f * s),
            size = Size(192f * s, 44f * s)
        )
        drawOval(
            color = world.cloudHighlight.copy(alpha = a),
            topLeft = Offset(cx - 82f * s, cy - 28f * s),
            size = Size(118f * s, 52f * s)
        )
        drawOval(
            color = world.cloudHighlight.copy(alpha = a),
            topLeft = Offset(cx - 24f * s, cy - 42f * s),
            size = Size(112f * s, 60f * s)
        )
        drawOval(
            color = world.cloudHighlight.copy(alpha = a * 0.92f),
            topLeft = Offset(cx + 38f * s, cy - 22f * s),
            size = Size(82f * s, 44f * s)
        )
    }

    private fun DrawScope.drawDistantSpire(spire: DistantSpire, world: WorldTheme, t: Float) {
        val x = spire.x
        val bob = sin(t * 0.55f + spire.seed) * 6f
        val y = spire.baseY + bob
        val w = spire.width
        val h = spire.height

        spirePath.rewind()
        spirePath.moveTo(x, y + h * 0.22f)
        spirePath.lineTo(x + w * 0.25f, y + h * 0.72f)
        spirePath.lineTo(x + w * 0.52f, y + h)
        spirePath.lineTo(x + w * 0.78f, y + h * 0.68f)
        spirePath.lineTo(x + w, y + h * 0.22f)
        spirePath.close()
        drawPath(spirePath, color = world.distantSilhouette.copy(alpha = 0.26f))
        drawOval(
            color = world.foliageMid.copy(alpha = 0.25f),
            topLeft = Offset(x - 6f, y + h * 0.08f),
            size = Size(w + 12f, h * 0.26f)
        )
        if (spire.hasRuin) {
            drawRect(
                color = world.ruinLight.copy(alpha = 0.28f),
                topLeft = Offset(x + w * 0.42f, y - 22f),
                size = Size(w * 0.16f, 36f)
            )
        }
        if (spire.hasWaterfall) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = distantWfColors,
                    startY = y + h * 0.22f,
                    endY = y + h + 150f
                ),
                topLeft = Offset(x + w * 0.48f, y + h * 0.22f),
                size = Size(8f, h + 140f)
            )
        }
    }

    private fun DrawScope.drawBird(bird: Bird, world: WorldTheme, t: Float) {
        val flap = sin(t * bird.flapSpeed + bird.wingPhase) * bird.size * 0.72f
        birdPath.rewind()
        birdPath.moveTo(bird.x - bird.size * 1.4f, bird.y - flap)
        birdPath.quadraticTo(bird.x - bird.size * 0.5f, bird.y - bird.size * 0.45f, bird.x, bird.y)
        birdPath.quadraticTo(bird.x + bird.size * 0.5f, bird.y - bird.size * 0.45f, bird.x + bird.size * 1.4f, bird.y - flap)
        drawPath(path = birdPath, color = world.birdColor, style = strokeBird)
    }

    private fun DrawScope.drawStar(star: StarCollectible, t: Float) {
        val x = star.x
        val y = star.y
        val pulse = 1f + sin(t * 5.2f + star.phase) * 0.12f
        val spinW = 0.45f + 0.55f * abs(cos(t * 2.8f + star.phase))
        val r = star.radius * pulse

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(starHaloInner, starHaloOuter),
                center = Offset(x, y),
                radius = r * 2.2f
            ),
            radius = r * 2.2f,
            center = Offset(x, y)
        )

        starPath.rewind()
        val inner = r * 0.36f
        for (i in 0 until 8) {
            val rad = i * (PI / 4.0)
            val dist = if ((i and 1) == 0) r else inner
            val px = x + cos(rad).toFloat() * dist * spinW
            val py = y + sin(rad).toFloat() * dist
            if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
        }
        starPath.close()
        drawPath(
            path = starPath,
            brush = Brush.radialGradient(
                colors = starGradColors,
                center = Offset(x, y - 3f),
                radius = r
            )
        )
        drawPath(starPath, color = starOutline, style = strokeStar)
    }

    private fun DrawScope.drawAirplaneTrail(engine: GameEngine) {
        val pts = engine.trail
        if (pts.size < 2) return
        for (i in 1 until pts.size) {
            val a = pts[i - 1]
            val b = pts[i]
            val width = 2.2f + b.alpha * 5.8f
            drawLine(
                color = Color.White.copy(alpha = b.alpha * 0.55f),
                start = Offset(a.x, a.y),
                end = Offset(b.x, b.y),
                strokeWidth = width,
                cap = StrokeCap.Round
            )
        }
    }

    private fun DrawScope.drawParticle(p: Particle) {
        val progress = (p.life / p.maxLife).coerceIn(0f, 1f)
        val alpha = when (p.kind) {
            ParticleKind.EXHAUST -> (1f - progress) * 0.52f
            ParticleKind.WATER_MIST -> sin(progress * PI.toFloat()) * 0.52f
            ParticleKind.POLLEN -> sin(progress * PI.toFloat()) * 0.68f
            ParticleKind.RING -> (1f - progress) * 0.72f
            ParticleKind.WIND_STREAK -> (1f - progress) * 0.65f
            else -> (1f - progress)
        }
        val sz = when (p.kind) {
            ParticleKind.EXHAUST, ParticleKind.WATER_MIST, ParticleKind.RING ->
                p.size + (p.maxSize - p.size) * progress
            else -> p.size * (1f - progress * 0.45f)
        }

        when (p.kind) {
            ParticleKind.RING -> {
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = sz,
                    center = Offset(p.x, p.y),
                    style = Stroke(width = 6f * (1f - progress) + 1.5f)
                )
            }
            ParticleKind.WIND_STREAK -> {
                drawLine(
                    color = p.color.copy(alpha = alpha),
                    start = Offset(p.x, p.y),
                    end = Offset(p.x + sz, p.y),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
            ParticleKind.DEBRIS -> {
                drawRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(p.x - sz * 0.5f, p.y - sz * 0.5f),
                    size = Size(sz, sz * 0.7f)
                )
            }
            else -> {
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = sz,
                    center = Offset(p.x, p.y)
                )
            }
        }
    }
}
