package com.akhm.study.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhm.study.domain.StudyArchive
import com.akhm.study.domain.StudyStatsEngine
import com.akhm.study.domain.StudyTime
import com.akhm.study.ui.components.AnimatedStudyClock
import com.akhm.study.ui.components.HourglassCanvas
import com.akhm.study.ui.theme.GlassPanel
import com.akhm.study.ui.theme.HudSectionLabel
import com.akhm.study.ui.theme.LocalNeonPalette
import com.akhm.study.ui.theme.NeonPrimaryButton
import com.akhm.study.ui.theme.NeonSecondaryButton
import com.akhm.study.ui.theme.StatusPill

@Composable
fun TimerScreen(
    archive: StudyArchive,
    photoBitmaps: List<Bitmap>,
    nowMs: Long,
    flipTrigger: Int,
    onToggleSession: (String) -> Unit,
    onFinishSession: (String) -> Unit,
    onUpdateSubject: (String) -> Unit,
    onEnterFocus: () -> Unit,
    onAddPhotos: () -> Unit,
    onRemovePhotos: () -> Unit
) {
    val palette = LocalNeonPalette.current
    val active = archive.active
    val isRunning = active?.isRunning == true
    val isPaused = active != null && !active.isRunning
    val elapsedMs = active?.elapsedAt(nowMs) ?: 0L
    val todayMs = StudyStatsEngine.compute(archive, nowMs).todayCombinedMs

    var subject by rememberSaveable { mutableStateOf(active?.subject.orEmpty()) }
    LaunchedEffect(active?.id) {
        subject = active?.subject.orEmpty()
    }

    val statusText = when {
        isRunning -> "ACTIVE SINCE ${StudyTime.formatIndiaTime(active!!.createdAt, includeSeconds = false).uppercase()}"
        isPaused -> "PAUSED — TIME SAVED"
        else -> "SYSTEM STANDBY — READY"
    }
    val statusDot = when {
        isRunning -> palette.ok
        isPaused -> palette.warn
        else -> palette.accent
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Optional Motivation Photos strip (max 2, offline encrypted-isolated app storage)
        if (photoBitmaps.isNotEmpty()) {
            GlassPanel(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    photoBitmaps.forEach { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Motivation photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .height(86.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, palette.glassEdge, RoundedCornerShape(14.dp))
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (photoBitmaps.size < StudyTime.MAX_PHOTOS) {
                            IconButton(
                                onClick = onAddPhotos,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.glassStrong)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddPhotoAlternate,
                                    contentDescription = "Add motivation photo",
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onRemovePhotos,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.bad.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove photos",
                                tint = palette.bad,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Main CHRONO//GLASS Timer Deck
        GlassPanel(
            modifier = Modifier.fillMaxWidth(),
            strong = true,
            highlightBorder = isRunning,
            cornerRadius = 28.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(text = statusText, dotColor = statusDot)
                    IconButton(
                        onClick = onEnterFocus,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.glass)
                            .border(1.dp, palette.glassEdge, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CenterFocusStrong,
                            contentDescription = "Enter Zen Focus Mode",
                            tint = palette.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                HourglassCanvas(
                    elapsedMs = elapsedMs,
                    isRunning = isRunning,
                    isPaused = isPaused,
                    flipTrigger = flipTrigger,
                    size = if (photoBitmaps.isNotEmpty()) 144.dp else 188.dp
                )

                Spacer(Modifier.height(14.dp))

                AnimatedStudyClock(
                    elapsedMs = elapsedMs,
                    isRunning = isRunning,
                    large = true
                )

                Spacer(Modifier.height(10.dp))

                // Today's live total pill
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.sand.copy(alpha = 0.14f))
                        .border(1.dp, palette.sand.copy(alpha = 0.35f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "TODAY: ${StudyTime.formatDuration(todayMs)}",
                        color = palette.sandTop,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(Modifier.height(18.dp))

                OutlinedTextField(
                    value = subject,
                    onValueChange = { next ->
                        if (next.length <= StudyTime.MAX_SUBJECT_TEXT) {
                            subject = next
                            if (active != null) onUpdateSubject(next)
                        }
                    },
                    label = { Text("Subject / Focus Topic (optional)") },
                    placeholder = { Text("e.g., Physics — Thermodynamics") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.line,
                        focusedLabelColor = palette.accent,
                        unfocusedLabelColor = palette.mute,
                        focusedTextColor = palette.ink,
                        unfocusedTextColor = palette.ink,
                        cursorColor = palette.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val primaryLabel = when {
                        isRunning -> "PAUSE"
                        isPaused -> "RESUME"
                        else -> "START"
                    }
                    NeonPrimaryButton(
                        text = primaryLabel,
                        onClick = { onToggleSession(subject) },
                        accentOverride = if (isRunning) palette.warn else null,
                        modifier = Modifier.weight(1.25f)
                    )
                    NeonSecondaryButton(
                        text = "FINISH & SAVE",
                        onClick = { onFinishSession(subject) },
                        enabled = active != null,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Quick Motivation Photo & Zen Focus Strip
        GlassPanel(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    HudSectionLabel(text = "Study Desk")
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (photoBitmaps.isEmpty()) {
                            "Pin up to 2 private motivation photos on-device"
                        } else {
                            "${photoBitmaps.size}/${StudyTime.MAX_PHOTOS} private photos pinned locally"
                        },
                        color = palette.mute,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                if (photoBitmaps.size < StudyTime.MAX_PHOTOS) {
                    NeonSecondaryButton(
                        text = "+ PHOTO",
                        onClick = onAddPhotos,
                        modifier = Modifier.height(40.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(92.dp))
    }
}
