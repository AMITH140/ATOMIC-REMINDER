package com.avero.atomicreminder.ui.settings

import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.avero.atomicreminder.AtomicReminderApplication
import com.avero.atomicreminder.BuildConfig
import com.avero.atomicreminder.R

@Composable
fun SettingsScreen(
    notificationGranted: Boolean,
    onRequestNotifications: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val adsConsent = (context.applicationContext as AtomicReminderApplication).container.adsConsent
    val privacyOptionsRequired by adsConsent.privacyOptionsRequired.collectAsStateWithLifecycle()
    val exactAlarmsAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    } else {
        true
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) viewModel.exportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.importBackup(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineLarge)
            Text("Private by default. Your habits stay on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Notifications", style = MaterialTheme.typography.titleMedium)
                    RowSwitch(
                        label = "Send habit and reminder alerts",
                        checked = settings.notificationsEnabled,
                        onCheckedChange = viewModel::setNotificationsEnabled,
                    )
                    Text(
                        if (notificationGranted) "Notification permission granted" else "Notification permission needed on Android 13+",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!notificationGranted) {
                        Button(onClick = onRequestNotifications) { Text("Allow notifications") }
                    }
                    Text(
                        if (exactAlarmsAllowed) stringResource(R.string.exact_alarm_granted) else stringResource(R.string.exact_alarm_needed),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!exactAlarmsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        OutlinedButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = "package:${context.packageName}".toUri()
                            })
                        }) { Text(stringResource(R.string.allow_exact_alarms)) }
                    }
                    Text("Snooze length: ${settings.snoozeMinutes} minutes", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = {
                        val next = if (settings.snoozeMinutes >= 30) 10 else settings.snoozeMinutes + 5
                        viewModel.setSnoozeMinutes(next)
                    }) { Text("Change snooze") }
                }
            }
        }
        item {
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Backup", style = MaterialTheme.typography.titleMedium)
                    Text("Export or restore a local JSON file. Nothing is uploaded.")
                    Button(onClick = { exportLauncher.launch("atomic-reminder-backup.json") }, modifier = Modifier.fillMaxWidth()) {
                        Text("Export JSON backup")
                    }
                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Restore JSON backup")
                    }
                    message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                }
            }
        }
        item {
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Privacy & ads", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Atomic Reminder stores habits, reminders, and focus sessions locally. A single adaptive banner may appear on Today and Progress. Ads never appear during a Focus session and never block check-in, snooze, or complete actions. If an ad cannot load, the banner slot collapses.",
                    )
                    if (privacyOptionsRequired && activity != null) {
                        OutlinedButton(onClick = { adsConsent.showPrivacyOptions(activity) }) {
                            Text(stringResource(R.string.privacy_options))
                        }
                    }
                    Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                }
            }
        }
    }
}

@Composable
private fun RowSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
