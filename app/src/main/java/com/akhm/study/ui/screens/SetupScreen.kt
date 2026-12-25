package com.akhm.study.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhm.study.R
import com.akhm.study.domain.StudyTime
import com.akhm.study.ui.components.HourglassCanvas
import com.akhm.study.ui.theme.GlassPanel
import com.akhm.study.ui.theme.HudSectionLabel
import com.akhm.study.ui.theme.LocalNeonPalette
import com.akhm.study.ui.theme.NeonPrimaryButton
import com.akhm.study.ui.theme.NeonSecondaryButton
import com.akhm.study.ui.theme.StatusPill

@Composable
fun SetupScreen(
    onSaveProfile: (String, String) -> Unit,
    onRestoreBackup: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val palette = LocalNeonPalette.current
    var name by rememberSaveable { mutableStateOf("") }
    var timerName by rememberSaveable { mutableStateOf("AKHM Study") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        StatusPill(text = "100% OFFLINE • ZERO NETWORK", dotColor = palette.ok)
        Spacer(Modifier.height(16.dp))

        HourglassCanvas(
            elapsedMs = 1_260_000L,
            isRunning = false,
            isPaused = false,
            flipTrigger = 0,
            size = 132.dp
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.app_name),
            color = palette.ink,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 30.sp,
            letterSpacing = 3.sp
        )
        Text(
            text = "Permanent Offline Study Hour Timer",
            color = palette.mute,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(22.dp))

        GlassPanel(
            modifier = Modifier.fillMaxWidth(),
            strong = true,
            highlightBorder = true,
            cornerRadius = 26.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                HudSectionLabel(text = "Initialize Study Space")
                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= StudyTime.MAX_PROFILE_TEXT) name = it },
                    label = { Text("Your Name") },
                    placeholder = { Text("e.g., Afroz Khan") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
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

                OutlinedTextField(
                    value = timerName,
                    onValueChange = { if (it.length <= StudyTime.MAX_PROFILE_TEXT) timerName = it },
                    label = { Text("Timer Title") },
                    placeholder = { Text("e.g., JEE / UPSC / Deep Work") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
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

                Spacer(Modifier.height(18.dp))

                NeonPrimaryButton(
                    text = "LAUNCH STUDY VAULT",
                    enabled = name.trim().isNotEmpty() && timerName.trim().isNotEmpty(),
                    onClick = { onSaveProfile(name, timerName) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                NeonSecondaryButton(
                    text = "RESTORE FROM JSON BACKUP",
                    onClick = onRestoreBackup,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Text(
            text = "${stringResource(R.string.welcome_made_by)}  •  ${stringResource(R.string.welcome_instagram_label)}",
            color = palette.accent,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.5.sp,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier.clickable(onClick = onOpenAbout)
        )
    }
}
