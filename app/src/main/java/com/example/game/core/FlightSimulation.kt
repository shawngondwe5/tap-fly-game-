package com.example.game.core

import kotlin.random.Random

data class FlightGate(
    var x: Float,
    val gapCenter: Float,
    val gapHeight: Float,
    val width: Float = 78f,
    var counted: Boolean = false
) {
    val gapTop: Float get() = gapCenter - gapHeight * 0.5f
    val gapBottom: Float get() = gapCenter + gapHeight * 0.5f
}

class FlightSimulation {
    companion object {
        const val WORLD_WIDTH = 420f
        const val WORLD_HEIGHT = 900f
        const val PLANE_X = 112f
    }

    val gates = mutableListOf<FlightGate>()
    var planeY: Float = WORLD_HEIGHT * 0.5f
        private set
    var velocityY: Float = 0f
        private set
    var holding: Boolean = false
    var score: Int = 0
        private set
    var distance: Float = 0f
        private set
    var elapsed: Float = 0f
        private set
    var alive: Boolean = false
        private set
    var passedThisFrame: Boolean = false
        private set

    private var previousGapCenter = WORLD_HEIGHT * 0.5f
    private var scrollSpeed = 205f

    fun start() {
        planeY = WORLD_HEIGHT * 0.5f
        velocityY = 0f
        holding = false
        score = 0
        distance = 0f
        elapsed = 0f
        scrollSpeed = 205f
        previousGapCenter = WORLD_HEIGHT * 0.5f
        gates.clear()
        gates += createGate(560f, first = true)
        alive = true
    }

    fun update(rawDelta: Float): Boolean {
        if (!alive) return false
        val dt = rawDelta.coerceIn(0.001f, 1f / 30f)
        elapsed += dt
        passedThisFrame = false

        val lift = if (holding) -1320f else 1120f
        velocityY = (velocityY + lift * dt).coerceIn(-440f, 470f)
        planeY += velocityY * dt

        scrollSpeed = (205f + score * 4.2f).coerceAtMost(365f)
        distance += scrollSpeed * dt * 0.12f

        for (gate in gates) {
            gate.x -= scrollSpeed * dt
            if (!gate.counted && gate.x + gate.width < PLANE_X - 22f) {
                gate.counted = true
                score += 1
                passedThisFrame = true
            }

            val planeLeft = PLANE_X - 22f
            val planeRight = PLANE_X + 24f
            if (planeRight > gate.x + 5f && planeLeft < gate.x + gate.width - 5f) {
                val planeTop = planeY - 16f
                val planeBottom = planeY + 16f
                if (planeTop < gate.gapTop + 7f || planeBottom > gate.gapBottom - 7f) {
                    alive = false
                    holding = false
                    return false
                }
            }
        }

        gates.removeAll { it.x + it.width < -90f }
        if (gates.isEmpty()) {
            gates += createGate(WORLD_WIDTH + 130f)
        } else if (gates.last().x < 220f) {
            gates += createGate(gates.last().x + 310f)
        }

        if (planeY < 42f || planeY > WORLD_HEIGHT - 42f) {
            alive = false
            holding = false
        }
        return alive
    }

    private fun createGate(x: Float, first: Boolean = false): FlightGate {
        val difficulty = score.coerceAtMost(24)
        val gapHeight = if (first) 264f else (264f - difficulty * 3.1f).coerceAtLeast(188f)
        val minCenter = gapHeight * 0.5f + 95f
        val maxCenter = WORLD_HEIGHT - gapHeight * 0.5f - 95f
        val maxShift = if (first) 0f else 165f
        val target = if (first) {
            WORLD_HEIGHT * 0.5f
        } else {
            previousGapCenter + Random.nextFloat() * maxShift * 2f - maxShift
        }
        val center = target.coerceIn(minCenter, maxCenter)
        previousGapCenter = center
        return FlightGate(x = x, gapCenter = center, gapHeight = gapHeight)
    }
}
