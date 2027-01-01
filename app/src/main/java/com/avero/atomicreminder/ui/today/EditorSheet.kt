package com.avero.atomicreminder.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.avero.atomicreminder.domain.Categories
import com.avero.atomicreminder.domain.Habit
import com.avero.atomicreminder.domain.Priority
import com.avero.atomicreminder.domain.Recurrence
import com.avero.atomicreminder.domain.Reminder
import com.avero.atomicreminder.domain.Weekdays
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

sealed class EditorTarget {
    data object New : EditorTarget()
    data class HabitEdit(val habit: Habit) : EditorTarget()
    data class ReminderEdit(val reminder: Reminder) : EditorTarget()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorSheet(
    target: EditorTarget,
    newHabit: Habit,
    newReminder: Reminder,
    onDismiss: () -> Unit,
    onSaveHabit: (Habit) -> Unit,
    onSaveReminder: (Reminder) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onDeleteReminder: (Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var kind by remember {
        mutableStateOf(
            when (target) {
                is EditorTarget.ReminderEdit -> "reminder"
                else -> "habit"
            },
        )
    }
    val initialHabit = (target as? EditorTarget.HabitEdit)?.habit ?: newHabit
    val initialReminder = (target as? EditorTarget.ReminderEdit)?.reminder ?: newReminder

    var title by remember { mutableStateOf(if (kind == "habit") initialHabit.title else initialReminder.title) }
    var category by remember { mutableStateOf(if (kind == "habit") initialHabit.category else initialReminder.category) }
    var note by remember { mutableStateOf(if (kind == "habit") initialHabit.cueNote else initialReminder.notes) }
    var daysMask by remember {
        mutableIntStateOf(
            if (kind == "habit") initialHabit.daysMask
            else initialReminder.daysMask.takeIf { it != 0 } ?: Weekdays.ALL,
        )
    }
    var reminderEnabled by remember { mutableStateOf(initialHabit.reminderMinutes != null) }
    var hour by remember {
        mutableIntStateOf(
            if (kind == "habit") (initialHabit.reminderMinutes ?: 8 * 60) / 60
            else Instant.ofEpochMilli(initialReminder.dueAtMillis).atZone(ZoneId.systemDefault()).hour,
        )
    }
    var minute by remember {
        mutableIntStateOf(
            if (kind == "habit") (initialHabit.reminderMinutes ?: 8 * 60) % 60
            else Instant.ofEpochMilli(initialReminder.dueAtMillis).atZone(ZoneId.systemDefault()).minute,
        )
    }
    var recurrence by remember { mutableStateOf(initialReminder.recurrence) }
    var priority by remember { mutableStateOf(initialReminder.priority) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (target is EditorTarget.New) "Add to today" else "Edit",
                style = MaterialTheme.typography.headlineMedium,
            )
            if (target is EditorTarget.New) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = kind == "habit", onClick = { kind = "habit" }, label = { Text("Habit") })
                    FilterChip(selected = kind == "reminder", onClick = { kind = "reminder" }, label = { Text("Reminder") })
                }
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
            Text("Category", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Categories.ALL.forEach { item ->
                    FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) })
                }
            }
            if (kind == "habit" || recurrence == Recurrence.CUSTOM) {
                Text("Days", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Weekdays.LABELS.forEachIndexed { index, label ->
                        val iso = index + 1
                        FilterChip(
                            selected = Weekdays.isScheduled(daysMask, iso),
                            onClick = { daysMask = Weekdays.toggle(daysMask, iso).let { if (it == 0) Weekdays.bitForIsoDay(iso) else it } },
                            label = { Text(label) },
                        )
                    }
                }
            }
            OutlinedTextField(
                value = "%02d:%02d".format(hour, minute),
                onValueChange = { value ->
                    val parts = value.split(":")
                    hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: hour
                    minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: minute
                },
                label = { Text(if (kind == "habit") "Reminder time (HH:MM)" else "Due time (HH:MM)") },
                modifier = Modifier.fillMaxWidth(),
            )
            if (kind == "habit") {
                FilterChip(
                    selected = reminderEnabled,
                    onClick = { reminderEnabled = !reminderEnabled },
                    label = { Text(if (reminderEnabled) "Daily cue on" else "Daily cue off") },
                )
            } else {
                Text("Repeat", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Recurrence.entries.forEach { item ->
                        FilterChip(selected = recurrence == item, onClick = { recurrence = item }, label = { Text(item.name.lowercase().replaceFirstChar { it.titlecase() }) })
                    }
                }
                Text("Priority", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.entries.forEach { item ->
                        FilterChip(selected = priority == item, onClick = { priority = item }, label = { Text(item.name.lowercase().replaceFirstChar { it.titlecase() }) })
                    }
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(if (kind == "habit") "Cue / note" else "Note") },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    if (kind == "habit") {
                        onSaveHabit(
                            initialHabit.copy(
                                title = title.trim(),
                                category = category,
                                daysMask = daysMask,
                                reminderMinutes = if (reminderEnabled) hour * 60 + minute else null,
                                cueNote = note.trim(),
                            ),
                        )
                    } else {
                        val zone = ZoneId.systemDefault()
                        val originalDate = Instant.ofEpochMilli(initialReminder.dueAtMillis).atZone(zone).toLocalDate()
                        val date = if (target is EditorTarget.ReminderEdit) originalDate else LocalDate.now()
                        val due = LocalDateTime.of(date, LocalTime.of(hour, minute))
                            .atZone(zone).toInstant().toEpochMilli()
                            .let { millis ->
                                if (target !is EditorTarget.ReminderEdit &&
                                    millis < System.currentTimeMillis() &&
                                    recurrence == Recurrence.NONE
                                ) {
                                    millis + 24 * 60 * 60 * 1000L
                                } else {
                                    millis
                                }
                            }
                        onSaveReminder(
                            initialReminder.copy(
                                title = title.trim(),
                                category = category,
                                notes = note.trim(),
                                dueAtMillis = due,
                                recurrence = recurrence,
                                daysMask = if (recurrence == Recurrence.CUSTOM) daysMask else Weekdays.fromRecurrence(recurrence, daysMask),
                                priority = priority,
                                completed = false,
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save") }
            when (target) {
                is EditorTarget.HabitEdit -> TextButton(onClick = { onDeleteHabit(target.habit.id) }) { Text("Delete habit") }
                is EditorTarget.ReminderEdit -> TextButton(onClick = { onDeleteReminder(target.reminder.id) }) { Text("Delete reminder") }
                else -> Spacer(Modifier.height(0.dp))
            }
        }
    }
}
