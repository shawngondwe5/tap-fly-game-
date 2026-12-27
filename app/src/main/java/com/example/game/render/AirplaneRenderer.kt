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
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.abs
import kotlin.math.sin

/**
 * Hand-crafted Canvas illustration of the Windspire expedition plane.
 * Pre-allocates static paths, brushes, and strokes for zero-jank 60fps+ rendering.
 */
object AirplaneRenderer {
    private val OutlineColor = Color(0xFF102C38)
    private val OutlineSoft = Color(0x99102C38)
    private val ShadowColor = Color(0x2805202E)
    private val CrimsonMain = Color(0xFFE0593A)
    private val CrimsonDeep = Color(0xFFA9371E)
    private val CreamLight = Color(0xFFFFF8EA)
    private val CreamShade = Color(0xFFE2D4B7)
    private val BrassColor = Color(0xFFD6A84C)
    private val GlassDark = Color(0xFF1E5366)
    private val GlassHighlight = Color(0xFFBDF7FA)
    private val GlassHighlightSoft = Color(0xD9BDF7FA)
    private val ScarfGold = Color(0xFFF6C453)
    private val AviatorHelmet = Color(0xFF5C3E2B)
    private val NavClimb = Color(0xFFFFF799)
    private val NavCruise = Color(0xFF7CF0F5)
    private val PropBlur = Color(0x66FFFFFF)
    private val PropBlade = Color(0xCC2C3E4A)

    private val StrokeScarf = Stroke(width = 1.6f)
    private val StrokeTail = Stroke(width = 2.6f)
    private val StrokeCanopy = Stroke(width = 2.4f)
    private val StrokeGlint = Stroke(width = 2.4f, cap = StrokeCap.Round)
    private val StrokeGear = Stroke(width = 2.0f)
    private val StrokeFuselage = Stroke(width = 2.8f)
    private val StrokeWing = Stroke(width = 2.3f)
    private val StrokeSpinner = Stroke(width = 2.2f)

