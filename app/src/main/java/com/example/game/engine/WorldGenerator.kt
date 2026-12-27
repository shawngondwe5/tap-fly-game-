package com.example.game.engine

import com.example.game.model.Obstacle
import com.example.game.model.ObstacleKind
import com.example.game.model.StarCollectible
import com.example.game.model.VIRTUAL_HEIGHT
import com.example.game.model.WaterfallSpec
import com.example.game.model.WorldTheme
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates fair, visually dramatic obstacle formations and risk-reward star arcs
 * tailored to each fantasy world biome.
 */
class WorldGenerator(private val random: Random = Random.Default) {
    private var nextObstacleId = 1L
    private var nextStarId = 1L
    private var lastGapCenterY = VIRTUAL_HEIGHT * 0.48f

    fun reset() {
        lastGapCenterY = VIRTUAL_HEIGHT * 0.48f
    }

    data class SpawnBatch(
        val obstacles: List<Obstacle>,
        val stars: List<StarCollectible>
    )

    fun spawnNext(
        spawnX: Float,
        distanceMeters: Int,
        world: WorldTheme,
        scale: Float = 1f
    ): SpawnBatch {
        val sxScale = scale.coerceIn(0.55f, 1.0f)
        val difficulty = (distanceMeters / 2000f).coerceIn(0f, 1f)
        val obstacles = mutableListOf<Obstacle>()
        val stars = mutableListOf<StarCollectible>()

        // Generous navigable corridor height — calm and welcoming early, gradually tighter deep in the journey
        val gapHeight = (465f - difficulty * 135f).coerceAtLeast(325f)

        // Move gap center smoothly so the player never faces sudden vertical snaps
        val minCenter = 180f + gapHeight * 0.5f
        val maxCenter = VIRTUAL_HEIGHT - 125f - gapHeight * 0.5f
        val maxShift = 130f + difficulty * 85f
        val desiredCenter = lastGapCenterY + (random.nextFloat() * 2f - 1f) * maxShift
        val gapCenterY = desiredCenter.coerceIn(minCenter, maxCenter)
        lastGapCenterY = gapCenterY

        // Ease in the game flow: opening stretch features open Floating Islands & single spires before double canyon gates
        val roll = if (distanceMeters < 140) {
            0.55f + random.nextFloat() * 0.45f
        } else {
            random.nextFloat()
        }

        when {
            // Pattern 1: Canyon gate — unlocked after gentle opening so players have plenty of time to settle in
            roll < 0.34f -> {
                val topKind = when (world) {
                    WorldTheme.FLOATING_PARADISE -> if (random.nextBoolean()) ObstacleKind.FLOATING_ISLAND else ObstacleKind.HANGING_ROCK
                    WorldTheme.ANCIENT_HIGHLANDS -> ObstacleKind.HANGING_ROCK
                    WorldTheme.ENCHANTED_FOREST -> ObstacleKind.HANGING_ROCK
                    WorldTheme.SKY_KINGDOM -> if (random.nextFloat() < 0.65f) ObstacleKind.FLOATING_ISLAND else ObstacleKind.HANGING_ROCK
                }
                val bottomKind = when (world) {
                    WorldTheme.FLOATING_PARADISE -> if (random.nextFloat() < 0.7f) ObstacleKind.CLIFF_SPIRE else ObstacleKind.GIANT_TREE
                    WorldTheme.ANCIENT_HIGHLANDS -> if (random.nextFloat() < 0.65f) ObstacleKind.CLIFF_SPIRE else ObstacleKind.RUIN_ARCH
                    WorldTheme.ENCHANTED_FOREST -> if (random.nextFloat() < 0.75f) ObstacleKind.GIANT_TREE else ObstacleKind.CLIFF_SPIRE
                    WorldTheme.SKY_KINGDOM -> if (random.nextFloat() < 0.65f) ObstacleKind.SKY_CITADEL_PILLAR else ObstacleKind.CLIFF_SPIRE
                }

                val colWidth = (175f + random.nextFloat() * 95f) * sxScale
                val topBottom = (gapCenterY - gapHeight * 0.5f).coerceAtLeast(110f)
                val bottomTop = (gapCenterY + gapHeight * 0.5f).coerceAtMost(VIRTUAL_HEIGHT - 120f)

                val topOffset = (random.nextFloat() * 44f - 22f) * sxScale
                val bottomOffset = (random.nextFloat() * 44f - 22f) * sxScale

                obstacles.add(
                    createObstacle(
                        x = spawnX + topOffset,
                        y = -30f,
                        width = colWidth * (0.92f + random.nextFloat() * 0.24f),
                        height = topBottom + 30f,
                        kind = topKind,
                        world = world,
                        isTopAnchored = true,
                        scale = sxScale
                    )
                )
                obstacles.add(
                    createObstacle(
                        x = spawnX + bottomOffset,
                        y = bottomTop,
                        width = colWidth * (0.95f + random.nextFloat() * 0.25f),
                        height = (VIRTUAL_HEIGHT - bottomTop) + 40f,
                        kind = bottomKind,
                        world = world,
                        isTopAnchored = false,
                        scale = sxScale
                    )
                )

                // Arc of stars right through the canyon gap
                val starCount = 3 + if (random.nextFloat() < 0.4f) 1 else 0
                for (i in 0 until starCount) {
                    val sx = spawnX + colWidth * 0.5f + (i - (starCount - 1) * 0.5f) * (68f * sxScale)
                    val sy = gapCenterY + sin((i.toFloat() / starCount) * PI.toFloat()) * -20f
                    stars.add(StarCollectible(nextStarId++, sx, sy, sy, radius = 22f * (0.72f + sxScale * 0.28f), phase = i * 0.6f))
                }
            }

            // Pattern 2: Dramatic centerpiece Floating Island with lush waterfall & optional ruins
            roll < 0.78f -> {
                val islandW = (240f + random.nextFloat() * 140f) * sxScale
                val islandH = (210f + random.nextFloat() * 120f) * (0.78f + sxScale * 0.22f)
                // Place island either slightly high or slightly low, creating generous fly-over or fly-under lane
                val flyBelow = random.nextBoolean()
                val islandY = if (flyBelow) {
                    (VIRTUAL_HEIGHT * 0.14f + random.nextFloat() * 120f)
                } else {
                    (VIRTUAL_HEIGHT * 0.52f + random.nextFloat() * 100f)
                }

                obstacles.add(
                    createObstacle(
                        x = spawnX,
                        y = islandY,
                        width = islandW,
                        height = islandH,
                        kind = ObstacleKind.FLOATING_ISLAND,
                        world = world,
                        isTopAnchored = false,
                        gentleBob = true,
                        scale = sxScale
                    )
                )

                // Inviting star arc tracing the safest lane around the floating island
                val laneY = if (flyBelow) {
                    (islandY + islandH + 145f).coerceAtMost(VIRTUAL_HEIGHT - 135f)
                } else {
                    (islandY - 140f).coerceAtLeast(135f)
                }
                lastGapCenterY = laneY

                val arcSign = if (flyBelow) 1f else -1f
                for (i in 0 until 5) {
                    val t = i / 4f
                    val sx = spawnX + islandW * 0.5f + (t - 0.5f) * (290f * sxScale)
                    val sy = laneY + sin(t * PI.toFloat()) * 46f * arcSign
                    stars.add(StarCollectible(nextStarId++, sx, sy, sy, radius = 22f * (0.72f + sxScale * 0.28f), phase = i * 0.55f))
                }
            }

            // Pattern 3: Towering ancient Ruin Arch / Sky Citadel Gate OR Giant Forest Canopy
            else -> {
                val colW = (195f + random.nextFloat() * 85f) * sxScale
                val kind = when (world) {
                    WorldTheme.ENCHANTED_FOREST -> ObstacleKind.GIANT_TREE
                    WorldTheme.SKY_KINGDOM -> ObstacleKind.SKY_CITADEL_PILLAR
                    else -> ObstacleKind.RUIN_ARCH
                }
                val bottomTop = (gapCenterY + gapHeight * 0.36f).coerceIn(390f, VIRTUAL_HEIGHT - 230f)

                obstacles.add(
                    createObstacle(
                        x = spawnX,
                        y = bottomTop,
                        width = colW,
                        height = VIRTUAL_HEIGHT - bottomTop + 40f,
                        kind = kind,
                        world = world,
                        isTopAnchored = false,
                        scale = sxScale
                    )
                )

                // Optional companion floating rock overhead only deeper into the adventure
                if (distanceMeters > 340 && random.nextFloat() < 0.55f) {
                    val rockBottom = (bottomTop - gapHeight * 0.88f).coerceAtLeast(110f)
                    if (rockBottom > 120f) {
                        obstacles.add(
                            createObstacle(
                                x = spawnX + 35f * sxScale,
                                y = -20f,
                                width = colW * 0.78f,
                                height = rockBottom + 20f,
                                kind = ObstacleKind.HANGING_ROCK,
                                world = world,
                                isTopAnchored = true,
                                scale = sxScale
                            )
                        )
                    }
                }

                val starY = (bottomTop - 135f).coerceAtLeast(145f)
                for (i in 0 until 3) {
                    val sx = spawnX + colW * 0.5f + (i - 1) * (72f * sxScale)
                    val sy = starY - (if (i == 1) 28f else 0f)
                    stars.add(StarCollectible(nextStarId++, sx, sy, sy, radius = 22f * (0.72f + sxScale * 0.28f), phase = i * 0.7f))
                }
            }
        }

        return SpawnBatch(obstacles, stars)
    }

