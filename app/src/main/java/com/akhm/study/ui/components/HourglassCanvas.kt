package com.akhm.study.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.akhm.study.ui.theme.LocalNeonPalette

/**
 * 100% native Jetpack Compose Canvas animated liquid-glass hourglass matching CHRONO//GLASS:
 * - Outer 60-second glowing cyan sweep ring
 * - Smoothly draining top golden sand + rising curved bottom mound over each 1-hour cycle
 * - Animated dashed falling sand stream + 5 dropping grains while running
 * - Specular glass shine + cyan->violet caps
 * - 180-degree flip rotation on session Start / Finish
 */
@Composable
fun HourglassCanvas(
    elapsedMs: Long,
    isRunning: Boolean,
    isPaused: Boolean,
    flipTrigger: Int,
    modifier: Modifier = Modifier,
    size: Dp = 188.dp
) {
    val palette = LocalNeonPalette.current
    val flipAngle by animateFloatAsState(
        targetValue = (flipTrigger % 2) * 180f,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "hourglassFlip"
    )

    val infinite = rememberInfiniteTransition(label = "hourglassFlow")
    val streamPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sandStream"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "activeGlow"
    )

    // 1-hour cycle for sand level; 60-second sweep for outer cyan ring
    val totalSeconds = (elapsedMs.coerceAtLeast(0L) / 1000.0).toFloat()
    val hourFraction = if (elapsedMs <= 0L) 0.04f else ((totalSeconds % 3600f) / 3600f).coerceIn(0.03f, 0.97f)
    val minuteSweepDegrees = ((elapsedMs.coerceAtLeast(0L) % 60_000L) / 60_000f) * 360f

    val sandMain = palette.sand
    val sandHighlight = palette.sandTop
    val accent = palette.accent
    val accent2 = palette.accent2
    val glassRim = if (isRunning) palette.lineBright else palette.glassEdge
    val ringTrack = palette.line

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = flipAngle }
    ) {
        val w = this.size.width
        val h = this.size.height
        // Coordinate space mapped from 200x220 reference viewport
        val sx = w / 200f
        val sy = h / 220f
        fun px(x: Float) = x * sx
        fun py(y: Float) = y * sy

        // 1. Ambient active glow halo behind hourglass
        if (isRunning || isPaused) {
            val haloColor = if (isRunning) accent else palette.warn
            val haloAlpha = if (isRunning) 0.22f * glowPulse else 0.14f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(haloColor.copy(alpha = haloAlpha), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(w * 0.5f, h * 0.5f)
            )
        }

        // 2. Outer 60-second circular track & glowing sweep arc
        val ringPad = 6f * sx
        val ringDiameter = minOf(w, h) - ringPad * 2f
        val ringTopLeft = Offset((w - ringDiameter) * 0.5f, (h - ringDiameter) * 0.5f)
        val ringSize = Size(ringDiameter, ringDiameter)

        drawArc(
            color = ringTrack,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = ringTopLeft,
            size = ringSize,
            style = Stroke(width = 2.2f * sx)
        )
        if (elapsedMs > 0L) {
            val arcColor = if (isPaused) palette.warn else accent
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(arcColor.copy(alpha = 0.35f), arcColor, accent2, arcColor)
                ),
                startAngle = -90f,
                sweepAngle = minuteSweepDegrees.coerceAtLeast(3f),
                useCenter = false,
                topLeft = ringTopLeft,
                size = ringSize,
                style = Stroke(width = 3.2f * sx, cap = StrokeCap.Round)
            )
        }

        // 3. Glass bulb silhouette path (matches CHRONO//GLASS hourglass geometry)
        val bulbPath = Path().apply {
            moveTo(px(46f), py(36f))
            lineTo(px(46f), py(62f))
            cubicTo(px(46f), py(86f), px(94f), py(96f), px(95f), py(108f))
            lineTo(px(95f), py(112f))
            cubicTo(px(94f), py(124f), px(46f), py(134f), px(46f), py(158f))
            lineTo(px(46f), py(184f))
            lineTo(px(154f), py(184f))
            lineTo(px(154f), py(158f))
            cubicTo(px(154f), py(134f), px(106f), py(124f), px(105f), py(112f))
            lineTo(px(105f), py(108f))
            cubicTo(px(106f), py(96f), px(154f), py(86f), px(154f), py(62f))
            lineTo(px(154f), py(36f))
            close()
        }

        // Glass interior subtle fill
        drawPath(
            path = bulbPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.45f),
                    accent.copy(alpha = if (palette.isDark) 0.04f else 0.08f),
                    Color.Transparent
                ),
                start = Offset(px(46f), py(36f)),
                end = Offset(px(154f), py(184f))
            )
        )

        // 4. Clipped Golden Sand (draining top chamber + rising bottom mound)
        clipPath(bulbPath) {
            // Top chamber: y from 42 (full) to 108 (empty)
            val topRemain = 1f - hourFraction
            val topY = 108f - (topRemain * 62f)
            val topSandPath = Path().apply {
                moveTo(px(42f), py(topY))
                quadraticTo(px(100f), py(topY + 6f * topRemain), px(158f), py(topY))
                lineTo(px(158f), py(110f))
                lineTo(px(42f), py(110f))
                close()
            }
            drawPath(
                path = topSandPath,
                brush = Brush.verticalGradient(
                    colors = listOf(sandHighlight, sandMain),
                    startY = py(topY),
                    endY = py(110f)
                )
            )

            // Bottom chamber: rising mound from 184 up toward 124
            val bottomHeight = hourFraction * 56f
            val baseY = 184f - (bottomHeight * 0.55f)
            val peakY = 184f - bottomHeight - 8f
            val bottomSandPath = Path().apply {
                moveTo(px(42f), py(188f))
                lineTo(px(42f), py(baseY))
                quadraticTo(px(100f), py(peakY), px(158f), py(baseY))
                lineTo(px(158f), py(188f))
                close()
            }
            drawPath(
                path = bottomSandPath,
                brush = Brush.verticalGradient(
                    colors = listOf(sandHighlight, sandMain, sandMain.copy(alpha = 0.85f)),
                    startY = py(peakY),
                    endY = py(188f)
                )
            )

            // Falling sand stream + 5 glowing dropping grains while running
            if (isRunning) {
                val streamStartY = py(109f)
                val streamEndY = py(peakY.coerceAtMost(182f))
                drawLine(
                    color = sandHighlight.copy(alpha = 0.92f),
                    start = Offset(px(100f), streamStartY),
                    end = Offset(px(100f), streamEndY),
                    strokeWidth = 2.4f * sx,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        intervals = floatArrayOf(5f * sy, 4f * sy),
                        phase = -streamPhase * 18f * sy
                    )
                )

                val span = (streamEndY - streamStartY).coerceAtLeast(10f)
                for (i in 0 until 5) {
                    val t = (streamPhase + i * 0.2f) % 1f
                    val gy = streamStartY + t * span
                    val gx = px(100f + ((i % 3) - 1) * 1.4f * t)
                    drawCircle(
                        color = sandHighlight.copy(alpha = (1f - t * 0.35f)),
                        radius = (1.8f - t * 0.4f) * sx,
                        center = Offset(gx, gy)
                    )
                }
            }
        }

        // 5. Glass bulb outline + specular highlight
        drawPath(
            path = bulbPath,
            color = glassRim,
            style = Stroke(width = 2.2f * sx)
        )
        // Left specular reflection curve
        val shinePath = Path().apply {
            moveTo(px(56f), py(48f))
            quadraticTo(px(56f), py(76f), px(82f), py(94f))
        }
        drawPath(
            path = shinePath,
            color = Color.White.copy(alpha = if (palette.isDark) 0.34f else 0.65f),
            style = Stroke(width = 2.2f * sx, cap = StrokeCap.Round)
        )

        // 6. Top & bottom liquid-neon caps
        val capBrush = Brush.horizontalGradient(listOf(accent, accent2))
        drawRoundRect(
            brush = capBrush,
            topLeft = Offset(px(36f), py(28f)),
            size = Size(px(128f), py(9f)),
            cornerRadius = CornerRadius(4.5f * sx, 4.5f * sy)
        )
        drawRoundRect(
            brush = capBrush,
            topLeft = Offset(px(36f), py(183f)),
            size = Size(px(128f), py(9f)),
            cornerRadius = CornerRadius(4.5f * sx, 4.5f * sy)
        )
    }
}
