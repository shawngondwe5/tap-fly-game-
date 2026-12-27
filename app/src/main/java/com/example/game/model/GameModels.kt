package com.example.game.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.R

const val VIRTUAL_HEIGHT = 1000f

enum class GamePhase {
    MENU,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class LiftSensitivity(
    @StringRes val labelRes: Int,
    val climbAccel: Float,
    val gravityAccel: Float,
    val maxClimbSpeed: Float,
    val maxFallSpeed: Float
) {
    GENTLE(
        labelRes = R.string.settings_sensitivity_gentle,
        climbAccel = -690f,
        gravityAccel = 520f,
        maxClimbSpeed = -310f,
        maxFallSpeed = 290f
    ),
    BALANCED(
        labelRes = R.string.settings_sensitivity_balanced,
        climbAccel = -840f,
        gravityAccel = 630f,
        maxClimbSpeed = -360f,
        maxFallSpeed = 340f
    ),
    AGILE(
        labelRes = R.string.settings_sensitivity_agile,
        climbAccel = -1040f,
        gravityAccel = 790f,
        maxClimbSpeed = -430f,
        maxFallSpeed = 400f
    )
}

enum class WorldTheme(
    @StringRes val nameRes: Int,
    @DrawableRes val backdropRes: Int,
    val skyTintTop: Color,
    val skyTintBottom: Color,
    val sunColor: Color,
    val fogColor: Color,
    val cloudHighlight: Color,
    val cloudShadow: Color,
    val rockDark: Color,
    val rockMid: Color,
    val rockLight: Color,
    val foliageDark: Color,
    val foliageMid: Color,
    val foliageLight: Color,
    val ruinLight: Color,
    val ruinDark: Color,
    val waterfallCore: Color,
    val waterfallEdge: Color,
    val distantSilhouette: Color,
    val particleColor: Color,
    val birdColor: Color
) {
    FLOATING_PARADISE(
        nameRes = R.string.world_floating_paradise,
        backdropRes = R.drawable.img_world_paradise,
        skyTintTop = Color(0xFF0A66A6),
        skyTintBottom = Color(0xFF4CD6DF),
        sunColor = Color(0xFFFFF4C7),
        fogColor = Color(0x5575E7E8),
        cloudHighlight = Color(0xEFFFFFFF),
        cloudShadow = Color(0x8864BCD4),
        rockDark = Color(0xFF143C4A),
        rockMid = Color(0xFF235969),
        rockLight = Color(0xFF468391),
        foliageDark = Color(0xFF124633),
        foliageMid = Color(0xFF28824E),
        foliageLight = Color(0xFF66CF7B),
        ruinLight = Color(0xFFD9CBA6),
        ruinDark = Color(0xFF8C7B5C),
        waterfallCore = Color(0xFFF2FEFF),
        waterfallEdge = Color(0xAA6ADEEB),
        distantSilhouette = Color(0xFF227B93),
        particleColor = Color(0xCCFFF8D6),
        birdColor = Color(0xEEFFFFFF)
    ),
    ANCIENT_HIGHLANDS(
        nameRes = R.string.world_ancient_highlands,
        backdropRes = R.drawable.img_world_highlands,
        skyTintTop = Color(0xFF2B5B73),
        skyTintBottom = Color(0xFF9ACBD4),
        sunColor = Color(0xFFF7F0DA),
        fogColor = Color(0x66B0D5DC),
        cloudHighlight = Color(0xE6F4F9FA),
        cloudShadow = Color(0x885C8496),
        rockDark = Color(0xFF253742),
        rockMid = Color(0xFF3E5563),
        rockLight = Color(0xFF728D99),
        foliageDark = Color(0xFF1E3E38),
        foliageMid = Color(0xFF386655),
        foliageLight = Color(0xFF79A383),
        ruinLight = Color(0xFFE0CCA2),
        ruinDark = Color(0xFF917A53),
        waterfallCore = Color(0xFFEEF9FC),
        waterfallEdge = Color(0x998BC8D6),
        distantSilhouette = Color(0xFF487382),
        particleColor = Color(0xBBEEF7F9),
        birdColor = Color(0xDDEAF5F7)
    ),
    ENCHANTED_FOREST(
        nameRes = R.string.world_enchanted_forest,
        backdropRes = R.drawable.img_world_forest,
        skyTintTop = Color(0xFF0D4A3F),
        skyTintBottom = Color(0xFF7AC48E),
        sunColor = Color(0xFFFFEE9F),
        fogColor = Color(0x5A9DE0A8),
        cloudHighlight = Color(0xDDF4FFE6),
        cloudShadow = Color(0x803C8265),
        rockDark = Color(0xFF17362D),
        rockMid = Color(0xFF2A5949),
        rockLight = Color(0xFF548A6F),
        foliageDark = Color(0xFF0D3824),
        foliageMid = Color(0xFF227A43),
        foliageLight = Color(0xFF81DA6B),
        ruinLight = Color(0xFFC8C299),
        ruinDark = Color(0xFF6B7352),
        waterfallCore = Color(0xFFE8FFF8),
        waterfallEdge = Color(0x9957CFAF),
        distantSilhouette = Color(0xFF1D624F),
        particleColor = Color(0xDDFFF089),
        birdColor = Color(0xE8F6FFDC)
    ),
    SKY_KINGDOM(
        nameRes = R.string.world_sky_kingdom,
        backdropRes = R.drawable.img_world_sky_kingdom,
        skyTintTop = Color(0xFF1C629B),
        skyTintBottom = Color(0xFFF6C080),
        sunColor = Color(0xFFFFE1A0),
        fogColor = Color(0x52FFD299),
        cloudHighlight = Color(0xF5FFF3DB),
        cloudShadow = Color(0x8C9E8CA8),
        rockDark = Color(0xFF333C52),
        rockMid = Color(0xFF565E73),
        rockLight = Color(0xFF9997A1),
        foliageDark = Color(0xFF254738),
        foliageMid = Color(0xFF427A55),
        foliageLight = Color(0xFF96B86D),
        ruinLight = Color(0xFFFFF2D4),
        ruinDark = Color(0xFFA88F6A),
        waterfallCore = Color(0xFFFFFCF0),
        waterfallEdge = Color(0xAA9EDDF0),
        distantSilhouette = Color(0xFF6B7F9E),
        particleColor = Color(0xE6FFE08A),
        birdColor = Color(0xF2FFF7E0)
    )
}

enum class ObstacleKind {
    FLOATING_ISLAND,    // Mid-air or upper-hanging craggy island with trees & optional waterfall
    CLIFF_SPIRE,        // Rising bottom mountain cliff/peak with waterfall & pines
    HANGING_ROCK,       // Upper stalactite rock cluster hanging from cloud edge
    GIANT_TREE,         // Towering ancient canopy pillar rising from the mist
    RUIN_ARCH,          // Paired sandstone pillar gate with a carved ruin bridge overhead
    SKY_CITADEL_PILLAR  // Tall floating sandstone tower with glowing archways
}

data class WaterfallSpec(
    val offsetXFraction: Float, // 0..1 across obstacle width
    val widthPx: Float,
    val startYFraction: Float,  // relative to obstacle top
    val lengthPx: Float
)

data class Obstacle(
    val id: Long,
    var x: Float,
    val y: Float,               // top of bounding box
    val width: Float,
    val height: Float,
    val kind: ObstacleKind,
    val world: WorldTheme,
    val seed: Int,
    val hasRuin: Boolean = false,
    val hasVines: Boolean = false,
    val waterfalls: List<WaterfallSpec> = emptyList(),
    val isTopAnchored: Boolean = false,
    var passed: Boolean = false,
    var nearMissed: Boolean = false,
    val bobAmplitude: Float = 0f,
    val bobSpeed: Float = 0f,
    val bobPhase: Float = 0f,
    var currentY: Float = y
)

data class StarCollectible(
    val id: Long,
    var x: Float,
    val baseY: Float,
    var y: Float = baseY,
    val radius: Float = 22f,
    val phase: Float = 0f,
    var collected: Boolean = false
)

enum class ParticleKind {
    EXHAUST,
    SPARKLE,
    WATER_MIST,
    POLLEN,
    WIND_STREAK,
    DEBRIS,
    RING
}

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var maxSize: Float,
    var life: Float,
    var maxLife: Float,
    val color: Color,
    val kind: ParticleKind
)

