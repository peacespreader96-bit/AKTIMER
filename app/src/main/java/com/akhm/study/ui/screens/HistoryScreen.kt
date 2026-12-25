package com.akhm.study.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhm.study.domain.StudyArchive
import com.akhm.study.domain.StudyBlock
import com.akhm.study.domain.StudyTime
import com.akhm.study.ui.theme.GlassPanel
import com.akhm.study.ui.theme.HudSectionLabel
import com.akhm.study.ui.theme.LocalNeonPalette
import com.akhm.study.ui.theme.NeonPrimaryButton
import com.akhm.study.ui.theme.NeonSecondaryButton
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    archive: StudyArchive,
    onAddMissedBlock: (Long, Long, String, () -> Unit) -> Unit,
    onSoftDeleteBlock: (String) -> Unit,
    onRestoreBlock: (String) -> Unit
) {
    val palette = LocalNeonPalette.current
    val visible = remember(archive.blocks) { archive.visibleBlocks().reversed() }
    val deleted = remember(archive.blocks) { archive.deletedBlocks() }

    var showMissedForm by rememberSaveable { mutableStateOf(false) }
    var armedDeleteId by remember { mutableStateOf<String?>(null) }

    // Default missed block window: 1 hour ago -> now (IST)
    val nowIst = remember(showMissedForm) {
        Instant.now().atZone(StudyTime.IST_ZONE).toLocalDateTime()
    }
    var startDate by remember(showMissedForm) { mutableStateOf(nowIst.minusHours(1).toLocalDate()) }
    var startTime by remember(showMissedForm) {
        mutableStateOf(LocalTime.of(nowIst.minusHours(1).hour, nowIst.minusHours(1).minute))
    }
    var endDate by remember(showMissedForm) { mutableStateOf(nowIst.toLocalDate()) }
    var endTime by remember(showMissedForm) {
        mutableStateOf(LocalTime.of(nowIst.hour, nowIst.minute))
    }
    var missedSubject by rememberSaveable { mutableStateOf("") }

    // Active picker dialog state: "startDate", "startTime", "endDate", "endTime"
    var activePicker by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMM uuuu", Locale("en", "IN")) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale("en", "IN")) }

    val groupedByDay = remember(visible) {
        visible.groupBy { StudyTime.dayKey(it.startMs) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            GlassPanel(modifier = Modifier.fillMaxWidth(), strong = true, cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            HudSectionLabel(text = "Study Log (IST)")
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${visible.size} recorded session(s)",
                                color = palette.ink,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        NeonSecondaryButton(
                            text = if (showMissedForm) "CLOSE" else "+ MISSED",
                            onClick = { showMissedForm = !showMissedForm },
                            modifier = Modifier.height(42.dp)
                        )
                    }

                    if (showMissedForm) {
                        Spacer(Modifier.height(14.dp))
                        HudSectionLabel(text = "Log Missed Block (IST)")
                        Spacer(Modifier.height(10.dp))

                        // Start Date + Time pickers
                        Text("START", color = palette.mute, style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PickerChip(
                                label = startDate.format(dateFormatter),
                                onClick = { activePicker = "startDate" },
                                modifier = Modifier.weight(1f)
                            )
                            PickerChip(
                                label = startTime.format(timeFormatter).lowercase(Locale("en", "IN")),
                                onClick = { activePicker = "startTime" },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        // End Date + Time pickers
                        Text("END", color = palette.mute, style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PickerChip(
                                label = endDate.format(dateFormatter),
                                onClick = { activePicker = "endDate" },
                                modifier = Modifier.weight(1f)
                            )
                            PickerChip(
                                label = endTime.format(timeFormatter).lowercase(Locale("en", "IN")),
                                onClick = { activePicker = "endTime" },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        OutlinedTextField(
                            value = missedSubject,
                            onValueChange = { if (it.length <= StudyTime.MAX_SUBJECT_TEXT) missedSubject = it },
                            label = { Text("Subject (optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.line,
                                focusedLabelColor = palette.accent,
                                unfocusedLabelColor = palette.mute,
                                focusedTextColor = palette.ink,
                                unfocusedTextColor = palette.ink
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(12.dp))

                        NeonPrimaryButton(
                            text = "ADD MISSED BLOCK",
                            onClick = {
                                val startMs = LocalDateTime.of(startDate, startTime)
                                    .atZone(StudyTime.IST_ZONE).toInstant().toEpochMilli()
                                val endMs = LocalDateTime.of(endDate, endTime)
                                    .atZone(StudyTime.IST_ZONE).toInstant().toEpochMilli()
                                onAddMissedBlock(startMs, endMs, missedSubject) {
                                    missedSubject = ""
                                    showMissedForm = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        if (visible.isEmpty()) {
            item {
                GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "NO STUDY SESSIONS YET",
                            color = palette.accent,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Start the hourglass timer or log a missed block to build your offline study archive.",
                            color = palette.mute,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        } else {
            groupedByDay.forEach { (day, dayBlocks) ->
                val dayTotal = dayBlocks.sumOf { it.totalDurationMs }
                item(key = "header_$day") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = StudyTime.formatIndiaDate(day).uppercase(),
                            color = palette.mute,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = StudyTime.formatDuration(dayTotal),
                            color = palette.sandTop,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
                items(dayBlocks, key = { it.id }) { block ->
                    StudyBlockCard(
                        block = block,
                        isArmedForDelete = armedDeleteId == block.id,
                        onArmDelete = { armedDeleteId = block.id },
                        onConfirmDelete = {
                            armedDeleteId = null
                            onSoftDeleteBlock(block.id)
                        }
                    )
                }
            }
        }

        if (deleted.isNotEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                HudSectionLabel(text = "Recovery Bin (${deleted.size})")
            }
            items(deleted, key = { "del_${it.id}" }) { block ->
                GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = StudyTime.formatDuration(block.totalDurationMs),
                                color = palette.mute,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "${StudyTime.formatIndiaDateShort(block.startMs)} • " +
                                    block.subject.ifEmpty { "General Study" },
                                color = palette.mute,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        TextButton(onClick = { onRestoreBlock(block.id) }) {
                            Text(
                                text = "RESTORE",
                                color = palette.ok,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(92.dp)) }
    }

    // Native Material 3 Date & Time Picker Dialogs (IST-safe)
    when (activePicker) {
        "startDate", "endDate" -> {
            val isStart = activePicker == "startDate"
            val initialDate = if (isStart) startDate else endDate
            val initialUtc = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtc)
            DatePickerDialog(
                onDismissRequest = { activePicker = null },
                confirmButton = {
                    TextButton(onClick = {
                        pickerState.selectedDateMillis?.let { utcMs ->
                            val picked = Instant.ofEpochMilli(utcMs).atZone(ZoneOffset.UTC).toLocalDate()
                            if (isStart) startDate = picked else endDate = picked
                        }
                        activePicker = null
                    }) { Text("OK", color = palette.accent) }
                },
                dismissButton = {
                    TextButton(onClick = { activePicker = null }) { Text("Cancel", color = palette.mute) }
                }
            ) {
                DatePicker(state = pickerState)
            }
        }
        "startTime", "endTime" -> {
            val isStart = activePicker == "startTime"
            val initialTime = if (isStart) startTime else endTime
            val timeState = rememberTimePickerState(
                initialHour = initialTime.hour,
                initialMinute = initialTime.minute,
                is24Hour = false
            )
            AlertDialog(
                onDismissRequest = { activePicker = null },
                confirmButton = {
                    TextButton(onClick = {
                        val picked = LocalTime.of(timeState.hour, timeState.minute)
                        if (isStart) startTime = picked else endTime = picked
                        activePicker = null
                    }) { Text("OK", color = palette.accent) }
                },
                dismissButton = {
                    TextButton(onClick = { activePicker = null }) { Text("Cancel", color = palette.mute) }
                },
                title = { Text(if (isStart) "Select Start Time (IST)" else "Select End Time (IST)") },
                text = { TimePicker(state = timeState) }
            )
        }
    }
}

@Composable
private fun PickerChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.glass)
            .border(1.dp, palette.glassEdge, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = palette.ink,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun StudyBlockCard(
    block: StudyBlock,
    isArmedForDelete: Boolean,
    onArmDelete: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val palette = LocalNeonPalette.current
    val startHour = StudyTime.hourOfDayIst(block.startMs)
    val isLateNight = startHour >= 22 || startHour < 5
    val isOvernight = StudyTime.dayKey(block.startMs) != StudyTime.dayKey(block.endMs)

    GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = StudyTime.formatDuration(block.totalDurationMs),
                    color = palette.ink,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (isArmedForDelete) palette.bad.copy(alpha = 0.22f)
                            else palette.glassStrong
                        )
                        .border(
                            1.dp,
                            if (isArmedForDelete) palette.bad else palette.line,
                            CircleShape
                        )
                        .clickable {
                            if (isArmedForDelete) onConfirmDelete() else onArmDelete()
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (isArmedForDelete) "TAP AGAIN TO DELETE" else "DELETE",
                        color = if (isArmedForDelete) palette.bad else palette.mute,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "${StudyTime.formatIndiaTime(block.startMs, includeSeconds = false)} — " +
                    StudyTime.formatIndiaTime(block.endMs, includeSeconds = false),
                color = palette.mute,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BlockTag(
                    text = block.subject.ifEmpty { "General Study" },
                    tint = palette.accent
                )
                if (isLateNight) {
                    BlockTag(text = "Late night", tint = palette.accent2)
                }
                if (isOvernight) {
                    BlockTag(
                        text = "Overnight, ended ${StudyTime.formatIndiaDateShort(block.endMs)}",
                        tint = palette.sand
                    )
                }
                if (block.pauseCount > 0) {
                    BlockTag(
                        text = "${block.pauseCount} break(s)",
                        tint = palette.warn
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockTag(text: String, tint: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.36f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = tint,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp
        )
    }
}
