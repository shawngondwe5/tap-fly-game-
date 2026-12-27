package com.example.game.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.model.Obstacle
import com.example.game.model.ObstacleKind
import com.example.game.model.VIRTUAL_HEIGHT
import com.example.game.model.WaterfallSpec
import com.example.game.model.WorldTheme
import kotlin.math.abs
import kotlin.math.sin

/**
 * Renders every obstacle formation with painterly depth: craggy rock facets, sunlit rims,
 * mossy overhangs, swaying lush tree crowns, ancient sandstone ruins, hanging vines,
 * and animated cascading waterfalls. Reuses scratch Paths and Strokes to avoid GC jank.
 */
object ObstacleRenderer {
    // Reusable scratch paths (single-threaded Canvas draw loop)
    private val pathA = Path()
    private val pathB = Path()
    private val pathC = Path()

    private val strokeRock = Stroke(width = 3.0f)
    private val strokeThick = Stroke(width = 3.2f)
    private val strokeRuin = Stroke(width = 2.6f)
    private val strokeVine = Stroke(width = 3.2f, cap = StrokeCap.Round)
    private val strokeTrunk = Stroke(width = 3.0f)

    private val trunkDark = Color(0xFF473324)
    private val trunkMid = Color(0xFF6B4C33)
    private val trunkShadow = Color(0xFF2E2016)
    private val trunkOutline = Color(0xFF1F160F)
    private val trunkGroove = Color(0x552E1E14)
    private val trunkStub = Color(0xFF4F3828)
    private val runeGlow = Color(0xFF7CF0F5)
    private val goldDomeLight = Color(0xFFFFEBA8)
    private val goldDomeDark = Color(0xFFC79B46)
    private val windowGlow = Color(0xFFFFE699)
    private val foamCrest = Color(0xEEFFFFFF)

    fun DrawScope.drawObstacle(obs: Obstacle, elapsedTime: Float) {
        val world = obs.world

        // Animated waterfalls behind front foliage overhang for natural layering
        val wfs = obs.waterfalls
        for (i in 0 until wfs.size) {
            drawWaterfall(obs, wfs[i], world, elapsedTime)
        }

        when (obs.kind) {
            ObstacleKind.FLOATING_ISLAND -> drawFloatingIsland(obs, world, elapsedTime)
            ObstacleKind.CLIFF_SPIRE -> drawCliffSpireBody(
                obs.x, obs.currentY, obs.width, obs.height, world, obs.seed, elapsedTime, obs.hasRuin
            )
            ObstacleKind.HANGING_ROCK -> drawHangingRock(obs, world, elapsedTime)
            ObstacleKind.GIANT_TREE -> drawGiantTree(obs, world, elapsedTime)
            ObstacleKind.RUIN_ARCH -> drawRuinArch(obs, world, elapsedTime)
            ObstacleKind.SKY_CITADEL_PILLAR -> drawSkyCitadelPillar(obs, world, elapsedTime)
        }

        if (obs.hasVines) {
            drawHangingVines(obs, world, elapsedTime)
        }
    }