    private fun createObstacle(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        kind: ObstacleKind,
        world: WorldTheme,
        isTopAnchored: Boolean,
        gentleBob: Boolean = false,
        scale: Float = 1f
    ): Obstacle {
        val seed = random.nextInt(10000)
        val hasRuin = kind == ObstacleKind.RUIN_ARCH ||
            kind == ObstacleKind.SKY_CITADEL_PILLAR ||
            (kind == ObstacleKind.FLOATING_ISLAND && (world == WorldTheme.SKY_KINGDOM || random.nextFloat() < 0.55f)) ||
            (kind == ObstacleKind.CLIFF_SPIRE && world == WorldTheme.ANCIENT_HIGHLANDS && random.nextFloat() < 0.5f)

        val hasVines = (world == WorldTheme.ENCHANTED_FOREST || world == WorldTheme.FLOATING_PARADISE) &&
            (kind == ObstacleKind.FLOATING_ISLAND || kind == ObstacleKind.HANGING_ROCK || kind == ObstacleKind.GIANT_TREE)

        val waterfalls = mutableListOf<WaterfallSpec>()
        val allowWaterfall = kind == ObstacleKind.FLOATING_ISLAND ||
            kind == ObstacleKind.CLIFF_SPIRE ||
            kind == ObstacleKind.SKY_CITADEL_PILLAR
        if (allowWaterfall && random.nextFloat() < (if (world == WorldTheme.FLOATING_PARADISE) 0.85f else 0.62f)) {
            val count = if (width > 280f && random.nextFloat() < 0.45f) 2 else 1
            for (i in 0 until count) {
                val frac = if (count == 1) 0.28f + random.nextFloat() * 0.44f else (if (i == 0) 0.27f else 0.70f)
                val wfWidth = (14f + random.nextFloat() * 14f) * (0.65f + scale * 0.35f)
                val len = if (kind == ObstacleKind.FLOATING_ISLAND) {
                    height * 0.78f + 160f + random.nextFloat() * 180f
                } else {
                    height * 0.92f
                }
                waterfalls.add(
                    WaterfallSpec(
                        offsetXFraction = frac,
                        widthPx = wfWidth,
                        startYFraction = if (kind == ObstacleKind.FLOATING_ISLAND) 0.22f else 0.08f,
                        lengthPx = len
                    )
                )
            }
        }

        val bobAmp = if (gentleBob) 12f + random.nextFloat() * 14f else 0f
        val bobSpeed = if (gentleBob) 0.9f + random.nextFloat() * 0.5f else 0f

        return Obstacle(
            id = nextObstacleId++,
            x = x,
            y = y,
            width = width,
            height = height,
            kind = kind,
            world = world,
            seed = seed,
            hasRuin = hasRuin,
            hasVines = hasVines,
            waterfalls = waterfalls,
            isTopAnchored = isTopAnchored,
            bobAmplitude = bobAmp,
            bobSpeed = bobSpeed,
            bobPhase = random.nextFloat() * (PI.toFloat() * 2f),
            currentY = y
        )
    }
}