    private val TailBrush = Brush.verticalGradient(
        colors = listOf(CrimsonMain, CrimsonDeep),
        startY = -31f,
        endY = -6f
    )
    private val FuselageBrush = Brush.verticalGradient(
        colors = listOf(CreamLight, CreamShade, CrimsonMain),
        startY = -14f,
        endY = 16f
    )
    private val CowlingBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFFFFE59E), BrassColor, Color(0xFF8C6624)),
        startY = -11f,
        endY = 13f
    )
    private val WingBrush = Brush.linearGradient(
        colors = listOf(CrimsonMain, CrimsonDeep),
        start = Offset(0f, 1f),
        end = Offset(0f, 12f)
    )

    private val TailPath = Path().apply {
        moveTo(-54f, -6f)
        quadraticTo(-58f, -29f, -44f, -31f)
        lineTo(-32f, -10f)
        close()
    }
    private val FuselagePath = Path().apply {
        moveTo(-54f, -2f)
        quadraticTo(-28f, -14f, 12f, -13f)
        quadraticTo(42f, -12f, 48f, -2f)
        quadraticTo(49f, 9f, 38f, 13f)
        quadraticTo(4f, 17f, -46f, 6f)
        quadraticTo(-56f, 4f, -54f, -2f)
        close()
    }
    private val StripePath = Path().apply {
        moveTo(-51f, 0f)
        quadraticTo(-10f, -2f, 44f, 1f)
        lineTo(43f, 8f)
        quadraticTo(-10f, 12f, -49f, 5f)
        close()
    }
    private val SpinnerPath = Path().apply {
        moveTo(45f, -7f)
        quadraticTo(59f, 0f, 45f, 8f)
        close()
    }
    private val WingPath = Path().apply {
        moveTo(-14f, 1f)
        lineTo(24f, 1f)
        quadraticTo(28f, 9f, 14f, 12f)
        lineTo(-22f, 11f)
        quadraticTo(-26f, 5f, -14f, 1f)
        close()
    }
    private val ScarfPath = Path()

    fun DrawScope.drawAirplane(
        x: Float,
        y: Float,
        angleDeg: Float,
        propellerPhase: Float,
        elapsedTime: Float,
        isClimbing: Boolean,
        scale: Float = 1.0f
    ) {
        withTransform({
            translate(left = x, top = y)
            rotate(degrees = angleDeg, pivot = Offset.Zero)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            // 1. Subtle soft sky drop shadow below wings
            drawOval(
                color = ShadowColor,
                topLeft = Offset(-46f, 20f),
                size = Size(92f, 18f)
            )

            // 2. Fluttering golden aviator scarf trailing in slipstream
            val scarfWave1 = sin(elapsedTime * 22f) * (if (isClimbing) 8f else 5f)
            val scarfWave2 = sin(elapsedTime * 22f - 1.3f) * (if (isClimbing) 12f else 8f)
            ScarfPath.rewind()
            ScarfPath.moveTo(-4f, -15f)
            ScarfPath.quadraticTo(-24f, -17f + scarfWave1, -42f, -14f + scarfWave2)
            ScarfPath.lineTo(-40f, -8f + scarfWave2)
            ScarfPath.quadraticTo(-22f, -11f + scarfWave1, -4f, -10f)
            ScarfPath.close()
            drawPath(ScarfPath, color = ScarfGold)
            drawPath(ScarfPath, color = OutlineSoft, style = StrokeScarf)

            // 3. Far upper tail fin
            drawPath(path = TailPath, brush = TailBrush)
            drawLine(
                color = CreamLight,
                start = Offset(-48f, -19f),
                end = Offset(-39f, -15f),
                strokeWidth = 4.5f,
                cap = StrokeCap.Round
            )
            drawPath(TailPath, color = OutlineColor, style = StrokeTail)

            // 4. Glass cockpit canopy & tiny aviator silhouette
            drawOval(color = GlassDark, topLeft = Offset(-18f, -22f), size = Size(30f, 18f))
            drawCircle(color = AviatorHelmet, radius = 5.5f, center = Offset(-4f, -14f))
            drawCircle(color = GlassHighlight, radius = 2.2f, center = Offset(-1f, -15f))
            drawArc(
                color = GlassHighlightSoft,
                startAngle = 200f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(-15f, -20f),
                size = Size(24f, 13f),
                style = StrokeGlint
            )
            drawOval(color = OutlineColor, topLeft = Offset(-18f, -22f), size = Size(30f, 18f), style = StrokeCanopy)

            // 5. Rear landing gear pontoon / wheel strut
            drawLine(
                color = BrassColor,
                start = Offset(10f, 12f),
                end = Offset(16f, 25f),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawOval(color = CrimsonDeep, topLeft = Offset(7f, 22f), size = Size(22f, 9f))
            drawOval(color = OutlineColor, topLeft = Offset(7f, 22f), size = Size(22f, 9f), style = StrokeGear)

            // 6. Main streamlined fuselage
            drawPath(path = FuselagePath, brush = FuselageBrush)
            drawPath(StripePath, color = CrimsonMain)

            // Brass engine cowling band
            drawRoundRect(
                brush = CowlingBrush,
                topLeft = Offset(34f, -10.5f),
                size = Size(12f, 22.5f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            drawPath(SpinnerPath, color = CrimsonDeep)
            drawPath(SpinnerPath, color = OutlineColor, style = StrokeSpinner)
            drawPath(FuselagePath, color = OutlineColor, style = StrokeFuselage)

            // 7. Swept foreground wing
            drawPath(path = WingPath, brush = WingBrush)
            drawCircle(
                color = if (isClimbing) NavClimb else NavCruise,
                radius = 3.2f,
                center = Offset(22f, 6f)
            )
            drawPath(WingPath, color = OutlineColor, style = StrokeWing)

            // Tail horizontal stabilizer
            drawRoundRect(
                color = CrimsonDeep,
                topLeft = Offset(-57f, -2f),
                size = Size(18f, 6.5f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawRoundRect(
                color = OutlineColor,
                topLeft = Offset(-57f, -2f),
                size = Size(18f, 6.5f),
                cornerRadius = CornerRadius(3f, 3f),
                style = StrokeGear
            )

            // 8. Rapidly spinning blurred propeller disc & blades
            val bladeStretch = 0.25f + 0.75f * abs(sin(propellerPhase))
            drawOval(color = PropBlur, topLeft = Offset(49f, -28f), size = Size(8f, 56f))
            drawOval(
                color = PropBlade,
                topLeft = Offset(51f, -28f * bladeStretch),
                size = Size(4.5f, 56f * bladeStretch)
            )
        }
    }
}
