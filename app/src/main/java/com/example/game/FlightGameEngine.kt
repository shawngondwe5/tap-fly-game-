package com.example.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class HazardStyle { STONE, THORN, RUIN, CRYSTAL }

data class FlightHazard(
    var x: Float,
    val width: Float,
    val gapCenter: Float,
    val gapHeight: Float,
    val drift: Float,
    val phase: Float,
    val style: HazardStyle,
    var passed: Boolean = false
)

data class FlightParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val size: Float,
    val tint: Int
)

class FlightGameEngine {
    var width = 0f
        private set
    var height = 0f
        private set
    var playerX = 0f
        private set
    var playerY = 0f
        private set
    var velocityY = 0f
        private set
    var angle = 0f
        private set
    var elapsed = 0f
        private set
    var distance = 0f
        private set
    var gatesCleared = 0
        private set
    var world = 0
        private set
    var holding = false
        private set
    var crashed = false
        private set
    var shake = 0f
        private set
    var speed = 0f
        private set

    val hazards = mutableListOf<FlightHazard>()
    val particles = mutableListOf<FlightParticle>()
    private val random = Random(System.nanoTime())
    private var previousGap = 0f
    private var spawnClock = 0f
    private var nextSpawnX = 0f
    private var crashAge = 0f

    fun resize(w: Float, h: Float) {
        if (w <= 0f || h <= 0f) return
        val changed = width <= 0f || height <= 0f
        width = w
        height = h
        playerX = width * 0.27f
        if (changed) resetState()
    }

    fun start() {
        if (width <= 0f || height <= 0f) return
        resetState()
        hazards += makeHazard(width * 1.48f, first = true)
        nextSpawnX = width * 1.48f + width * 0.82f
    }

    private fun resetState() {
        playerX = width * 0.27f
        playerY = height * 0.47f
        velocityY = 0f
        angle = -2f
        elapsed = 0f
        distance = 0f
        gatesCleared = 0
        world = 0
        holding = false
        crashed = false
        shake = 0f
        speed = width * 0.52f
        previousGap = height * 0.49f
        spawnClock = 0f
        nextSpawnX = width * 1.4f
        crashAge = 0f
        hazards.clear()
        particles.clear()
    }

    fun setHolding(value: Boolean) {
        if (!crashed) holding = value
    }

