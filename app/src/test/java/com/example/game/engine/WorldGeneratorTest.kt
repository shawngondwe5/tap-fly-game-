package com.example.game.engine

import com.example.game.model.VIRTUAL_HEIGHT
import com.example.game.model.WorldTheme
import kotlin.random.Random
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldGeneratorTest {
    @Test
    fun everyWorldProducesPlayableObstaclesAndCollectibles() {
        WorldTheme.entries.forEachIndexed { index, world ->
            val generator = WorldGenerator(Random(index + 41))
            repeat(40) { step ->
                val batch = generator.spawnNext(
                    spawnX = 900f + step * 520f,
                    distanceMeters = step * 75,
                    world = world,
                    scale = 0.72f
                )

                assertTrue("$world should generate obstacles", batch.obstacles.isNotEmpty())
                assertTrue("$world should generate collectibles", batch.stars.isNotEmpty())
                batch.obstacles.forEach { obstacle ->
                    assertTrue("Obstacle width must be positive", obstacle.width > 0f)
                    assertTrue("Obstacle height must be positive", obstacle.height > 0f)
                    assertTrue("Obstacle must retain its biome", obstacle.world == world)
                    assertTrue("Obstacle must have a valid vertical origin", obstacle.y < VIRTUAL_HEIGHT + obstacle.height)
                }
                batch.stars.forEach { star ->
                    assertTrue("Star radius must be positive", star.radius > 0f)
                    assertTrue("Star must remain within the flight world", star.baseY in 0f..VIRTUAL_HEIGHT)
                }
            }
        }
    }

    @Test
    fun generatedObstacleAndStarIdsRemainUniqueAcrossBatches() {
        val generator = WorldGenerator(Random(2026))
        val obstacleIds = mutableSetOf<Long>()
        val starIds = mutableSetOf<Long>()

        repeat(80) { step ->
            val batch = generator.spawnNext(1000f + step * 480f, step * 50, WorldTheme.FLOATING_PARADISE)
            batch.obstacles.forEach { assertTrue("Duplicate obstacle id: ${it.id}", obstacleIds.add(it.id)) }
            batch.stars.forEach { assertTrue("Duplicate star id: ${it.id}", starIds.add(it.id)) }
        }
    }
}
