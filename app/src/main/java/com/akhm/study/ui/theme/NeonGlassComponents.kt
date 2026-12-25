package com.akhm.study.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * CHRONO//GLASS liquid-mirror ambient backdrop:
 * - Deep navy/indigo gradient base
 * - 3 slowly drifting radial glow orbs (cyan, violet, warm sand amber)
 * - Subtle 36dp HUD grid faded toward edges
 * - Smooth vertical cyan mirror scanline sweep
 */
@Composable
fun NeonGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalNeonPalette.current
    val infinite = rememberInfiniteTransition(label = "chronoBackdrop")

    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbDrift"
    )
    val scanProgress by infinite.animateFloat(
        initialValue = -0.15f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9_500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mirrorScanline"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.bg0, palette.bg1, palette.bg0)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Drifting radial ambient orbs (cyan, violet, warm sand)
            val orb1Center = Offset(
                x = w * (0.16f + 0.05f * cos(drift)),
                y = h * (0.14f + 0.04f * sin(drift))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orbCyan, Color.Transparent),
                    center = orb1Center,
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = orb1Center
            )

            val orb2Center = Offset(
                x = w * (0.86f + 0.05f * sin(drift * 0.8f)),
                y = h * (0.34f + 0.05f * cos(drift * 0.8f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orbViolet, Color.Transparent),
                    center = orb2Center,
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = orb2Center
            )

            val orb3Center = Offset(
                x = w * (0.52f + 0.06f * cos(drift + 1.8f)),
                y = h * (0.86f + 0.04f * sin(drift + 1.8f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orbAmber, Color.Transparent),
                    center = orb3Center,
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = orb3Center
            )

            // 2. Subtle 36dp HUD grid
            val step = 36.dp.toPx()
            var x = 0f
            while (x <= w) {
                val edgeFade = 1f - kotlin.math.abs((x / w) - 0.5f) * 1.4f
                if (edgeFade > 0.08f) {
                    drawLine(
                        color = palette.gridLine.copy(alpha = palette.gridLine.alpha * edgeFade),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1f
                    )
                }
                x += step
            }
            var y = 0f
            while (y <= h) {
                val edgeFade = 1f - kotlin.math.abs((y / h) - 0.45f) * 1.35f
                if (edgeFade > 0.08f) {
                    drawLine(
                        color = palette.gridLine.copy(alpha = palette.gridLine.alpha * edgeFade),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                }
                y += step
            }

            // 3. Moving horizontal mirror scanline
            val scanY = h * scanProgress
            val bandHalf = 28.dp.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.accent.copy(alpha = if (palette.isDark) 0.07f else 0.04f),
                        Color.Transparent
                    ),
                    startY = scanY - bandHalf,
                    endY = scanY + bandHalf
                ),
                topLeft = Offset(0f, scanY - bandHalf),
                size = androidx.compose.ui.geometry.Size(w, bandHalf * 2f)
            )
        }
        content()
    }
}

/**
 * Liquid-mirror glass card with crisp top glass rim, subtle cyan/violet border,
 * and gentle diagonal specular sheen.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    cornerRadius: Dp = 24.dp,
    highlightBorder: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalNeonPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val baseFill = if (strong) palette.glassStrong else palette.glass
    val borderBrush = if (highlightBorder) {
        Brush.linearGradient(
            colors = listOf(palette.lineBright, palette.accent2.copy(alpha = 0.45f), palette.glassEdge)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(palette.glassEdge, palette.line, palette.line.copy(alpha = 0.55f))
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        baseFill,
                        baseFill.copy(alpha = (baseFill.alpha * 0.92f).coerceIn(0.4f, 0.95f))
                    )
                )
            )
            .drawBehind {
                // Diagonal liquid-mirror top-left sheen
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.07f else 0.35f),
                            Color.Transparent,
                            palette.accent.copy(alpha = if (palette.isDark) 0.04f else 0.03f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                )
            }
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content
    )
}

@Composable
fun HudSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonPalette.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "//",
            color = palette.accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text.uppercase(),
            color = palette.mute,
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.6.sp
        )
    }
}

@Composable
fun NeonPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentOverride: Color? = null
) {
    val palette = LocalNeonPalette.current
    val shape = RoundedCornerShape(16.dp)
    val startColor = accentOverride ?: palette.accent
    val endColor = if (accentOverride != null) accentOverride.copy(alpha = 0.85f) else palette.accent2
    val fgColor = if (accentOverride == null && palette.isDark) Color(0xFF04101D) else Color.White

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = palette.line
        ),
        modifier = modifier.height(50.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (enabled) {
                        Brush.horizontalGradient(listOf(startColor, endColor))
                    } else {
                        Brush.horizontalGradient(listOf(palette.line, palette.line))
                    },
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (enabled) fgColor else palette.mute,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
fun NeonSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = LocalNeonPalette.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (enabled) palette.glassEdge else palette.line),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = palette.glassStrong.copy(alpha = 0.55f),
            contentColor = palette.ink
        ),
        modifier = modifier.height(50.dp)
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun NeonDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = LocalNeonPalette.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (enabled) palette.bad.copy(alpha = 0.7f) else palette.line),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = palette.bad.copy(alpha = 0.14f),
            contentColor = palette.bad
        ),
        modifier = modifier.height(48.dp)
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonPalette.current
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(palette.glassStrong)
            .border(1.dp, dotColor.copy(alpha = 0.42f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            color = palette.ink,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1
        )
    }
}
