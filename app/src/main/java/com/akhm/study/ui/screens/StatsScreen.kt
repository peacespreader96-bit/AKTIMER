package com.akhm.study.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhm.study.domain.StudyArchive
import com.akhm.study.domain.StudyStatsEngine
import com.akhm.study.domain.StudyTime
import com.akhm.study.ui.theme.GlassPanel
import com.akhm.study.ui.theme.HudSectionLabel
import com.akhm.study.ui.theme.LocalNeonPalette
import com.akhm.study.ui.theme.NeonDangerButton
import com.akhm.study.ui.theme.NeonPrimaryButton
import com.akhm.study.ui.theme.NeonSecondaryButton
import java.util.Locale

@Composable
fun StatsScreen(
    archive: StudyArchive,
    walActive: Boolean,
    vaultSizeBytes: Long,
    nowMs: Long,
    onExportPdf: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onEraseArchive: () -> Unit
) {
    val palette = LocalNeonPalette.current
    val stats = remember(archive, nowMs / 1000L) {
        StudyStatsEngine.compute(archive, nowMs)
    }
    var eraseConfirm by rememberSaveable { mutableStateOf("") }

    val vaultSizeLabel = if (vaultSizeBytes >= 1024L * 1024L) {
        String.format(Locale.US, "%.2f MB", vaultSizeBytes / (1024.0 * 1024.0))
    } else {
        String.format(Locale.US, "%.1f KB", vaultSizeBytes / 1024.0)
    }

    val sortedMonths = remember(stats.months) {
        stats.months.entries.sortedByDescending { it.key }.take(6)
    }
    val sortedSubjects = remember(stats.subjects) {
        stats.subjects.entries.sortedByDescending { it.value }.take(8)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Lifetime Telemetry
        GlassPanel(modifier = Modifier.fillMaxWidth(), strong = true, highlightBorder = true, cornerRadius = 26.dp) {
            Column(modifier = Modifier.padding(20.dp)) {
                HudSectionLabel(text = "Lifetime Telemetry")
                Spacer(Modifier.height(10.dp))
                Text(
                    text = StudyTime.formatDuration(stats.totalMs),
                    color = palette.sandTop,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Digest ID: ${stats.digestHex.take(12).uppercase()}  •  ${stats.studiedDaysCount} study day(s)",
                    color = palette.mute,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "TODAY",
                        value = StudyTime.formatDuration(stats.todayCombinedMs),
                        accent = palette.accent,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "SESSIONS",
                        value = stats.blocks.size.toString(),
                        accent = palette.accent2,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "CURRENT STREAK",
                        value = "${stats.currentStreakDays}d",
                        accent = palette.ok,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "BEST STREAK",
                        value = "${stats.longestStreakDays}d",
                        accent = palette.sand,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Monthly Breakdown
        if (sortedMonths.isNotEmpty()) {
            GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp)) {
                    HudSectionLabel(text = "Monthly Breakdown")
                    Spacer(Modifier.height(12.dp))
                    val maxMonthMs = sortedMonths.maxOf { it.value }.coerceAtLeast(1L)
                    sortedMonths.forEach { (month, totalMs) ->
                        val frac = (totalMs.toFloat() / maxMonthMs.toFloat()).coerceIn(0.05f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = StudyTime.formatMonthYear(month),
                                color = palette.ink,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = StudyTime.formatDuration(totalMs),
                                color = palette.accent,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.line)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.horizontalGradient(listOf(palette.accent, palette.accent2)))
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }

        // Top Subjects
        if (sortedSubjects.isNotEmpty()) {
            GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp)) {
                    HudSectionLabel(text = "Top Subjects")
                    Spacer(Modifier.height(12.dp))
                    val maxSubMs = sortedSubjects.maxOf { it.value }.coerceAtLeast(1L)
                    sortedSubjects.forEach { (subject, totalMs) ->
                        val frac = (totalMs.toFloat() / maxSubMs.toFloat()).coerceIn(0.05f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = subject,
                                color = palette.ink,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = StudyTime.formatDuration(totalMs),
                                color = palette.sandTop,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.line)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.horizontalGradient(listOf(palette.sand, palette.sandTop)))
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }

        // Verified PDF & Universal Backup Controls
        GlassPanel(modifier = Modifier.fillMaxWidth(), strong = true, cornerRadius = 22.dp) {
            Column(modifier = Modifier.padding(18.dp)) {
                HudSectionLabel(text = "Backup & Verified PDF")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "100% offline. Export a checksum-verified PDF report or JSON backup compatible with AKHM v3, CHRONO//GLASS v2, and legacy v1.",
                    color = palette.mute,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(14.dp))
                NeonPrimaryButton(
                    text = "EXPORT VERIFIED PDF REPORT",
                    onClick = onExportPdf,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonSecondaryButton(
                        text = "EXPORT JSON",
                        onClick = onExportBackup,
                        modifier = Modifier.weight(1f)
                    )
                    NeonSecondaryButton(
                        text = "RESTORE JSON",
                        onClick = onImportBackup,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Local Vault & Danger Zone
        GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
            Column(modifier = Modifier.padding(18.dp)) {
                HudSectionLabel(text = "Local Vault & Danger Zone")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "SQLite WAL: ${if (walActive) "ACTIVE" else "STANDARD"}  •  On-device size: $vaultSizeLabel  •  Zero Internet Permission",
                    color = palette.mute,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = eraseConfirm,
                    onValueChange = { eraseConfirm = it },
                    label = { Text("Type ERASE to permanently wipe archive") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.bad,
                        unfocusedBorderColor = palette.line,
                        focusedLabelColor = palette.bad,
                        unfocusedLabelColor = palette.mute,
                        focusedTextColor = palette.ink,
                        unfocusedTextColor = palette.ink
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                NeonDangerButton(
                    text = "PERMANENTLY ERASE ARCHIVE",
                    enabled = eraseConfirm.trim().equals("ERASE", ignoreCase = false),
                    onClick = {
                        eraseConfirm = ""
                        onEraseArchive()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(92.dp))
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.glass)
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            color = palette.mute,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
}
