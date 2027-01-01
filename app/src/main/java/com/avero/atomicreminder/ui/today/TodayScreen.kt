package com.avero.atomicreminder.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.avero.atomicreminder.ads.BannerSlot
import com.avero.atomicreminder.domain.Habit
import com.avero.atomicreminder.domain.Reminder
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    notificationGranted: Boolean,
    onRequestNotifications: () -> Unit,
    viewModel: TodayViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editor by remember { mutableStateOf<EditorTarget?>(null) }
    val haptics = LocalHapticFeedback.current

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(onClick = { editor = EditorTarget.New }) {
                Icon(Icons.Filled.Add, contentDescription = "Add habit or reminder")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text("Today", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        state.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { state.completionRate },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .semantics { contentDescription = "Today's habit completion ${(state.completionRate * 100).toInt()} percent" },
                    )
                    Text(
                        "${(state.completionRate * 100).toInt()}% of today's habits",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                if (!notificationGranted) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Turn on reminders", style = MaterialTheme.typography.titleMedium)
                                Text("Allow notifications so habit cues and timed reminders can reach you.")
                                TextButton(onClick = onRequestNotifications) { Text("Allow notifications") }
                            }
                        }
                    }
                }
                item { Text("Habits", style = MaterialTheme.typography.titleLarge) }
                if (state.habits.isEmpty()) {
                    item {
                        EmptyCard("No habits scheduled today. Add one to start a streak.")
                    }
                }
                items(state.habits, key = { it.habit.id }) { row ->
                    HabitCard(
                        row = row,
                        onToggle = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.toggleHabit(row.habit.id)
                        },
                        onEdit = { editor = EditorTarget.HabitEdit(row.habit) },
                    )
                }
                item { Text("Reminders", style = MaterialTheme.typography.titleLarge) }
                if (state.reminders.isEmpty()) {
                    item { EmptyCard("Nothing timed for today. Add a reminder when you need a nudge.") }
                }
                items(state.reminders, key = { it.id }) { reminder ->
                    ReminderCard(
                        reminder = reminder,
                        onComplete = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.completeReminder(reminder.id)
                        },
                        onSnooze = { viewModel.snoozeReminder(reminder.id) },
                        onEdit = { editor = EditorTarget.ReminderEdit(reminder) },
                    )
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
            BannerSlot(show = true)
        }
    }

    editor?.let { target ->
        EditorSheet(
            target = target,
            newHabit = viewModel.newHabit(),
            newReminder = viewModel.newReminder(),
            onDismiss = { editor = null },
            onSaveHabit = {
                viewModel.saveHabit(it)
                editor = null
            },
            onSaveReminder = {
                viewModel.saveReminder(it)
                editor = null
            },
            onDeleteHabit = {
                viewModel.deleteHabit(it)
                editor = null
            },
            onDeleteReminder = {
                viewModel.deleteReminder(it)
                editor = null
            },
        )
    }
}

@Composable
private fun EmptyCard(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Text(text, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitCard(row: HabitRow, onToggle: () -> Unit, onEdit: () -> Unit) {
    val checkColor by animateColorAsState(
        if (row.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        animationSpec = tween(200),
        label = "check",
    )
    Card(onClick = onEdit) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(checkColor)
                    .clickable(onClick = onToggle)
                    .semantics {
                        contentDescription = if (row.completed) {
                            "Mark ${row.habit.title} incomplete"
                        } else {
                            "Mark ${row.habit.title} complete"
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (row.completed) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    row.habit.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (row.completed) TextDecoration.LineThrough else TextDecoration.None,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(onClick = onEdit, label = { Text(row.habit.category) })
                    if (row.streak > 0) {
                        AssistChip(onClick = onEdit, label = { Text("${row.streak} day streak") })
                    }
                }
                if (row.habit.cueNote.isNotBlank()) {
                    Text(row.habit.cueNote, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ReminderCard(
    reminder: Reminder,
    onComplete: () -> Unit,
    onSnooze: () -> Unit,
    onEdit: () -> Unit,
) {
    val time = java.time.Instant.ofEpochMilli(reminder.snoozedUntilMillis ?: reminder.dueAtMillis)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalTime()
        .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
    Card(onClick = onEdit) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(reminder.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "$time · ${reminder.priority.name.lowercase().replaceFirstChar { it.titlecase() }} · ${reminder.category}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (reminder.notes.isNotBlank()) {
                Text(reminder.notes, modifier = Modifier.padding(top = 6.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                FilledTonalButton(onClick = onComplete) { Text("Complete") }
                TextButton(onClick = onSnooze) { Text("Snooze") }
            }
        }
    }
}