    private fun DrawScope.drawFloatingIsland(obs: Obstacle, world: WorldTheme, t: Float) {
        val x = obs.x
        val y = obs.currentY
        val w = obs.width
        val h = obs.height
        val s = obs.seed
        val tipShift = ((s % 23) - 11f) * (w / 260f).coerceIn(0.6f, 1.1f)

        // Painterly tapered floating rock underside
        pathA.rewind()
        pathA.moveTo(x + w * 0.04f, y + h * 0.28f)
        pathA.lineTo(x + w * 0.14f, y + h * 0.56f)
        pathA.lineTo(x + w * 0.28f, y + h * 0.72f)
        pathA.lineTo(x + w * 0.42f, y + h * 0.90f)
        pathA.lineTo(x + w * 0.50f + tipShift, y + h * 1.02f)
        pathA.lineTo(x + w * 0.62f, y + h * 0.85f)
        pathA.lineTo(x + w * 0.77f, y + h * 0.70f)
        pathA.lineTo(x + w * 0.90f, y + h * 0.52f)
        pathA.lineTo(x + w * 0.96f, y + h * 0.28f)
        pathA.close()
        drawPath(
            path = pathA,
            brush = Brush.linearGradient(
                colors = listOf(world.rockLight, world.rockMid, world.rockDark),
                start = Offset(x, y + h * 0.24f),
                end = Offset(x + w, y + h)
            )
        )

        // Left sunlit rock facet
        pathB.rewind()
        pathB.moveTo(x + w * 0.04f, y + h * 0.28f)
        pathB.lineTo(x + w * 0.14f, y + h * 0.56f)
        pathB.lineTo(x + w * 0.28f, y + h * 0.72f)
        pathB.lineTo(x + w * 0.37f, y + h * 0.52f)
        pathB.lineTo(x + w * 0.30f, y + h * 0.28f)
        pathB.close()
        drawPath(pathB, color = world.rockLight.copy(alpha = 0.58f))

        // Right shadowed cliff crag
        pathC.rewind()
        pathC.moveTo(x + w * 0.56f, y + h * 0.32f)
        pathC.lineTo(x + w * 0.62f, y + h * 0.85f)
        pathC.lineTo(x + w * 0.77f, y + h * 0.70f)
        pathC.lineTo(x + w * 0.90f, y + h * 0.52f)
        pathC.lineTo(x + w * 0.96f, y + h * 0.28f)
        pathC.close()
        drawPath(pathC, color = world.rockDark.copy(alpha = 0.55f))

        // Crisp dark outline for unmistakable figure-ground contrast
        drawPath(pathA, color = world.rockDark.copy(alpha = 0.85f), style = strokeThick)

        // Tiny companion floating pebble beneath main island
        val pebbleBob = sin(t * 2.1f + s * 0.1f) * 6f
        val px = x + w * 0.24f
        val py = y + h * 0.90f + pebbleBob
        val pebW = (w * 0.08f).coerceIn(13f, 24f)
        drawOval(
            color = world.rockMid,
            topLeft = Offset(px, py),
            size = Size(pebW, pebW * 0.68f)
        )
        drawOval(
            color = world.foliageMid,
            topLeft = Offset(px + 2f, py - 3f),
            size = Size(pebW * 0.82f, pebW * 0.36f)
        )

        // Lush moss cap overhanging top rim
        drawMossCap(x, y + h * 0.18f, w, h * 0.20f, world, s)

        // Optional ancient stepped ruin / tower perched atop the floating island
        if (obs.hasRuin) {
            drawRuinCluster(
                cx = x + w * 0.52f,
                baseY = y + h * 0.21f,
                width = w * 0.44f,
                height = h * 0.36f,
                world = world,
                seed = s
            )
        }

        // Proportionally scaled emerald/jade tree crowns (clean in both portrait & landscape)
        val treeBaseR = (w * 0.145f).coerceIn(18f, 44f)
        drawTreeCrownCluster(x + w * 0.23f, y + h * 0.20f, treeBaseR, world, t, s)
        drawTreeCrownCluster(x + w * 0.77f, y + h * 0.22f, treeBaseR * 0.86f, world, t, s + 17)
        if (!obs.hasRuin) {
            drawTreeCrownCluster(x + w * 0.50f, y + h * 0.16f, treeBaseR * 1.12f, world, t, s + 31)
        }
    }

    private fun DrawScope.drawCliffSpireBody(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        world: WorldTheme,
        s: Int,
        t: Float,
        hasRuin: Boolean
    ) {
        val skirt = (w * 0.08f).coerceIn(8f, 18f)
        pathA.rewind()
        pathA.moveTo(x - skirt, y + h)
        pathA.lineTo(x + w * 0.04f, y + h * 0.38f)
        pathA.lineTo(x + w * 0.16f, y + 34f)
        pathA.lineTo(x + w * 0.48f, y + 8f)
        pathA.lineTo(x + w * 0.80f, y + 26f)
        pathA.lineTo(x + w * 0.96f, y + h * 0.45f)
        pathA.lineTo(x + w + skirt, y + h)
        pathA.close()
        drawPath(
            path = pathA,
            brush = Brush.verticalGradient(
                colors = listOf(world.rockLight, world.rockMid, world.rockDark),
                startY = y,
                endY = y + h
            )
        )

        // Vertical sunlit ridge highlight
        pathB.rewind()
        pathB.moveTo(x + w * 0.16f, y + 34f)
        pathB.lineTo(x + w * 0.48f, y + 8f)
        pathB.lineTo(x + w * 0.42f, y + h)
        pathB.lineTo(x - skirt, y + h)
        pathB.close()
        drawPath(pathB, color = world.rockLight.copy(alpha = 0.42f))

        // Crisp dark shadow strata bands
        for (i in 1..3) {
            val sy = y + h * (0.24f * i)
            drawLine(
                color = world.rockDark.copy(alpha = 0.35f),
                start = Offset(x + w * 0.10f, sy),
                end = Offset(x + w * 0.86f, sy + 16f),
                strokeWidth = 4.5f,
                cap = StrokeCap.Round
            )
        }
        drawPath(pathA, color = world.rockDark.copy(alpha = 0.85f), style = strokeThick)

        // Moss plateau cap
        drawMossCap(x + w * 0.08f, y + 6f, w * 0.84f, 40f, world, s)

        if (hasRuin) {
            drawRuinCluster(
                cx = x + w * 0.50f,
                baseY = y + 20f,
                width = w * 0.48f,
                height = 70f,
                world = world,
                seed = s
            )
        } else {
            val tr = (w * 0.15f).coerceIn(18f, 34f)
            drawTreeCrownCluster(x + w * 0.34f, y + 18f, tr, world, t, s)
            drawTreeCrownCluster(x + w * 0.68f, y + 24f, tr * 0.84f, world, t, s + 9)
        }
    }

