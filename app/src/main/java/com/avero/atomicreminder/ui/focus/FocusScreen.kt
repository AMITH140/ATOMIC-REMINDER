package com.avero.atomicreminder.ui.focus

import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.avero.atomicreminder.domain.FocusMode
import com.avero.atomicreminder.domain.FocusPhase

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(viewModel: FocusViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val activity = LocalContext.current as? android.app.Activity
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.restore()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val progress = if (state.plannedSeconds == 0) 0f else 1f - (state.remainingSeconds / state.plannedSeconds.toFloat())
    val animated by animateFloatAsState(progress, tween(220), label = "ring")
    val ringColor = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant

    DisposableEffect(state.running) {
        val window = activity?.window
        if (state.running) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Focus", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.fillMaxWidth())
        Text(
            if (state.phase == FocusPhase.BREAK) "Break" else "Deep work, without the noise.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = state.mode == FocusMode.POMODORO, onClick = { viewModel.selectMode(FocusMode.POMODORO) }, label = { Text("25 / 5") })
            FilterChip(selected = state.mode == FocusMode.DEEP_WORK, onClick = { viewModel.selectMode(FocusMode.DEEP_WORK) }, label = { Text("50 / 10") })
            FilterChip(selected = state.mode == FocusMode.CUSTOM, onClick = { viewModel.selectMode(FocusMode.CUSTOM) }, label = { Text("Custom") })
        }
        if (state.mode == FocusMode.CUSTOM && !state.running) {
            Text("Focus ${state.customFocusMinutes} min", modifier = Modifier.padding(top = 12.dp))
            Slider(
                value = state.customFocusMinutes.toFloat(),
                onValueChange = { viewModel.setCustom(it.toInt(), state.customBreakMinutes) },
                valueRange = 5f..120f,
            )
            Text("Break ${state.customBreakMinutes} min")
            Slider(
                value = state.customBreakMinutes.toFloat(),
                onValueChange = { viewModel.setCustom(state.customFocusMinutes, it.toInt()) },
                valueRange = 1f..45f,
            )
        }
        Spacer(Modifier.height(24.dp))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(240.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 16.dp.toPx()
                drawArc(
                    color = track,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                    size = Size(size.width - stroke, size.height - stroke),
                    topLeft = Offset(stroke / 2, stroke / 2),
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                    size = Size(size.width - stroke, size.height - stroke),
                    topLeft = Offset(stroke / 2, stroke / 2),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    formatTime(state.remainingSeconds),
                    style = MaterialTheme.typography.displayLarge,
                    modifier = Modifier.semantics {
                        contentDescription = "Time remaining ${formatTime(state.remainingSeconds)}"
                    },
                )
                Text(
                    when (state.phase) {
                        FocusPhase.FOCUS -> "In session"
                        FocusPhase.BREAK -> "Breathe"
                        FocusPhase.IDLE -> "Ready"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                if (state.running) viewModel.pause() else viewModel.start()
            }) { Text(if (state.running) "Pause" else "Start") }
            OutlinedButton(onClick = { viewModel.reset() }) { Text("Reset") }
        }
        Spacer(Modifier.height(20.dp))
        Text("Link a habit", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(selected = state.linkedHabitId == null, onClick = { viewModel.linkHabit(null) }, label = { Text("None") })
            state.habits.forEach { habit ->
                FilterChip(
                    selected = state.linkedHabitId == habit.id,
                    onClick = { viewModel.linkHabit(habit.id) },
                    label = { Text(habit.title) },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("${state.minutesToday} focus minutes today", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatTime(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
