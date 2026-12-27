package com.example.game.engine

import androidx.compose.ui.graphics.Color
import com.example.game.audio.SoundEngine
import com.example.game.model.Bird
import com.example.game.model.CloudPuff
import com.example.game.model.DistantSpire
import com.example.game.model.GameHudState
import com.example.game.model.GamePhase
import com.example.game.model.GameSettings
import com.example.game.model.Obstacle
import com.example.game.model.ObstacleKind
import com.example.game.model.Particle
import com.example.game.model.ParticleKind
import com.example.game.model.StarCollectible
import com.example.game.model.TrailPoint
import com.example.game.model.VIRTUAL_HEIGHT
import com.example.game.model.WorldTheme
import com.example.game.storage.GamePreferences
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Core 2D simulation engine for Windspire.
 * Operates in virtual coordinate space where height is always [VIRTUAL_HEIGHT] (1000f)
 * and width dynamically adapts to the device viewport aspect ratio.
 */
class GameEngine(
    private val preferences: GamePreferences,
    private val soundEngine: SoundEngine,
    private val onHudUpdate: (GameHudState) -> Unit
) {
    private val random = Random(System.currentTimeMillis())
    private val generator = WorldGenerator(random)

    // Viewport width in virtual units (height is always 1000f)
    var virtualWidth: Float = 520f
        private set

    // Proportional horizontal scale so portrait phones keep crisp silhouettes & fair sightline
    var entityScale: Float = 0.62f
        private set

    // Game phase & settings
    var phase: GamePhase = GamePhase.MENU
        private set
    var settings: GameSettings = preferences.loadSettings()
        private set

    // World scrolling & biome blending
    var scrollX: Float = 0f
        private set
    var elapsedTime: Float = 0f
        private set
    var speed: Float = 165f
        private set
    var distanceMeters: Float = 0f
        private set
    var score: Int = 0
        private set
    var starsThisRun: Int = 0
        private set
    var comboCount: Int = 0
        private set
    var isNewRecord: Boolean = false
        private set

    // Biome transition blending
    var currentWorld: WorldTheme = WorldTheme.FLOATING_PARADISE
        private set
    var previousWorld: WorldTheme = WorldTheme.FLOATING_PARADISE
        private set
    var worldBlend: Float = 1f // 1f = fully showing currentWorld
        private set
    private var worldBannerTimer: Float = 0f
    private var controlHintTimer: Float = 0f
    private var nearMissFlashTimer: Float = 0f
    private var comboResetTimer: Float = 0f

    // Player airplane state
    var planeX: Float = 420f
        private set
    var planeY: Float = 470f
        private set
    var planeVy: Float = 0f
        private set
    var planeAngleDeg: Float = 0f
        private set
    var propellerPhase: Float = 0f
        private set
    var isClimbing: Boolean = false
        private set
    var isCrashed: Boolean = false
        private set
    var crashSpin: Float = 0f
        private set
    var screenShake: Float = 0f
        private set

    // Dynamic world entities
    val obstacles = mutableListOf<Obstacle>()
    val stars = mutableListOf<StarCollectible>()
    val particles = mutableListOf<Particle>()
    val trail = mutableListOf<TrailPoint>()
    val clouds = mutableListOf<CloudPuff>()
    val distantSpires = mutableListOf<DistantSpire>()
    val birds = mutableListOf<Bird>()

    private var exhaustAccum = 0f
    private var pollenAccum = 0f
    private var windAccum = 0f
    private var nextSpawnWorldX = 0f
    private var lastHudSyncTime = 0f
    private var crashDelayTimer = 0f
    private var lastReportedDistance = -1
    private var lastReportedScore = -1
    private var hudDirty = false
    private var smoothedDt = 1f / 60f

    init {
        soundEngine.updateSettings(settings)
        seedAmbientScenery()
        pushHud()
    }

    fun updateViewport(widthPx: Float, heightPx: Float) {
        if (heightPx <= 0f || widthPx <= 0f) return
        val aspect = widthPx / heightPx
        virtualWidth = (aspect * VIRTUAL_HEIGHT).coerceIn(380f, 3200f)
        entityScale = (aspect / 1.0f).coerceIn(0.56f, 1.0f)
        planeX = (virtualWidth * 0.22f).coerceIn(88f, 440f)
    }

    fun setClimbing(climbing: Boolean) {
        isClimbing = climbing
    }

    fun startNewRun() {
        soundEngine.playStartFlight()
        generator.reset()
        phase = GamePhase.PLAYING
        isClimbing = false
        isCrashed = false
        crashSpin = 0f
        crashDelayTimer = 0f
        screenShake = 0f

        scrollX = 0f
        speed = takeoffSpeed()
        distanceMeters = 0f
        score = 0
        starsThisRun = 0
        nearMissBonusTotal = 0
        comboCount = 0
        isNewRecord = false
        lastReportedDistance = -1
        lastReportedScore = -1

        currentWorld = WorldTheme.FLOATING_PARADISE
        previousWorld = WorldTheme.FLOATING_PARADISE
        worldBlend = 1f
        worldBannerTimer = 2.6f
        controlHintTimer = 3.2f
        nearMissFlashTimer = 0f
        comboResetTimer = 0f

        planeX = (virtualWidth * 0.22f).coerceIn(88f, 440f)
        planeY = VIRTUAL_HEIGHT * 0.46f
        planeVy = -20f
        planeAngleDeg = -2f
        speed = takeoffSpeed()

        obstacles.clear()
        stars.clear()
        trail.clear()
        particles.removeAll { it.kind != ParticleKind.POLLEN }

        // Generous opening star ribbon so players can practice climbing & gliding before the first obstacle
        val leadStarGap = (visibleAhead() * 0.36f).coerceIn(115f, 220f)
        for (i in 0 until 4) {
            val sx = planeX + leadStarGap + i * (74f * entityScale)
            val sy = planeY - 22f - sin((i / 3f) * PI.toFloat()) * 42f
            stars.add(
                StarCollectible(
                    id = 100_000L + i,
                    x = sx,
                    baseY = sy,
                    y = sy,
                    radius = 22f * (0.76f + entityScale * 0.24f),
                    phase = i * 0.5f
                )
            )
        }

        // First scenic Floating Island starts well past the right edge (~3.4 seconds before reaching plane)
        val firstSpawnX = virtualWidth + (visibleAhead() * 0.85f).coerceIn(220f, 520f)
        val firstBatch = generator.spawnNext(firstSpawnX, 0, currentWorld, entityScale)
        obstacles.addAll(firstBatch.obstacles)
        stars.addAll(firstBatch.stars)
        nextSpawnWorldX = firstSpawnX + nextSpacing(0)

        pushHud()
    }

    fun pauseGame() {
        if (phase == GamePhase.PLAYING) {
            soundEngine.playButtonClick()
            phase = GamePhase.PAUSED
            isClimbing = false
            soundEngine.updateFlightState(flying = false, paused = true, climb = 0f, world = currentWorld)
            pushHud()
        }
    }

    fun resumeGame() {
        if (phase == GamePhase.PAUSED) {
            soundEngine.playButtonClick()
            phase = GamePhase.PLAYING
            isClimbing = false
            pushHud()
        }
    }

    fun returnToMenu() {
        soundEngine.playButtonClick()
        phase = GamePhase.MENU
        isClimbing = false
        isCrashed = false
        screenShake = 0f
        obstacles.clear()
        stars.clear()
        trail.clear()
        currentWorld = WorldTheme.FLOATING_PARADISE
        previousWorld = WorldTheme.FLOATING_PARADISE
        worldBlend = 1f
        speed = takeoffSpeed() * 0.85f
        planeY = VIRTUAL_HEIGHT * 0.45f
        planeVy = 0f
        planeAngleDeg = 0f
        soundEngine.updateFlightState(flying = false, paused = false, climb = 0f, world = currentWorld)
        pushHud()
    }

    fun updateSettings(newSettings: GameSettings) {
        settings = newSettings
        preferences.saveSettings(newSettings)
        soundEngine.updateSettings(newSettings)
        pushHud()
    }

    fun resetBestScore() {
        preferences.resetBestScore()
        isNewRecord = false
        pushHud()
    }

    fun tick(rawDt: Float) {
        val clamped = rawDt.coerceIn(0f, 0.04f)
        if (clamped <= 0f) return
        // Mild frame-delta smoothing irons out occasional 16ms/33ms frame hiccups
        smoothedDt += (clamped - smoothedDt) * 0.35f
        val dt = smoothedDt.coerceIn(0.004f, 0.036f)

        if (phase == GamePhase.PAUSED) {
            soundEngine.updateFlightState(flying = false, paused = true, climb = 0f, world = currentWorld)
            return
        }

        elapsedTime += dt
        screenShake = (screenShake - dt * 36f).coerceAtLeast(0f)

        // World crossfade transition progression
        if (worldBlend < 1f) {
            worldBlend = (worldBlend + dt * 0.34f).coerceAtMost(1f)
        }
        val wasBanner = worldBannerTimer > 0f
        if (worldBannerTimer > 0f) worldBannerTimer = (worldBannerTimer - dt).coerceAtLeast(0f)
        if (wasBanner && worldBannerTimer <= 0f) hudDirty = true

        val wasHint = controlHintTimer > 0f
        if (controlHintTimer > 0f) controlHintTimer = (controlHintTimer - dt).coerceAtLeast(0f)
        if (wasHint && controlHintTimer <= 0f) hudDirty = true

        val wasNearMiss = nearMissFlashTimer > 0f
        if (nearMissFlashTimer > 0f) nearMissFlashTimer = (nearMissFlashTimer - dt).coerceAtLeast(0f)
        if (wasNearMiss && nearMissFlashTimer <= 0f) hudDirty = true

        if (comboResetTimer > 0f) {
            comboResetTimer -= dt
            if (comboResetTimer <= 0f) comboCount = 0
        }

        when (phase) {
            GamePhase.MENU -> tickMenu(dt)
            GamePhase.PLAYING -> tickPlaying(dt)
            GamePhase.GAME_OVER -> tickGameOver(dt)
            GamePhase.PAUSED -> Unit
        }

        updateAmbientScenery(dt)
        updateParticles(dt)
        updateTrail(dt)

        // Push HUD updates on explicit state changes or cleanly throttled ~10Hz to eliminate jank
        val elapsedSinceHud = elapsedTime - lastHudSyncTime
        if (hudDirty || (elapsedSinceHud >= 0.10f && (lastReportedScore != score || lastReportedDistance != distanceMeters.toInt()))) {
            hudDirty = false
            lastHudSyncTime = elapsedTime
            lastReportedScore = score
            lastReportedDistance = distanceMeters.toInt()
            pushHud()
        }
    }

    private fun tickMenu(dt: Float) {
        speed = takeoffSpeed() * 0.85f
        scrollX += speed * dt
        propellerPhase += dt * 36f

        // Graceful live autopilot wave soaring through Floating Paradise
        val targetY = VIRTUAL_HEIGHT * 0.44f + sin(elapsedTime * 1.15f) * 62f + sin(elapsedTime * 0.47f) * 28f
        planeVy = (targetY - planeY) * 2.8f
        planeY += planeVy * dt
        val targetAngle = (planeVy * 0.055f).coerceIn(-14f, 14f)
        planeAngleDeg += (targetAngle - planeAngleDeg) * (dt * 7f).coerceAtMost(1f)

        emitExhaust(dt, intensity = 0.6f)
        soundEngine.updateFlightState(flying = false, paused = false, climb = 0f, world = currentWorld)
    }

    private fun tickPlaying(dt: Float) {
        if (isCrashed) {
            // Brief dramatic tumble before showing Game Over card
            crashDelayTimer += dt
            planeVy += 1350f * dt
            planeY += planeVy * dt
            planeX += speed * 0.18f * dt
            crashSpin += dt * 210f
            planeAngleDeg += crashSpin * dt
            speed = (speed * (1f - dt * 1.8f)).coerceAtLeast(110f)
            scrollX += speed * dt
            if (crashDelayTimer >= 0.68f) {
                finishRun()
            }
            return
        }

        // Viewport-aware cruise pace: always ~2.45s reaction window at start, smoothly faster deep into run
        val distM = distanceMeters
        val baseSpd = takeoffSpeed()
        val ramp = (distM / 1800f).coerceIn(0f, 1f)
        val targetSpeed = baseSpd * (1f + ramp * 0.62f)
        speed += (targetSpeed - speed) * (dt * 1.4f).coerceAtMost(1f)

        val dx = speed * dt
        scrollX += dx
        // Consistent adventure distance pace (~14 m/s starting, climbing with speed)
        distanceMeters += (dx / baseSpd.coerceAtLeast(1f)) * METERS_PER_BASE_SECOND
        val dInt = distanceMeters.toInt()
        score = max(score, dInt + starsThisRun * STAR_SCORE_BONUS + nearMissBonusTotal)

        // Check world biome transitions every 420m
        val desiredWorld = worldForDistance(dInt)
        if (desiredWorld != currentWorld) {
            previousWorld = currentWorld
            currentWorld = desiredWorld
            worldBlend = 0f
            worldBannerTimer = 2.8f
            hudDirty = true
            soundEngine.playWorldTransition()
        }

        // Responsive buoyant one-touch flight physics with soft reversal damping
        val sens = settings.liftSensitivity
        val accel = if (isClimbing) {
            if (planeVy > 40f) sens.climbAccel * 1.28f else sens.climbAccel
        } else {
            if (planeVy < -40f) sens.gravityAccel * 1.18f else sens.gravityAccel
        }
        planeVy = (planeVy + accel * dt).coerceIn(sens.maxClimbSpeed, sens.maxFallSpeed)
        planeY += planeVy * dt

        // Soft ceiling cushion (prevents harsh unfair ceiling kills while keeping plane on screen)
        val ceilingY = 64f
        if (planeY < ceilingY) {
            planeY = ceilingY
            if (planeVy < 0f) planeVy *= 0.2f
        }

        // Smooth nose pitch follows vertical velocity
        val targetAngle = (planeVy * 0.068f).coerceIn(-26f, 30f)
        planeAngleDeg += (targetAngle - planeAngleDeg) * (dt * 9.5f).coerceAtMost(1f)

        val propSpeed = if (isClimbing) 64f else 44f
        propellerPhase += dt * propSpeed
        soundEngine.updateFlightState(
            flying = true,
            paused = false,
            climb = if (isClimbing) 1f else (0.15f + (1f - (planeVy / sens.maxFallSpeed).coerceIn(0f, 1f)) * 0.2f),
            world = currentWorld
        )

        emitExhaust(dt, intensity = if (isClimbing) 1.25f else 0.72f)
        emitWingWind(dt)

        // Advance & recycle obstacles
        var rightMostX = 0f
        var i = obstacles.size - 1
        while (i >= 0) {
            val obs = obstacles[i]
            obs.x -= dx
            obs.currentY = if (obs.bobAmplitude > 0f) {
                obs.y + sin(elapsedTime * obs.bobSpeed + obs.bobPhase) * obs.bobAmplitude
            } else {
                obs.y
            }

            // Emit rising mist spray from waterfall bases
            if (obs.waterfalls.isNotEmpty() && obs.x + obs.width > -40f && obs.x < virtualWidth + 40f) {
                if (random.nextFloat() < dt * 16f) {
                    val wf = obs.waterfalls[random.nextInt(obs.waterfalls.size)]
                    val wx = obs.x + obs.width * wf.offsetXFraction + (random.nextFloat() - 0.5f) * wf.widthPx * 1.4f
                    val wy = (obs.currentY + obs.height * wf.startYFraction + wf.lengthPx).coerceAtMost(VIRTUAL_HEIGHT - 16f)
                    particles.add(
                        Particle(
                            x = wx,
                            y = wy,
                            vx = -speed * 0.16f + (random.nextFloat() - 0.5f) * 35f,
                            vy = -18f - random.nextFloat() * 32f,
                            size = 16f + random.nextFloat() * 14f,
                            maxSize = 48f,
                            life = 0f,
                            maxLife = 0.85f + random.nextFloat() * 0.45f,
                            color = Color(0x99EBFBFF),
                            kind = ParticleKind.WATER_MIST
                        )
                    )
                }
            }

            if (obs.x + obs.width < planeX && !obs.passed) {
                obs.passed = true
            }

            if (obs.x + obs.width < -260f) {
                obstacles.removeAt(i)
            } else {
                val end = obs.x + obs.width
                if (end > rightMostX) rightMostX = end
            }
            i--
        }

        // Spawn next obstacle formations seamlessly with comfortable horizontal spacing
        if (rightMostX < virtualWidth) {
            val spacing = nextSpacing(dInt)
            val spawnX = max(virtualWidth + 70f * entityScale, rightMostX + spacing)
            val batch = generator.spawnNext(spawnX, dInt, currentWorld, entityScale)
            obstacles.addAll(batch.obstacles)
            stars.addAll(batch.stars)
        }

        // Advance & collect stars
        var sIdx = stars.size - 1
        while (sIdx >= 0) {
            val star = stars[sIdx]
            star.x -= dx
            star.y = star.baseY + sin(elapsedTime * 3.1f + star.phase) * 11f

            if (!star.collected) {
                val distSq = (star.x - planeX) * (star.x - planeX) + (star.y - planeY) * (star.y - planeY)
                val collectR = star.radius + 46f * entityScale // generous rewarding magnet radius
                if (distSq <= collectR * collectR) {
                    star.collected = true
                    starsThisRun++
                    comboCount++
                    comboResetTimer = 2.6f
                    score = dInt + starsThisRun * STAR_SCORE_BONUS + nearMissBonusTotal
                    soundEngine.playStarCollect(comboCount - 1)
                    emitStarBurst(star.x, star.y)
                    hudDirty = true
                }
            }

            if (star.collected || star.x < -120f) {
                stars.removeAt(sIdx)
            }
            sIdx--
        }

        // Collision detection (forgiving inner ellipse hitbox so graphics always feel fair)
        checkCollisions()
    }

    private var nearMissBonusTotal = 0

    private fun checkCollisions() {
        // Bottom mist floor boundary
        if (planeY > VIRTUAL_HEIGHT - 42f) {
            triggerCrash()
            return
        }

        val hitHalfW = 36f * entityScale
        val hitHalfH = 18f * entityScale
        val pLeft = planeX - hitHalfW
        val pRight = planeX + hitHalfW
        val pTop = planeY - hitHalfH
        val pBottom = planeY + hitHalfH

        for (obs in obstacles) {
            // Fast horizontal cull
            if (pRight < obs.x - 42f || pLeft > obs.x + obs.width + 42f) continue

            // Sculpted inset hitbox per obstacle kind so open corners/leaves never cause unfair hits
            val insetX = when (obs.kind) {
                ObstacleKind.FLOATING_ISLAND -> obs.width * 0.14f
                ObstacleKind.GIANT_TREE -> obs.width * 0.22f
                ObstacleKind.CLIFF_SPIRE -> obs.width * 0.16f
                ObstacleKind.HANGING_ROCK -> obs.width * 0.17f
                ObstacleKind.RUIN_ARCH -> obs.width * 0.14f
                ObstacleKind.SKY_CITADEL_PILLAR -> obs.width * 0.15f
            }
            val insetTop = when (obs.kind) {
                ObstacleKind.FLOATING_ISLAND -> obs.height * 0.16f
                ObstacleKind.GIANT_TREE -> 18f
                ObstacleKind.CLIFF_SPIRE -> 16f
                ObstacleKind.HANGING_ROCK -> 0f
                else -> 12f
            }
            val insetBottom = when (obs.kind) {
                ObstacleKind.FLOATING_ISLAND -> obs.height * 0.18f
                ObstacleKind.HANGING_ROCK -> 18f
                else -> 0f
            }

            val oLeft = obs.x + insetX
            val oRight = obs.x + obs.width - insetX
            val oTop = obs.currentY + insetTop
            val oBottom = obs.currentY + obs.height - insetBottom

            val collides = pRight > oLeft && pLeft < oRight && pBottom > oTop && pTop < oBottom
            if (collides) {
                triggerCrash()
                return
            }

            // Reward thrilling near-misses!
            if (!obs.nearMissed && pRight > oLeft - 24f && pLeft < oRight + 24f && pBottom > oTop - 36f && pTop < oBottom + 36f) {
                obs.nearMissed = true
                nearMissBonusTotal += 10
                nearMissFlashTimer = 0.55f
                hudDirty = true
                soundEngine.playNearMiss()
                emitNearMissBurst()
            }
        }
    }

    private fun triggerCrash() {
        if (isCrashed) return
        isCrashed = true
        isClimbing = false
        crashDelayTimer = 0f
        planeVy = -260f
        crashSpin = 180f
        screenShake = 22f
        soundEngine.playCrash()
        soundEngine.updateFlightState(flying = false, paused = false, climb = 0f, world = currentWorld)

        // Dramatic burst of feathers, wood splinters, leaves & dust cloud
        particles.add(
            Particle(
                x = planeX,
                y = planeY,
                vx = 0f,
                vy = 0f,
                size = 18f,
                maxSize = 150f,
                life = 0f,
                maxLife = 0.45f,
                color = Color(0xFFFFF4D2),
                kind = ParticleKind.RING
            )
        )
        for (i in 0 until 24) {
            val angle = random.nextFloat() * PI.toFloat() * 2f
            val spd = 120f + random.nextFloat() * 340f
            val color = when {
                i % 3 == 0 -> Color(0xFFE25A3C)
                i % 3 == 1 -> Color(0xFFFFF6DC)
                else -> currentWorld.foliageLight
            }
            particles.add(
                Particle(
                    x = planeX,
                    y = planeY,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd - 90f,
                    size = 7f + random.nextFloat() * 10f,
                    maxSize = 12f,
                    life = 0f,
                    maxLife = 0.55f + random.nextFloat() * 0.5f,
                    color = color,
                    kind = ParticleKind.DEBRIS
                )
            )
        }
    }

    private fun finishRun() {
        phase = GamePhase.GAME_OVER
        soundEngine.playGameOver()
        val finalDist = distanceMeters.toInt()
        val finalScore = max(score, finalDist + starsThisRun * STAR_SCORE_BONUS + nearMissBonusTotal)
        score = finalScore

        val prevBest = preferences.bestScore
        if (finalScore > prevBest) {
            preferences.bestScore = finalScore
            isNewRecord = true
        }
        if (finalDist > preferences.bestDistance) {
            preferences.bestDistance = finalDist
        }
        preferences.totalStars += starsThisRun
        nearMissBonusTotal = 0
        pushHud()
    }

    private fun tickGameOver(dt: Float) {
        speed = (speed * (1f - dt * 2.5f)).coerceAtLeast(35f)
        scrollX += speed * dt
        soundEngine.updateFlightState(flying = false, paused = false, climb = 0f, world = currentWorld)
    }

    private fun visibleAhead(): Float = (virtualWidth - planeX).coerceAtLeast(240f)

    // Calibrated so an obstacle entering the right edge takes ~2.45s to reach the plane at takeoff
    private fun takeoffSpeed(): Float = (visibleAhead() / 2.45f).coerceIn(138f, 300f)

    private fun nextSpacing(distanceMeters: Int): Float {
        val difficulty = (distanceMeters / 2000f).coerceIn(0f, 1f)
        val ahead = visibleAhead()
        val factor = (1.12f - difficulty * 0.28f).coerceAtLeast(0.82f)
        return ahead * factor + random.nextFloat() * (ahead * 0.34f)
    }

    private fun worldForDistance(distanceMeters: Int): WorldTheme {
        val cycle = (distanceMeters / 420) % WorldTheme.entries.size
        return WorldTheme.entries[cycle]
    }

    private fun seedAmbientScenery() {
        clouds.clear()
        for (i in 0 until 14) {
            val layer = when {
                i < 6 -> 0
                i < 11 -> 1
                else -> 2
            }
            clouds.add(
                CloudPuff(
                    x = random.nextFloat() * 2800f,
                    y = if (layer == 2) VIRTUAL_HEIGHT - 45f - random.nextFloat() * 75f else 75f + random.nextFloat() * 520f,
                    scale = when (layer) {
                        0 -> 0.65f + random.nextFloat() * 0.55f
                        1 -> 0.9f + random.nextFloat() * 0.7f
                        else -> 1.35f + random.nextFloat() * 0.65f
                    },
                    speedFactor = when (layer) {
                        0 -> 0.16f
                        1 -> 0.30f
                        else -> 0.56f
                    },
                    seed = random.nextInt(10000),
                    layer = layer
                )
            )
        }

        distantSpires.clear()
        for (i in 0 until 9) {
            distantSpires.add(
                DistantSpire(
                    x = i * 330f + random.nextFloat() * 120f,
                    baseY = 250f + random.nextFloat() * 290f,
                    width = 95f + random.nextFloat() * 115f,
                    height = 175f + random.nextFloat() * 165f,
                    speedFactor = 0.24f + random.nextFloat() * 0.14f,
                    hasWaterfall = random.nextFloat() < 0.65f,
                    hasRuin = random.nextFloat() < 0.45f,
                    seed = random.nextInt(10000)
                )
            )
        }

        // Flocking distant white birds (just like Vindsjäl cover!)
        birds.clear()
        for (flock in 0 until 2) {
            val fx = 550f + flock * 1180f
            val fy = 220f + flock * 240f
            val count = 5 + flock * 2
            for (b in 0 until count) {
                val by = fy + (random.nextFloat() - 0.5f) * 110f
                birds.add(
                    Bird(
                        x = fx + b * 44f + random.nextFloat() * 30f,
                        y = by,
                        baseY = by,
                        speed = 52f + random.nextFloat() * 36f,
                        size = 8f + random.nextFloat() * 7f,
                        wingPhase = random.nextFloat() * PI.toFloat() * 2f,
                        flapSpeed = 5.5f + random.nextFloat() * 2.5f,
                        waveAmp = 6f + random.nextFloat() * 10f
                    )
                )
            }
        }
    }

    private fun updateAmbientScenery(dt: Float) {
        val worldSpan = max(virtualWidth + 550f, 2650f)

        for (cloud in clouds) {
            cloud.x -= speed * cloud.speedFactor * dt
            if (cloud.x < -380f) {
                cloud.x = worldSpan + random.nextFloat() * 260f
            }
        }

        for (spire in distantSpires) {
            spire.x -= speed * spire.speedFactor * dt
            if (spire.x + spire.width < -140f) {
                spire.x = worldSpan + random.nextFloat() * 320f
            }
        }

        for (bird in birds) {
            bird.x -= (speed * 0.28f - bird.speed) * dt
            bird.y = bird.baseY + sin(elapsedTime * 1.4f + bird.wingPhase) * bird.waveAmp
            if (bird.x < -100f) {
                bird.x = virtualWidth + 120f + random.nextFloat() * 480f
            }
        }

        // Floating golden pollen & glowing mist motes
        pollenAccum += dt
        if (pollenAccum >= 0.11f && particles.size < 130) {
            pollenAccum = 0f
            particles.add(
                Particle(
                    x = virtualWidth + 20f,
                    y = 80f + random.nextFloat() * (VIRTUAL_HEIGHT - 160f),
                    vx = -speed * (0.35f + random.nextFloat() * 0.35f),
                    vy = (random.nextFloat() - 0.5f) * 38f,
                    size = 3f + random.nextFloat() * 5f,
                    maxSize = 8f,
                    life = 0f,
                    maxLife = 4.0f + random.nextFloat() * 2.5f,
                    color = currentWorld.particleColor,
                    kind = ParticleKind.POLLEN
                )
            )
        }
    }

    private fun emitExhaust(dt: Float, intensity: Float) {
        exhaustAccum += dt * intensity
        if (exhaustAccum >= 0.032f) {
            exhaustAccum = 0f
            val rad = planeAngleDeg * (PI / 180.0)
            val tailX = planeX - cos(rad).toFloat() * (56f * entityScale)
            val tailY = planeY - sin(rad).toFloat() * (56f * entityScale) + 3f
            particles.add(
                Particle(
                    x = tailX,
                    y = tailY,
                    vx = -speed * 0.42f - random.nextFloat() * 35f,
                    vy = (random.nextFloat() - 0.5f) * 20f,
                    size = (5f + random.nextFloat() * 4f) * (0.72f + entityScale * 0.28f),
                    maxSize = (22f + intensity * 7f) * (0.72f + entityScale * 0.28f),
                    life = 0f,
                    maxLife = 0.52f + random.nextFloat() * 0.25f,
                    color = Color(0xBBFFFBF0),
                    kind = ParticleKind.EXHAUST
                )
            )
        }
    }

    private fun emitWingWind(dt: Float) {
        if (!isClimbing && abs(planeVy) < 280f) return
        windAccum += dt
        if (windAccum >= 0.06f) {
            windAccum = 0f
            particles.add(
                Particle(
                    x = planeX + 25f + random.nextFloat() * 60f,
                    y = planeY + (random.nextFloat() - 0.5f) * 65f,
                    vx = -speed * 0.85f,
                    vy = planeVy * 0.08f,
                    size = 38f + random.nextFloat() * 42f,
                    maxSize = 80f,
                    life = 0f,
                    maxLife = 0.34f,
                    color = Color(0x66FFFFFF),
                    kind = ParticleKind.WIND_STREAK
                )
            )
        }
    }

    private fun emitStarBurst(x: Float, y: Float) {
        particles.add(
            Particle(
                x = x,
                y = y,
                vx = 0f,
                vy = 0f,
                size = 14f,
                maxSize = 95f,
                life = 0f,
                maxLife = 0.38f,
                color = Color(0xFFFFD86B),
                kind = ParticleKind.RING
            )
        )
        for (i in 0 until 12) {
            val angle = (i / 12f) * PI.toFloat() * 2f + random.nextFloat() * 0.3f
            val spd = 90f + random.nextFloat() * 190f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd - speed * 0.2f,
                    vy = sin(angle) * spd,
                    size = 5f + random.nextFloat() * 6f,
                    maxSize = 10f,
                    life = 0f,
                    maxLife = 0.42f + random.nextFloat() * 0.28f,
                    color = if (i % 2 == 0) Color(0xFFFFEA8A) else Color(0xFFFFFFFF),
                    kind = ParticleKind.SPARKLE
                )
            )
        }
    }

    private fun emitNearMissBurst() {
        for (i in 0 until 8) {
            particles.add(
                Particle(
                    x = planeX + 20f,
                    y = planeY + (random.nextFloat() - 0.5f) * 32f,
                    vx = -speed * 0.65f - random.nextFloat() * 110f,
                    vy = (random.nextFloat() - 0.5f) * 90f,
                    size = 28f + random.nextFloat() * 26f,
                    maxSize = 55f,
                    life = 0f,
                    maxLife = 0.35f,
                    color = Color(0xAAFFFFFF),
                    kind = ParticleKind.WIND_STREAK
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        var i = particles.size - 1
        while (i >= 0) {
            val p = particles[i]
            p.life += dt
            if (p.life >= p.maxLife) {
                particles.removeAt(i)
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                if (p.kind == ParticleKind.DEBRIS) {
                    p.vy += 680f * dt
                } else if (p.kind == ParticleKind.POLLEN) {
                    p.y += sin(elapsedTime * 2.2f + p.x * 0.01f) * 18f * dt
                }
            }
            i--
        }
    }

    private fun updateTrail(dt: Float) {
        val dx = speed * dt
        var i = trail.size - 1
        while (i >= 0) {
            val t = trail[i]
            val nextAlpha = t.alpha - dt * 1.95f
            if (nextAlpha <= 0f) {
                trail.removeAt(i)
            } else {
                trail[i] = t.copy(x = t.x - dx, alpha = nextAlpha)
            }
            i--
        }

        if (!isCrashed && phase != GamePhase.GAME_OVER) {
            val rad = planeAngleDeg * (PI / 180.0)
            val wingX = planeX - cos(rad).toFloat() * (46f * entityScale)
            val wingY = planeY - sin(rad).toFloat() * (46f * entityScale) + 2f
            trail.add(
                TrailPoint(
                    x = wingX,
                    y = wingY,
                    alpha = if (isClimbing) 0.72f else 0.44f,
                    climbFactor = if (isClimbing) 1f else 0f
                )
            )
            if (trail.size > 34) {
                trail.removeAt(0)
            }
        }
    }

    private fun pushHud() {
        onHudUpdate(
            GameHudState(
                phase = phase,
                score = score,
                bestScore = preferences.bestScore,
                distanceMeters = distanceMeters.toInt(),
                bestDistanceMeters = preferences.bestDistance,
                starsThisRun = starsThisRun,
                totalStars = preferences.totalStars,
                isNewRecord = isNewRecord,
                currentWorld = currentWorld,
                worldBannerTextRes = if (worldBannerTimer > 0f && phase == GamePhase.PLAYING) currentWorld.nameRes else null,
                worldBannerVisible = worldBannerTimer > 0f && phase == GamePhase.PLAYING,
                comboCount = comboCount,
                settings = settings,
                showControlHint = controlHintTimer > 0f && phase == GamePhase.PLAYING,
                nearMissFlash = nearMissFlashTimer > 0f
            )
        )
    }

    companion object {
        const val METERS_PER_BASE_SECOND = 14f
        const val STAR_SCORE_BONUS = 15
    }
}