    private fun DrawScope.drawHangingRock(obs: Obstacle, world: WorldTheme, t: Float) {
        val x = obs.x
        val y = obs.currentY
        val w = obs.width
        val h = obs.height
        val s = obs.seed
        val tipShift = ((s % 25) - 12f) * (w / 220f).coerceIn(0.55f, 1.0f)
        val skirt = (w * 0.09f).coerceIn(8f, 18f)

        pathA.rewind()
        pathA.moveTo(x - skirt, y)
        pathA.lineTo(x + w * 0.08f, y + h * 0.52f)
        pathA.lineTo(x + w * 0.25f, y + h * 0.78f)
        pathA.lineTo(x + w * 0.48f + tipShift, y + h)
        pathA.lineTo(x + w * 0.72f, y + h * 0.82f)
        pathA.lineTo(x + w * 0.90f, y + h * 0.48f)
        pathA.lineTo(x + w + skirt, y)
        pathA.close()
        drawPath(
            path = pathA,
            brush = Brush.verticalGradient(
                colors = listOf(world.rockDark, world.rockMid, world.rockLight),
                startY = y,
                endY = y + h
            )
        )

        pathB.rewind()
        pathB.moveTo(x + w * 0.50f, y)
        pathB.lineTo(x + w * 0.48f + tipShift, y + h)
        pathB.lineTo(x + w * 0.72f, y + h * 0.82f)
        pathB.lineTo(x + w * 0.90f, y + h * 0.48f)
        pathB.lineTo(x + w + skirt, y)
        pathB.close()
        drawPath(pathB, color = world.rockDark.copy(alpha = 0.48f))
        drawPath(pathA, color = world.rockDark.copy(alpha = 0.88f), style = strokeThick)

        // Hanging top moss fringe & cloud veil
        drawOval(
            color = world.cloudHighlight.copy(alpha = 0.82f),
            topLeft = Offset(x - skirt * 1.8f, y - 16f),
            size = Size(w + skirt * 3.6f, 54f)
        )
        drawMossCap(x + w * 0.06f, y + 18f, w * 0.88f, 30f, world, s)

        // Glowing sunlit moss tip near bottom so hazard reads crisply
        val tipX = x + w * 0.48f + tipShift
        val pulse = 0.75f + 0.25f * sin(t * 2.8f + s)
        drawCircle(
            color = world.foliageLight.copy(alpha = 0.35f * pulse),
            radius = (w * 0.14f).coerceIn(14f, 24f),
            center = Offset(tipX, y + h - 20f)
        )
    }