    fun update(dtRaw: Float) {
        if (width <= 0f || height <= 0f) return
        val dt = dtRaw.coerceIn(0f, 1f / 30f)
        if (dt <= 0f) return
        elapsed += dt

        if (crashed) {
            crashAge += dt
            updateParticles(dt)
            shake = (shake - dt * 30f).coerceAtLeast(0f)
            return
        }

        val progress = (distance / 2200f).coerceIn(0f, 1f)
        speed = width * (0.52f + progress * 0.19f)

        // Classic one-touch flight: holding produces lift; releasing lets gravity pull the plane down.
        val lift = if (holding) -height * 4.9f else height * 2.35f
        velocityY = (velocityY + lift * dt).coerceIn(-height * 0.78f, height * 0.92f)
        playerY += velocityY * dt
        val targetAngle = (velocityY / (height * 0.78f) * 38f).coerceIn(-34f, 52f)
        angle += (targetAngle - angle) * (1f - kotlin.math.exp(-dt * 8.5f))
        distance += dt * (13f + progress * 9f)
        world = ((distance / 520f).toInt()).coerceIn(0, 3)

        val hazardWidth = (width * 0.19f).coerceIn(68f, 116f)
        for (hazard in hazards) {
            hazard.x -= speed * dt
            val center = currentGapCenter(hazard)
            val planeHalfW = width * 0.042f
            val planeHalfH = height * 0.018f
            val planeLeft = playerX - planeHalfW
            val planeRight = playerX + planeHalfW
            val planeTop = playerY - planeHalfH
            val planeBottom = playerY + planeHalfH
            if (planeRight > hazard.x + hazard.width * 0.08f &&
                planeLeft < hazard.x + hazard.width * 0.92f) {
                val gapTop = center - hazard.gapHeight * 0.5f
                val gapBottom = center + hazard.gapHeight * 0.5f
                if (planeTop < gapTop + height * 0.012f || planeBottom > gapBottom - height * 0.012f) {
                    crash()
                    return
                }
            }
            if (!hazard.passed && hazard.x + hazard.width < playerX - planeHalfW) {
                hazard.passed = true
                gatesCleared++
            }
        }
        hazards.removeAll { it.x + it.width < -width * 0.3f }

        // Spawn by world position, so frame rate never changes obstacle spacing.
        if (hazards.lastOrNull()?.x ?: -10000f < nextSpawnX - width * 0.18f) {
            val gap = width * (0.82f - progress * 0.13f)
            val x = maxOf(width + 20f, nextSpawnX)
            hazards += makeHazard(x)
            nextSpawnX = x + gap
        }

        val planeHalfH = height * 0.018f
        if (playerY - planeHalfH < height * 0.045f || playerY + planeHalfH > height * 0.94f) {
            crash()
            return
        }

        if (holding && random.nextFloat() < dt * 22f) {
            particles += FlightParticle(
                playerX - width * 0.06f, playerY + (random.nextFloat() - 0.5f) * height * 0.018f,
                -speed * 0.23f, (random.nextFloat() - 0.5f) * height * 0.12f,
                0.28f + random.nextFloat() * 0.18f, 2.2f + random.nextFloat() * 2.6f,
                0xFFFFD18A.toInt()
            )
        }
        updateParticles(dt)
        shake = (shake - dt * 30f).coerceAtLeast(0f)
    }

    private fun makeHazard(x: Float, first: Boolean = false): FlightHazard {
        val progress = (distance / 2200f).coerceIn(0f, 1f)
        val gapHeight = height * (if (first) 0.36f else 0.34f - progress * 0.075f)
        val safeTop = height * 0.17f + gapHeight * 0.5f
        val safeBottom = height * 0.83f - gapHeight * 0.5f
        val maxShift = if (first) 0f else height * (0.12f + progress * 0.035f)
        val target = if (first) height * 0.49f else previousGap + (random.nextFloat() * 2f - 1f) * maxShift
        val center = target.coerceIn(safeTop, safeBottom)
        previousGap = center
        val style = HazardStyle.entries[random.nextInt(HazardStyle.entries.size)]
        val drift = if (!first && progress > 0.16f && random.nextFloat() < 0.28f) height * 0.025f else 0f
        return FlightHazard(
            x = x,
            width = (width * 0.19f).coerceIn(68f, 116f),
            gapCenter = center,
            gapHeight = gapHeight,
            drift = drift,
            phase = random.nextFloat() * PI.toFloat() * 2f,
            style = style
        )
    }

    fun currentGapCenter(hazard: FlightHazard): Float =
        hazard.gapCenter + sin(elapsed * 1.25f + hazard.phase) * hazard.drift

    private fun crash() {
        if (crashed) return
        crashed = true
        holding = false
        shake = 14f
        crashAge = 0f
        repeat(30) {
            val a = random.nextFloat() * PI.toFloat() * 2f
            val velocity = height * (0.16f + random.nextFloat() * 0.48f)
            val colors = intArrayOf(0xFFFFD18A.toInt(), 0xFFFF875B.toInt(), 0xFFE9F3E8.toInt(), 0xFF80D5D0.toInt())
            particles += FlightParticle(
                playerX, playerY, cos(a) * velocity, sin(a) * velocity - height * 0.06f,
                0.5f + random.nextFloat() * 0.65f, 2.5f + random.nextFloat() * 5f,
                colors[random.nextInt(colors.size)]
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val iterator = particles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.life -= dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += height * 0.42f * dt
            if (p.life <= 0f) iterator.remove()
        }
    }

    val crashAnimationFinished: Boolean get() = crashed && particles.isEmpty()
}
