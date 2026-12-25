package com.akhm.study.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhm.study.domain.StudyTime
import com.akhm.study.ui.theme.LocalNeonPalette

/**
 * Animated per-digit tabular monospace study clock matching CHRONO//GLASS:
 * - Hours & minutes in crisp ink (with cyan glow while running)
 * - Seconds in radiant golden sand
 * - Automatic font scaling for 2, 3, or 4-digit hours
 * - Portrait stacked Focus/Zen mode support
 */
@Composable
fun AnimatedStudyClock(
    elapsedMs: Long,
    isRunning: Boolean,
    modifier: Modifier = Modifier,
    stackedPortrait: Boolean = false,
    large: Boolean = false
) {
    val palette = LocalNeonPalette.current
    val (h, m, s) = StudyTime.clockParts(elapsedMs)

    val mainColor = palette.ink
    val secColor = palette.sand
    val colonColor = if (isRunning) palette.accent else palette.mute

    val mainGlow = if (isRunning && palette.isDark) {
        Shadow(color = palette.accent.copy(alpha = 0.42f), offset = Offset(0f, 0f), blurRadius = 22f)
    } else {
        null
    }
    val secGlow = if (isRunning && palette.isDark) {
        Shadow(color = palette.sand.copy(alpha = 0.45f), offset = Offset(0f, 0f), blurRadius = 18f)
    } else {
        null
    }

    if (stackedPortrait) {
        val digitSize = when {
            h.length >= 4 -> 58.sp
            h.length == 3 -> 68.sp
            else -> 78.sp
        }
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            StackedUnitRow(value = h, label = "HRS", fontSize = digitSize, color = mainColor, shadow = mainGlow)
            Spacer(Modifier.height(4.dp))
            StackedUnitRow(value = m, label = "MIN", fontSize = digitSize, color = mainColor, shadow = mainGlow)
            Spacer(Modifier.height(4.dp))
            StackedUnitRow(value = s, label = "SEC", fontSize = (digitSize.value * 0.84f).sp, color = secColor, shadow = secGlow)
        }
    } else {
        val baseSize = when {
            large && h.length >= 4 -> 42.sp
            large && h.length == 3 -> 48.sp
            large -> 56.sp
            h.length >= 4 -> 34.sp
            h.length == 3 -> 40.sp
            else -> 46.sp
        }
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            AnimatedDigits(text = h, fontSize = baseSize, color = mainColor, shadow = mainGlow)
            ClockColon(fontSize = baseSize, color = colonColor)
            AnimatedDigits(text = m, fontSize = baseSize, color = mainColor, shadow = mainGlow)
            ClockColon(fontSize = baseSize, color = colonColor)
            AnimatedDigits(text = s, fontSize = baseSize, color = secColor, shadow = secGlow)
        }
    }
}

@Composable
private fun StackedUnitRow(
    value: String,
    label: String,
    fontSize: TextUnit,
    color: Color,
    shadow: Shadow?
) {
    val palette = LocalNeonPalette.current
    Row(verticalAlignment = Alignment.Bottom) {
        AnimatedDigits(text = value, fontSize = fontSize, color = color, shadow = shadow)
        Text(
            text = label,
            color = palette.mute,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            letterSpacing = 1.6.sp,
            modifier = Modifier.padding(start = 8.dp, bottom = 12.dp)
        )
    }
}

@Composable
private fun ClockColon(fontSize: TextUnit, color: Color) {
    Text(
        text = ":",
        color = color,
        style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            fontFeatureSettings = "tnum"
        ),
        modifier = Modifier.padding(horizontal = 2.dp)
    )
}

@Composable
private fun AnimatedDigits(
    text: String,
    fontSize: TextUnit,
    color: Color,
    shadow: Shadow?
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        text.forEach { ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    (slideInVertically(tween(180)) { height -> height / 2 } + fadeIn(tween(160)))
                        .togetherWith(slideOutVertically(tween(160)) { height -> -height / 2 } + fadeOut(tween(140)))
                },
                label = "digitTick"
            ) { digit ->
                Text(
                    text = digit.toString(),
                    color = color,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSize,
                        letterSpacing = (-1).sp,
                        fontFeatureSettings = "tnum",
                        shadow = shadow
                    )
                )
            }
        }
    }
}