    private fun DrawScope.drawGiantTree(obs: Obstacle, world: WorldTheme, t: Float) {
        val x = obs.x
        val y = obs.currentY
        val w = obs.width
        val h = obs.height
        val s = obs.seed

        // Sweeping ancient gnarled trunk
        pathA.rewind()
        pathA.moveTo(x + w * 0.14f, y + h)
        pathA.quadraticTo(x + w * 0.30f, y + h * 0.55f, x + w * 0.30f, y + 66f)
        pathA.lineTo(x + w * 0.70f, y + 66f)
        pathA.quadraticTo(x + w * 0.72f, y + h * 0.55f, x + w * 0.88f, y + h)
        pathA.close()
        drawPath(
            path = pathA,
            brush = Brush.horizontalGradient(
                colors = listOf(trunkDark, trunkMid, trunkShadow),
                startX = x + w * 0.15f,
                endX = x + w * 0.85f
            )
        )
        drawPath(pathA, color = trunkOutline, style = strokeTrunk)

        // Bark highlight grooves
        for (i in 0..3) {
            val gx = x + w * (0.34f + i * 0.10f)
            drawLine(
                color = trunkGroove,
                start = Offset(gx, y + 80f),
                end = Offset(gx + (if (i % 2 == 0) -10f else 10f), y + h),
                strokeWidth = 3.5f
            )
        }

        // Proportionally scaled swaying emerald canopy crown
        val sway = sin(t * 1.4f + s) * 5f
        val baseR = (w * 0.30f).coerceIn(30f, 68f)
        drawTreeCrownCluster(x + w * 0.28f + sway, y + 82f, baseR * 0.90f, world, t, s)
        drawTreeCrownCluster(x + w * 0.72f + sway * 0.8f, y + 86f, baseR * 0.82f, world, t, s + 13)
        drawTreeCrownCluster(x + w * 0.50f + sway, y + 46f, baseR * 1.06f, world, t, s + 27)
    }