data class TrailPoint(
    val x: Float,
    val y: Float,
    val alpha: Float,
    val climbFactor: Float
)

data class CloudPuff(
    var x: Float,
    val y: Float,
    val scale: Float,
    val speedFactor: Float,
    val seed: Int,
    val layer: Int // 0 = far, 1 = mid, 2 = foreground wispy
)

data class DistantSpire(
    var x: Float,
    val baseY: Float,
    val width: Float,
    val height: Float,
    val speedFactor: Float,
    val hasWaterfall: Boolean,
    val hasRuin: Boolean,
    val seed: Int
)

data class Bird(
    var x: Float,
    var y: Float,
    val baseY: Float,
    val speed: Float,
    val size: Float,
    val wingPhase: Float,
    val flapSpeed: Float,
    val waveAmp: Float
)

data class GameSettings(
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val engineEnabled: Boolean = true,
    val liftSensitivity: LiftSensitivity = LiftSensitivity.BALANCED
)

data class GameHudState(
    val phase: GamePhase = GamePhase.MENU,
    val score: Int = 0,
    val bestScore: Int = 0,
    val distanceMeters: Int = 0,
    val bestDistanceMeters: Int = 0,
    val starsThisRun: Int = 0,
    val totalStars: Int = 0,
    val isNewRecord: Boolean = false,
    val currentWorld: WorldTheme = WorldTheme.FLOATING_PARADISE,
    val worldBannerTextRes: Int? = null,
    val worldBannerVisible: Boolean = false,
    val comboCount: Int = 0,
    val settings: GameSettings = GameSettings(),
    val showControlHint: Boolean = false,
    val nearMissFlash: Boolean = false
)
