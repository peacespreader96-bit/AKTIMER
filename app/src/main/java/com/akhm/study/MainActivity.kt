package com.akhm.study

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.akhm.study.domain.ActiveSession
import com.akhm.study.domain.AppThemeMode
import com.akhm.study.domain.BackupPreview
import com.akhm.study.domain.StudyTime
import com.akhm.study.ui.AkhmRoute
import com.akhm.study.ui.AkhmViewModel
import com.akhm.study.ui.ToastMessage
import com.akhm.study.ui.components.AboutDialog
import com.akhm.study.ui.screens.FocusModeScreen
import com.akhm.study.ui.screens.HistoryScreen
import com.akhm.study.ui.screens.SetupScreen
import com.akhm.study.ui.screens.StatsScreen
import com.akhm.study.ui.screens.TimerScreen
import com.akhm.study.ui.theme.AkhmTheme
import com.akhm.study.ui.theme.GlassPanel
import com.akhm.study.ui.theme.LocalNeonPalette
import com.akhm.study.ui.theme.NeonDangerButton
import com.akhm.study.ui.theme.NeonGlassBackdrop
import com.akhm.study.ui.theme.NeonPrimaryButton
import com.akhm.study.ui.theme.NeonSecondaryButton
import kotlinx.coroutines.delay
import java.time.Instant

class MainActivity : ComponentActivity() {

