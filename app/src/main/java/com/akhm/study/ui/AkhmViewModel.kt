package com.akhm.study.ui

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.akhm.study.data.StudyRepository
import com.akhm.study.data.VaultState
import com.akhm.study.domain.BackupPreview
import com.akhm.study.timer.StudyTimerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AkhmRoute {
    SETUP,
    TIMER,
    FOCUS,
    HISTORY,
    STATS
}

data class ToastMessage(
    val text: String,
    val isError: Boolean = false
)

class AkhmViewModel(
    private val appContext: Context,
    private val repository: StudyRepository
) : ViewModel() {

    val vaultState: StateFlow<VaultState> = repository.state

    private val _route = MutableStateFlow(AkhmRoute.TIMER)
    val route: StateFlow<AkhmRoute> = _route.asStateFlow()

    private val _showAboutDialog = MutableStateFlow(false)
    val showAboutDialog: StateFlow<Boolean> = _showAboutDialog.asStateFlow()

    private val _pendingBackupPreview = MutableStateFlow<BackupPreview?>(null)
    val pendingBackupPreview: StateFlow<BackupPreview?> = _pendingBackupPreview.asStateFlow()

    private val _hourglassFlipTrigger = MutableStateFlow(0)
    val hourglassFlipTrigger: StateFlow<Int> = _hourglassFlipTrigger.asStateFlow()

    private val _photoBitmaps = MutableStateFlow<List<Bitmap>>(emptyList())
    val photoBitmaps: StateFlow<List<Bitmap>> = _photoBitmaps.asStateFlow()

    private val _toasts = MutableSharedFlow<ToastMessage>(extraBufferCapacity = 4)
    val toasts: SharedFlow<ToastMessage> = _toasts.asSharedFlow()

    private var initialRouteResolved = false

    init {
        viewModelScope.launch {
            repository.state.collect { state ->
                if (state.initialized && !initialRouteResolved) {
                    initialRouteResolved = true
                    _route.value = if (state.archive.profile != null) AkhmRoute.TIMER else AkhmRoute.SETUP
                    if (state.recoveredAtBoot && state.staleSessionCandidate == null) {
                        emitToast("Active session restored from your local vault.")
                    }
                    if (state.storageError != null) {
                        emitToast("Storage notice: ${state.storageError}", isError = true)
                    }
                }
                loadPhotoBitmaps(state)
            }
        }
    }

    private fun loadPhotoBitmaps(state: VaultState) {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                state.photoRecords.mapNotNull { repository.photoVault.loadBitmap(it.filename) }
            }
            _photoBitmaps.value = loaded
        }
    }

    fun navigateTo(target: AkhmRoute) {
        _route.value = target
    }

    fun openAboutDialog() {
        _showAboutDialog.value = true
    }

    fun dismissAboutDialog() {
        _showAboutDialog.value = false
    }

    fun recordHeartbeat() {
        viewModelScope.launch { repository.recordHeartbeat() }
    }

    fun resolveStalePauseAtLastSeen() {
        viewModelScope.launch {
            repository.resolveStalePauseAtLastSeen()
                .onSuccess { msg ->
                    StudyTimerService.sync(appContext, hasActiveSession = true)
                    emitToast(msg)
                }
                .onFailure { emitToast(it.message ?: "Could not update session.", isError = true) }
        }
    }

    fun resolveStaleFinishAtLastSeen() {
        viewModelScope.launch {
            repository.resolveStaleFinishAtLastSeen()
                .onSuccess { msg ->
                    StudyTimerService.sync(appContext, hasActiveSession = false)
                    _hourglassFlipTrigger.value += 1
                    emitToast(msg)
                }
                .onFailure { emitToast(it.message ?: "Could not save session.", isError = true) }
        }
    }

    fun resolveStaleKeepRunning() {
        viewModelScope.launch {
            repository.resolveStaleKeepRunning()
                .onSuccess { msg ->
                    StudyTimerService.sync(appContext, hasActiveSession = true)
                    emitToast(msg)
                }
                .onFailure { emitToast(it.message ?: "Could not resume session.", isError = true) }
        }
    }

    fun resolveStaleDiscard() {
        viewModelScope.launch {
            repository.resolveStaleDiscard()
                .onSuccess { msg ->
                    StudyTimerService.sync(appContext, hasActiveSession = false)
                    emitToast(msg)
                }
                .onFailure { emitToast(it.message ?: "Could not discard session.", isError = true) }
        }
    }

    fun saveProfile(name: String, timerName: String) {
        viewModelScope.launch {
            repository.saveProfile(name, timerName)
                .onSuccess {
                    _route.value = AkhmRoute.TIMER
                    emitToast("Your study space is ready.")
                }
                .onFailure { emitToast(it.message ?: "Could not save profile.", isError = true) }
        }
    }

    fun toggleSession(subjectInput: String) {
        val wasIdle = repository.state.value.archive.active == null
        viewModelScope.launch {
            repository.toggleSession(subjectInput)
                .onSuccess { msg ->
                    val hasActive = repository.state.value.archive.active != null
                    if (wasIdle && hasActive) {
                        _hourglassFlipTrigger.value += 1
                    }
                    StudyTimerService.sync(appContext, hasActive)
                    emitToast(msg)
                }
                .onFailure { emitToast(it.message ?: "Could not update session.", isError = true) }
        }
    }

    fun finishSession(subjectInput: String) {
        viewModelScope.launch {
            repository.finishSession(subjectInput)
                .onSuccess { msg ->
                    _hourglassFlipTrigger.value += 1
                    StudyTimerService.sync(appContext, hasActiveSession = false)
                    emitToast(msg)
                }
                .onFailure { emitToast(it.message ?: "Could not finish session.", isError = true) }
        }
    }

    fun updateActiveSubject(subjectInput: String) {
        viewModelScope.launch {
            repository.updateActiveSubject(subjectInput)
            if (repository.state.value.archive.active != null) {
                StudyTimerService.sync(appContext, hasActiveSession = true)
            }
        }
    }

    fun addMissedBlock(startMs: Long, endMs: Long, subject: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.addMissedBlock(startMs, endMs, subject)
                .onSuccess {
                    emitToast("Missed study block added.")
                    onSuccess()
                }
                .onFailure { emitToast(it.message ?: "Could not add block.", isError = true) }
        }
    }

    fun softDeleteBlock(blockId: String) {
        viewModelScope.launch {
            repository.softDeleteBlock(blockId)
                .onSuccess { emitToast("Block moved to the recovery bin.") }
                .onFailure { emitToast(it.message ?: "Could not delete block.", isError = true) }
        }
    }

    fun restoreBlock(blockId: String) {
        viewModelScope.launch {
            repository.restoreBlock(blockId)
                .onSuccess { emitToast("Deleted block restored to your history.") }
                .onFailure { emitToast(it.message ?: "Could not restore block.", isError = true) }
        }
    }

    fun addPhotos(contentResolver: ContentResolver, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            repository.addPhotos(contentResolver, uris)
                .onSuccess { count ->
                    if (count > 0) emitToast("Saved $count photo(s) privately on this device.")
                }
                .onFailure { emitToast(it.message ?: "Could not save photo.", isError = true) }
        }
    }

    fun removePhotos() {
        viewModelScope.launch {
            repository.removePhotos()
                .onSuccess { emitToast("Saved photos removed from this device.") }
                .onFailure { emitToast(it.message ?: "Could not remove photos.", isError = true) }
        }
    }

    fun toggleTheme() {
        viewModelScope.launch { repository.toggleTheme() }
    }

    fun exportBackup(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            repository.exportBackupToUri(contentResolver, uri)
                .onSuccess { emitToast("Verified backup exported. Keep a copy somewhere safe.") }
                .onFailure { emitToast("Backup failed: ${it.message}", isError = true) }
        }
    }

    fun inspectBackup(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            repository.inspectBackupFromUri(contentResolver, uri)
                .onSuccess { preview -> _pendingBackupPreview.value = preview }
                .onFailure { emitToast("Backup not readable: ${it.message}", isError = true) }
        }
    }

    fun dismissBackupPreview() {
        _pendingBackupPreview.value = null
    }

    fun confirmApplyBackup(
        recoverDeleted: Boolean,
        restoreProfile: Boolean,
        restorePhotos: Boolean
    ) {
        val preview = _pendingBackupPreview.value ?: return
        _pendingBackupPreview.value = null
        viewModelScope.launch {
            repository.applyBackupPreview(preview, recoverDeleted, restoreProfile, restorePhotos)
                .onSuccess { summary ->
                    if (repository.state.value.archive.profile != null && _route.value == AkhmRoute.SETUP) {
                        _route.value = AkhmRoute.TIMER
                    }
                    emitToast(
                        "Backup merged: ${summary.addedBlocks} new record(s) added; " +
                            "${summary.skippedInvalid} malformed item(s) skipped."
                    )
                }
                .onFailure { emitToast("Backup not restored: ${it.message}", isError = true) }
        }
    }

    fun exportPdf(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            repository.exportPdfToUri(contentResolver, uri)
                .onSuccess { digest -> emitToast("Verified PDF saved (ID: ${digest.take(8).uppercase()}).") }
                .onFailure { emitToast("PDF export failed: ${it.message}", isError = true) }
        }
    }

    fun eraseArchive() {
        viewModelScope.launch {
            repository.eraseArchive()
                .onSuccess {
                    StudyTimerService.sync(appContext, hasActiveSession = false)
                    _route.value = AkhmRoute.SETUP
                    emitToast("This archive was permanently erased.")
                }
                .onFailure { emitToast("Erase failed: ${it.message}", isError = true) }
        }
    }

    fun showNotice(message: String, isError: Boolean = false) {
        emitToast(message, isError)
    }

    private fun emitToast(text: String, isError: Boolean = false) {
        _toasts.tryEmit(ToastMessage(text, isError))
    }

    class Factory(
        private val appContext: Context,
        private val repository: StudyRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AkhmViewModel(appContext, repository) as T
    }
}