    private fun DrawScope.drawRuinArch(obs: Obstacle, world: WorldTheme, t: Float) {
        val x = obs.x
        val y = obs.currentY
        val w = obs.width
        val h = obs.height
        val s = obs.seed

        // Base stone cliff pedestal without allocating an Obstacle copy
        drawCliffSpireBody(x, y, w, h, world, s, t, hasRuin = false)

        // Towering carved sandstone archway rising from top of pedestal
        val pillarW = w * 0.22f
        val leftX = x + w * 0.18f
        val rightX = x + w * 0.60f
        val topY = y - 16f
        val pillarH = h * 0.62f

        val stoneBrush = Brush.verticalGradient(
            colors = listOf(world.ruinLight, world.ruinDark),
            startY = topY,
            endY = topY + pillarH
        )
        drawRoundRect(
            brush = stoneBrush,
            topLeft = Offset(leftX, topY),
            size = Size(pillarW, pillarH),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            brush = stoneBrush,
            topLeft = Offset(rightX, topY),
            size = Size(pillarW, pillarH),
            cornerRadius = CornerRadius(6f, 6f)
        )
        // Carved lintel bridge
        val lintelPad = (w * 0.05f).coerceIn(5f, 10f)
        drawRoundRect(
            brush = stoneBrush,
            topLeft = Offset(leftX - lintelPad, topY - 14f),
            size = Size(w * 0.64f + lintelPad * 2f, 32f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        // Subtle turquoise rune glow inside arch
        val pulse = 0.55f + 0.45f * sin(t * 2.5f + s)
        drawCircle(
            color = runeGlow.copy(alpha = 0.45f * pulse),
            radius = (w * 0.09f).coerceIn(10f, 16f),
            center = Offset(x + w * 0.5f, topY + 2f)
        )
        drawRoundRect(
            color = world.ruinDark,
            topLeft = Offset(leftX - lintelPad, topY - 14f),
            size = Size(w * 0.64f + lintelPad * 2f, 32f),
            cornerRadius = CornerRadius(8f, 8f),
            style = strokeRuin
        )
        drawMossCap(leftX - 4f, topY - 21f, w * 0.64f + 8f, 20f, world, s + 5)
    }

    private fun DrawScope.drawSkyCitadelPillar(obs: Obstacle, world: WorldTheme, t: Float) {
        val x = obs.x
        val y = obs.currentY
        val w = obs.width
        val h = obs.height
        val s = obs.seed

        // Fluted ivory-sandstone tower rising into the clouds
        pathA.rewind()
        pathA.moveTo(x + w * 0.12f, y + h)
        pathA.lineTo(x + w * 0.18f, y + 72f)
        pathA.lineTo(x + w * 0.34f, y + 26f)
        pathA.lineTo(x + w * 0.50f, y - 10f)
        pathA.lineTo(x + w * 0.66f, y + 26f)
        pathA.lineTo(x + w * 0.82f, y + 72f)
        pathA.lineTo(x + w * 0.88f, y + h)
        pathA.close()
        drawPath(
            path = pathA,
            brush = Brush.horizontalGradient(
                colors = listOf(world.ruinLight, world.ruinLight.copy(alpha = 0.92f), world.ruinDark),
                startX = x + w * 0.12f,
                endX = x + w * 0.88f
            )
        )
        drawPath(pathA, color = world.ruinDark.copy(alpha = 0.85f), style = strokeRock)

        // Golden dome cap
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(goldDomeLight, goldDomeDark),
                center = Offset(x + w * 0.46f, y + 40f),
                radius = w * 0.25f
            ),
            radius = w * 0.18f,
            center = Offset(x + w * 0.50f, y + 48f)
        )
        // Lit arched windows
        val glowAlpha = 0.65f + 0.35f * sin(t * 2.2f + s)
        for (row in 0..2) {
            val wy = y + 110f + row * 85f
            if (wy < VIRTUAL_HEIGHT - 40f) {
                drawRoundRect(
                    color = windowGlow.copy(alpha = 0.55f * glowAlpha),
                    topLeft = Offset(x + w * 0.43f, wy),
                    size = Size(w * 0.14f, 32f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }
        }
        // Horizontal stone cornice ledges
        for (row in 0..3) {
            val ly = y + 76f + row * 90f
            drawLine(
                color = world.ruinDark.copy(alpha = 0.6f),
                start = Offset(x + w * 0.14f, ly),
                end = Offset(x + w * 0.86f, ly),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }
    }

    private fun DrawScope.drawMossCap(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        world: WorldTheme,
        seed: Int
    ) {
        val count = 5
        for (i in 0 until count) {
            val frac = i.toFloat() / (count - 1).coerceAtLeast(1)
            val cx = x + frac * width
            val puffW = width * 0.30f + ((seed + i * 7) % 12) * (width / 240f).coerceIn(0.55f, 1f)
            val puffH = height * (0.85f + ((seed + i * 3) % 3) * 0.12f)
            drawOval(
                color = if (i % 2 == 0) world.foliageMid else world.foliageDark,
                topLeft = Offset(cx - puffW * 0.5f, y + height * 0.15f),
                size = Size(puffW, puffH)
            )
            drawOval(
                color = world.foliageLight.copy(alpha = 0.9f),
                topLeft = Offset(cx - puffW * 0.42f, y),
                size = Size(puffW * 0.82f, puffH * 0.52f)
            )
        }
    }

    private fun DrawScope.drawTreeCrownCluster(
        cx: Float,
        cy: Float,
        radius: Float,
        world: WorldTheme,
        t: Float,
        seed: Int
    ) {
        val breathe = 1f + sin(t * 1.9f + seed * 0.3f) * 0.025f
        val r = radius * breathe

        drawRect(
            color = trunkStub,
            topLeft = Offset(cx - r * 0.12f, cy + r * 0.12f),
            size = Size(r * 0.24f, r * 0.6f)
        )
        drawCircle(world.foliageDark, radius = r * 0.85f, center = Offset(cx + r * 0.14f, cy + r * 0.12f))
        drawCircle(world.foliageMid, radius = r * 0.88f, center = Offset(cx - r * 0.16f, cy - r * 0.02f))
        drawCircle(world.foliageMid, radius = r * 0.72f, center = Offset(cx + r * 0.36f, cy - r * 0.08f))
        drawCircle(world.foliageLight, radius = r * 0.54f, center = Offset(cx - r * 0.22f, cy - r * 0.28f))
        drawCircle(world.foliageLight.copy(alpha = 0.85f), radius = r * 0.38f, center = Offset(cx + r * 0.18f, cy - r * 0.32f))
    }

    private fun DrawScope.drawRuinCluster(
        cx: Float,
        baseY: Float,
        width: Float,
        height: Float,
        world: WorldTheme,
        seed: Int
    ) {
        val steps = 3
        val sh = (height * 0.17f).coerceIn(8f, 14f)
        for (i in 0 until steps) {
            val f = 1f - i * 0.18f
            val sw = width * f
            drawRect(
                color = if (i % 2 == 0) world.ruinLight else world.ruinDark.copy(alpha = 0.9f),
                topLeft = Offset(cx - sw * 0.5f, baseY - (i + 1) * sh),
                size = Size(sw, sh)
            )
        }
        val colBase = baseY - steps * sh
        val colW = (width * 0.14f).coerceIn(7f, 14f)
        if (seed % 2 == 0) {
            drawRect(
                color = world.ruinLight,
                topLeft = Offset(cx - width * 0.24f, colBase - height * 0.65f),
                size = Size(colW, height * 0.65f)
            )
            drawRect(
                color = world.ruinLight,
                topLeft = Offset(cx + width * 0.12f, colBase - height * 0.45f),
                size = Size(colW, height * 0.45f)
            )
            drawRect(
                color = world.ruinDark,
                topLeft = Offset(cx - width * 0.28f, colBase - height * 0.68f),
                size = Size(colW * 1.5f, 7f)
            )
        } else {
            val archW = width * 0.52f
            drawRoundRect(
                color = world.ruinLight,
                topLeft = Offset(cx - archW * 0.5f, colBase - height * 0.62f),
                size = Size(archW, height * 0.62f),
                cornerRadius = CornerRadius(archW * 0.4f, archW * 0.4f)
            )
            drawRoundRect(
                color = world.skyTintBottom.copy(alpha = 0.55f),
                topLeft = Offset(cx - archW * 0.24f, colBase - height * 0.42f),
                size = Size(archW * 0.48f, height * 0.42f),
                cornerRadius = CornerRadius(archW * 0.25f, archW * 0.25f)
            )
        }
    }

    private fun DrawScope.drawWaterfall(
        obs: Obstacle,
        wf: WaterfallSpec,
        world: WorldTheme,
        t: Float
    ) {
        val wx = obs.x + obs.width * wf.offsetXFraction - wf.widthPx * 0.5f
        val wy = obs.currentY + obs.height * wf.startYFraction
        val ww = wf.widthPx
        val len = wf.lengthPx

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(world.waterfallCore, world.waterfallEdge, Color.Transparent),
                startY = wy,
                endY = wy + len
            ),
            topLeft = Offset(wx, wy),
            size = Size(ww, len)
        )

        val streamCount = 3
        for (i in 0 until streamCount) {
            val sx = wx + (i + 0.5f) * (ww / streamCount)
            val scroll = ((t * (170f + i * 34f) + obs.seed * 3f) % 64f)
            var ry = wy + scroll - 32f
            while (ry < wy + len - 24f) {
                val segLen = 22f + (i * 5f)
                val alpha = (1f - ((ry - wy) / len).coerceIn(0f, 1f)) * 0.85f
                if (ry >= wy) {
                    drawLine(
                        color = Color.White.copy(alpha = alpha),
                        start = Offset(sx, ry),
                        end = Offset(sx, (ry + segLen).coerceAtMost(wy + len)),
                        strokeWidth = 2.8f,
                        cap = StrokeCap.Round
                    )
                }
                ry += 56f
            }
        }

        drawOval(
            color = foamCrest,
            topLeft = Offset(wx - 4f, wy - 5f),
            size = Size(ww + 8f, 11f)
        )
    }

    private fun DrawScope.drawHangingVines(obs: Obstacle, world: WorldTheme, t: Float) {
        val count = 3
        for (i in 0 until count) {
            val vx = obs.x + obs.width * (0.22f + i * 0.28f)
            val startY = obs.currentY + obs.height * (if (obs.isTopAnchored) 0.55f else 0.36f)
            val len = 36f + ((obs.seed + i * 19) % 40)
            val sway = sin(t * 2.1f + obs.seed + i * 1.4f) * 8f
            pathA.rewind()
            pathA.moveTo(vx, startY)
            pathA.quadraticTo(vx + sway * 0.5f, startY + len * 0.5f, vx + sway, startY + len)
            drawPath(
                path = pathA,
                color = world.foliageDark,
                style = strokeVine
            )
            drawCircle(
                color = world.foliageLight,
                radius = 4.2f,
                center = Offset(vx + sway * 0.6f, startY + len * 0.6f)
            )
            drawCircle(
                color = world.foliageMid,
                radius = 3.8f,
                center = Offset(vx + sway, startY + len)
            )
            if (abs(sway) > 0f) {
                drawCircle(
                    color = world.foliageLight.copy(alpha = 0.8f),
                    radius = 3.0f,
                    center = Offset(vx + sway * 0.3f, startY + len * 0.3f)
                )
            }
        }
    }
}
