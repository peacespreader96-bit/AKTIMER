package com.akhm.study.ui.screens

import android.app.Activity
import android.content.res.Configuration
import android.graphics.Bitmap
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhm.study.domain.StudyArchive
import com.akhm.study.ui.components.AnimatedStudyClock
import com.akhm.study.ui.components.HourglassCanvas
import com.akhm.study.ui.theme.GlassPanel
import com.akhm.study.ui.theme.LocalNeonPalette
import com.akhm.study.ui.theme.StatusPill

/**
 * Full-screen Zen Focus Mode:
 * - Keeps screen awake via FLAG_KEEP_SCREEN_ON
 * - Portrait stacked giant clock + animated hourglass
 * - Landscape side-by-side hourglass + wide clock
 * - Floating top-right glass quick controls (Pause/Resume, Save, Exit)
 */
@Composable
fun FocusModeScreen(
    archive: StudyArchive,
    photoBitmaps: List<Bitmap>,
    nowMs: Long,
    flipTrigger: Int,
    onToggleSession: () -> Unit,
    onFinishSession: () -> Unit,
    onExitFocus: () -> Unit
) {
    val palette = LocalNeonPalette.current
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val isPortrait = config.orientation == Configuration.ORIENTATION_PORTRAIT

    val active = archive.active
    val isRunning = active?.isRunning == true
    val isPaused = active != null && !active.isRunning
    val elapsedMs = active?.elapsedAt(nowMs) ?: 0L

    BackHandler(onBack = onExitFocus)

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        // Floating top-right Zen quick controls
        GlassPanel(
            modifier = Modifier.align(Alignment.TopEnd),
            strong = true,
            cornerRadius = 999.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onToggleSession,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isRunning) palette.warn.copy(alpha = 0.18f) else palette.accent.copy(alpha = 0.18f))
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (isRunning) "Pause" else "Start or Resume",
                        tint = if (isRunning) palette.warn else palette.accent
                    )
                }
                if (active != null) {
                    IconButton(
                        onClick = onFinishSession,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.ok.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Save,
                            contentDescription = "Finish and Save",
                            tint = palette.ok
                        )
                    }
                }
                IconButton(
                    onClick = onExitFocus,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.glass)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Exit Zen Focus",
                        tint = palette.ink
                    )
                }
            }
        }

        // Top-left status pill
        StatusPill(
            text = when {
                isRunning -> "ZEN FOCUS • RUNNING"
                isPaused -> "ZEN FOCUS • PAUSED"
                else -> "ZEN FOCUS • STANDBY"
            },
            dotColor = when {
                isRunning -> palette.ok
                isPaused -> palette.warn
                else -> palette.accent
            },
            modifier = Modifier.align(Alignment.TopStart)
        )

        if (isPortrait) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 56.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (photoBitmaps.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .padding(bottom = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        photoBitmaps.forEach { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Motivation photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, palette.glassEdge, RoundedCornerShape(14.dp))
                            )
                        }
                    }
                }

                HourglassCanvas(
                    elapsedMs = elapsedMs,
                    isRunning = isRunning,
                    isPaused = isPaused,
                    flipTrigger = flipTrigger,
                    size = 156.dp
                )

                Spacer(Modifier.height(16.dp))

                AnimatedStudyClock(
                    elapsedMs = elapsedMs,
                    isRunning = isRunning,
                    stackedPortrait = true
                )

                if (!active?.subject.isNullOrBlank()) {
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = active!!.subject.uppercase(),
                        color = palette.accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        letterSpacing = 1.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 48.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HourglassCanvas(
                    elapsedMs = elapsedMs,
                    isRunning = isRunning,
                    isPaused = isPaused,
                    flipTrigger = flipTrigger,
                    size = 182.dp
                )
                Spacer(Modifier.width(28.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedStudyClock(
                        elapsedMs = elapsedMs,
                        isRunning = isRunning,
                        large = true
                    )
                    if (!active?.subject.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = active!!.subject.uppercase(),
                            color = palette.accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            letterSpacing = 1.6.sp
                        )
                    }
                }
            }
        }
    }
}
