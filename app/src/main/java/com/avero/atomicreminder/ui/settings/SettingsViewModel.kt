package com.avero.atomicreminder.ui.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.avero.atomicreminder.AtomicReminderApplication
import com.avero.atomicreminder.data.prefs.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AtomicReminderApplication
    val settings: StateFlow<UserSettings> = app.container.preferences.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UserSettings(),
    )
    val message = MutableStateFlow<String?>(null)

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { app.container.preferences.setNotificationsEnabled(enabled) }
    }

    fun setSnoozeMinutes(minutes: Int) {
        viewModelScope.launch { app.container.preferences.setSnoozeMinutes(minutes) }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = app.container.repository.exportJson(System.currentTimeMillis())
                app.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    ?: error("Unable to write backup")
                message.value = "Backup saved"
            }.onFailure {
                message.value = "Backup failed"
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val raw = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Unable to read backup")
                app.container.repository.importJson(raw)
                app.container.scheduler.rescheduleAll()
                message.value = "Backup restored"
            }.onFailure {
                message.value = "Restore failed. Choose a valid Atomic Reminder JSON file."
            }
        }
    }
}