    private val viewModel: AkhmViewModel by viewModels {
        val app = application as AkhmApp
        AkhmViewModel.Factory(applicationContext, app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vaultState by viewModel.vaultState.collectAsState()
            val route by viewModel.route.collectAsState()
            val showAbout by viewModel.showAboutDialog.collectAsState()
            val pendingBackup by viewModel.pendingBackupPreview.collectAsState()
            val flipTrigger by viewModel.hourglassFlipTrigger.collectAsState()
            val photoBitmaps by viewModel.photoBitmaps.collectAsState()

            val isRunning = vaultState.archive.active?.isRunning == true
            val keepScreenAwake = isRunning || route == AkhmRoute.FOCUS

            DisposableEffect(keepScreenAwake) {
                if (keepScreenAwake) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            AkhmTheme(themeMode = vaultState.themeMode) {
                AkhmAppShell(
                    viewModel = viewModel,
                    vaultState = vaultState,
                    route = route,
                    showAbout = showAbout,
                    pendingBackup = pendingBackup,
                    flipTrigger = flipTrigger,
                    keepScreenAwake = keepScreenAwake,
                    photoBitmaps = photoBitmaps
                )
            }
        }
    }
}

@Composable
private fun AkhmAppShell(
    viewModel: AkhmViewModel,
    vaultState: com.akhm.study.data.VaultState,
    route: AkhmRoute,
    showAbout: Boolean,
    pendingBackup: BackupPreview?,
    flipTrigger: Int,
    keepScreenAwake: Boolean,
    photoBitmaps: List<android.graphics.Bitmap>
) {
    val context = LocalContext.current
    val palette = LocalNeonPalette.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var activeToast by remember { mutableStateOf<ToastMessage?>(null) }

    // 1-second UI clock ticker
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // 15-second heartbeat writer while timer is actively running
    val isActivelyRunning = vaultState.archive.active?.isRunning == true &&
        vaultState.staleSessionCandidate == null
    LaunchedEffect(isActivelyRunning) {
        while (isActivelyRunning) {
            delay(15_000L)
            viewModel.recordHeartbeat()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toasts.collect { toast ->
            activeToast = toast
            delay(3400L)
            if (activeToast == toast) activeToast = null
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Foreground timer notification degrades gracefully if declined */ }

    fun ensureNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = StudyTime.MAX_PHOTOS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addPhotos(context.contentResolver, uris)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(context.contentResolver, uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.inspectBackup(context.contentResolver, uri)
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) viewModel.exportPdf(context.contentResolver, uri)
    }

    NeonGlassBackdrop {
        if (!vaultState.initialized) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent)
            }
        } else if (route == AkhmRoute.FOCUS) {
            FocusModeScreen(
                archive = vaultState.archive,
                photoBitmaps = photoBitmaps,
                nowMs = nowMs,
                flipTrigger = flipTrigger,
                onToggleSession = {
                    ensureNotificationPermissionIfNeeded()
                    viewModel.toggleSession(vaultState.archive.active?.subject.orEmpty())
                },
                onFinishSession = {
                    viewModel.finishSession(vaultState.archive.active?.subject.orEmpty())
                },
                onExitFocus = { viewModel.navigateTo(AkhmRoute.TIMER) }
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    if (route != AkhmRoute.SETUP) {
                        ChronoTopBar(
                            timerName = vaultState.archive.profile?.timerName ?: "AKHM",
                            ownerName = vaultState.archive.profile?.name.orEmpty(),
                            themeMode = vaultState.themeMode,
                            wakeActive = keepScreenAwake,
                            onToggleTheme = { viewModel.toggleTheme() },
                            onOpenAbout = { viewModel.openAboutDialog() }
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (route) {
                            AkhmRoute.SETUP -> SetupScreen(
                                onSaveProfile = { name, timer -> viewModel.saveProfile(name, timer) },
                                onRestoreBackup = {
                                    importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onOpenAbout = { viewModel.openAboutDialog() }
                            )
                            AkhmRoute.TIMER -> TimerScreen(
                                archive = vaultState.archive,
                                photoBitmaps = photoBitmaps,
                                nowMs = nowMs,
                                flipTrigger = flipTrigger,
                                onToggleSession = { subject ->
                                    ensureNotificationPermissionIfNeeded()
                                    viewModel.toggleSession(subject)
                                },
                                onFinishSession = { subject -> viewModel.finishSession(subject) },
                                onUpdateSubject = { subject -> viewModel.updateActiveSubject(subject) },
                                onEnterFocus = { viewModel.navigateTo(AkhmRoute.FOCUS) },
                                onAddPhotos = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onRemovePhotos = { viewModel.removePhotos() }
                            )
                            AkhmRoute.HISTORY -> HistoryScreen(
                                archive = vaultState.archive,
                                onAddMissedBlock = { start, end, subject, done ->
                                    viewModel.addMissedBlock(start, end, subject, done)
                                },
                                onSoftDeleteBlock = { id -> viewModel.softDeleteBlock(id) },
                                onRestoreBlock = { id -> viewModel.restoreBlock(id) }
                            )
                            AkhmRoute.STATS -> StatsScreen(
                                archive = vaultState.archive,
                                walActive = vaultState.walActive,
                                vaultSizeBytes = vaultState.vaultSizeBytes,
                                nowMs = nowMs,
                                onExportPdf = {
                                    val stamp = StudyTime.dayKey(Instant.now().toEpochMilli())
                                    exportPdfLauncher.launch("AKHM-study-report-$stamp.pdf")
                                },
                                onExportBackup = {
                                    val stamp = StudyTime.dayKey(Instant.now().toEpochMilli())
                                    exportBackupLauncher.launch("AKHM-backup-$stamp.json")
                                },
                                onImportBackup = {
                                    importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onEraseArchive = { viewModel.eraseArchive() }
                            )
                            AkhmRoute.FOCUS -> Unit
                        }
                    }
                }

                // Floating CHRONO//GLASS Bottom Navigation Dock
                if (route != AkhmRoute.SETUP) {
                    FloatingGlassDock(
                        current = route,
                        onSelect = { viewModel.navigateTo(it) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 14.dp)
                    )
                }
            }
        }

        // Floating HUD Toast Banner
        AnimatedVisibility(
            visible = activeToast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp, start = 20.dp, end = 20.dp)
        ) {
            activeToast?.let { toast ->
                val borderTint = if (toast.isError) palette.bad else palette.accent
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.glassStrong)
                        .border(1.dp, borderTint.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 11.dp)
                ) {
                    Text(
                        text = toast.text,
                        color = if (toast.isError) palette.bad else palette.ink,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Unfinished Session Recovery Modal (when closed >= 2 min while running)
        vaultState.staleSessionCandidate?.let { stale ->
            UnfinishedSessionModal(
                session = stale,
                nowMs = nowMs,
                onPauseAtLastSeen = { viewModel.resolveStalePauseAtLastSeen() },
                onFinishAtLastSeen = { viewModel.resolveStaleFinishAtLastSeen() },
                onKeepRunning = { viewModel.resolveStaleKeepRunning() },
                onDiscard = { viewModel.resolveStaleDiscard() }
            )
        }

        // Universal Backup Preview Modal (v3, CHRONO//GLASS v2, Legacy v1)
        pendingBackup?.let { preview ->
            RestoreBackupPreviewModal(
                preview = preview,
                onDismiss = { viewModel.dismissBackupPreview() },
                onConfirm = { recoverDeleted, restoreProfile, restorePhotos ->
                    viewModel.confirmApplyBackup(recoverDeleted, restoreProfile, restorePhotos)
                }
            )
        }

        if (showAbout) {
            AboutDialog(
                onDismiss = { viewModel.dismissAboutDialog() },
                onOpenLinkError = { msg -> viewModel.showNotice(msg, isError = true) }
            )
        }
    }
}

@Composable
private fun ChronoTopBar(
    timerName: String,
    ownerName: String,
    themeMode: AppThemeMode,
    wakeActive: Boolean,
    onToggleTheme: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val palette = LocalNeonPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = timerName.uppercase(),
                    color = palette.ink,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (wakeActive) palette.ok.copy(alpha = 0.16f)
                            else palette.glass
                        )
                        .border(
                            1.dp,
                            if (wakeActive) palette.ok.copy(alpha = 0.45f) else palette.line,
                            CircleShape
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (wakeActive) "WAKE: ON" else "OFFLINE",
                        color = if (wakeActive) palette.ok else palette.accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.8.sp
                    )
                }
            }
            if (ownerName.isNotEmpty()) {
                Text(
                    text = ownerName,
                    color = palette.mute,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.glassStrong)
                    .border(1.dp, palette.glassEdge, CircleShape)
            ) {
                Icon(
                    imageVector = if (themeMode == AppThemeMode.DARK) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = "Toggle theme",
                    tint = palette.sandTop,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onOpenAbout,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.glassStrong)
                    .border(1.dp, palette.glassEdge, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "About AKHM",
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatingGlassDock(
    current: AkhmRoute,
    onSelect: (AkhmRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonPalette.current
    GlassPanel(
        modifier = modifier.fillMaxWidth(),
        strong = true,
        cornerRadius = 999.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockItem(
                label = "TIMER",
                icon = Icons.Outlined.Timer,
                selected = current == AkhmRoute.TIMER,
                onClick = { onSelect(AkhmRoute.TIMER) },
                modifier = Modifier.weight(1f)
            )
            DockItem(
                label = "HISTORY",
                icon = Icons.Outlined.History,
                selected = current == AkhmRoute.HISTORY,
                onClick = { onSelect(AkhmRoute.HISTORY) },
                modifier = Modifier.weight(1f)
            )
            DockItem(
                label = "STATS",
                icon = Icons.Outlined.BarChart,
                selected = current == AkhmRoute.STATS,
                onClick = { onSelect(AkhmRoute.STATS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DockItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonPalette.current
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(palette.accent.copy(alpha = 0.22f), palette.accent2.copy(alpha = 0.22f)))
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bgBrush)
            .then(
                if (selected) Modifier.border(1.dp, palette.lineBright, CircleShape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) palette.accent else palette.mute,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) palette.ink else palette.mute,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
private fun UnfinishedSessionModal(
    session: ActiveSession,
    nowMs: Long,
    onPauseAtLastSeen: () -> Unit,
    onFinishAtLastSeen: () -> Unit,
    onKeepRunning: () -> Unit,
    onDiscard: () -> Unit
) {
    val palette = LocalNeonPalette.current
    val closedGapMs = (nowMs - session.lastSeenMs).coerceAtLeast(0L)
    val activeElapsedAtLastSeen = session.elapsedAt(session.lastSeenMs)

    AlertDialog(
        onDismissRequest = { /* User must explicitly choose how to handle closed gap */ },
        containerColor = palette.bg1,
        titleContentColor = palette.ink,
        textContentColor = palette.mute,
        title = {
            Text(
                text = "Unfinished Session Detected",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "AKHM was closed for ${StudyTime.formatDuration(closedGapMs)} while your timer was running. " +
                        "Last active heartbeat: ${StudyTime.formatIndiaTime(session.lastSeenMs, includeSeconds = false)} " +
                        "(${StudyTime.formatDuration(activeElapsedAtLastSeen)} studied).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.ink
                )
                NeonPrimaryButton(
                    text = "FINISH & SAVE AT LAST ACTIVE",
                    onClick = onFinishAtLastSeen,
                    modifier = Modifier.fillMaxWidth()
                )
                NeonSecondaryButton(
                    text = "PAUSE AT LAST ACTIVE TIME",
                    onClick = onPauseAtLastSeen,
                    modifier = Modifier.fillMaxWidth()
                )
                NeonSecondaryButton(
                    text = "KEEP RUNNING (INCLUDE GAP)",
                    onClick = onKeepRunning,
                    modifier = Modifier.fillMaxWidth()
                )
                NeonDangerButton(
                    text = "DISCARD UNFINISHED SESSION",
                    onClick = onDiscard,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun RestoreBackupPreviewModal(
    preview: BackupPreview,
    onDismiss: () -> Unit,
    onConfirm: (Boolean, Boolean, Boolean) -> Unit
) {
    val palette = LocalNeonPalette.current
    var recoverDeleted by remember { mutableStateOf(false) }
    var restoreProfile by remember { mutableStateOf(preview.archive.profile != null) }
    var restorePhotos by remember { mutableStateOf(preview.archive.photos.isNotEmpty()) }

    val checksumLabel = when (preview.checksumValid) {
        true -> "VERIFIED (FNV-1a OK)"
        false -> "MISMATCH (FILE EDITED)"
        null -> "NO CHECKSUM (LEGACY)"
    }
    val checksumColor = when (preview.checksumValid) {
        true -> palette.ok
        false -> palette.bad
        null -> palette.warn
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bg1,
        titleContentColor = palette.ink,
        textContentColor = palette.mute,
        title = {
            Text(
                text = "Restore Backup Preview",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Format: ${preview.formatLabel}",
                    color = palette.ink,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Integrity: $checksumLabel",
                    color = checksumColor,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp
                )
                Text(
                    text = "Sessions in file: ${preview.totalActiveBlocks}  •  New to add: ${preview.newBlocksCount}\n" +
                        "Previously deleted matches: ${preview.recoverableDeletedCount}  •  Malformed skipped: ${preview.skippedInvalidCount}",
                    color = palette.mute,
                    style = MaterialTheme.typography.bodyMedium
                )

                if (preview.recoverableDeletedCount > 0) {
                    PreviewCheckboxRow(
                        label = "Recover ${preview.recoverableDeletedCount} previously deleted block(s)",
                        checked = recoverDeleted,
                        onCheckedChange = { recoverDeleted = it }
                    )
                }
                if (preview.archive.profile != null) {
                    PreviewCheckboxRow(
                        label = "Restore profile (${preview.archive.profile.name})",
                        checked = restoreProfile,
                        onCheckedChange = { restoreProfile = it }
                    )
                }
                if (preview.archive.photos.isNotEmpty()) {
                    PreviewCheckboxRow(
                        label = "Restore ${preview.archive.photos.size} motivation photo(s)",
                        checked = restorePhotos,
                        onCheckedChange = { restorePhotos = it }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(recoverDeleted, restoreProfile, restorePhotos) }) {
                Text("MERGE BACKUP", color = palette.accent, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = palette.mute, fontFamily = FontFamily.Monospace)
            }
        }
    )
}

@Composable
private fun PreviewCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalNeonPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = palette.accent)
        )
        Text(
            text = label,
            color = palette.ink,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
