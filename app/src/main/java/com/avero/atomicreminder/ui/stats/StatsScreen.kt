package com.avero.atomicreminder.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.avero.atomicreminder.ads.BannerSlot

@Composable
fun StatsScreen(viewModel: StatsViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("Progress", style = MaterialTheme.typography.headlineLarge)
                Text("Consistency compounds.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTile("Today", "${(state.todayRate * 100).toInt()}%", Modifier.weight(1f))
                    StatTile("Focus", "${state.focus.totalMinutes} min", Modifier.weight(1f))
                }
            }
            item {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text(state.monthLabel, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        Heatmap(state.heatmap)
                    }
                }
            }
            item { Text("Streaks", style = MaterialTheme.typography.titleLarge) }
            if (state.habitStats.isEmpty()) {
                item { Text("Add a habit to see streaks.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(state.habitStats, key = { it.habit.id }) { stat ->
                Card {
                    Column(Modifier.padding(16.dp)) {
                        Text(stat.habit.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Current ${stat.current} · Longest ${stat.longest}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                Text(
                    "${state.focus.completedSessions} focus sessions logged · ${state.focus.minutesToday} min today",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        BannerSlot(show = true)
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun Heatmap(cells: List<HeatCell>) {
    val primary = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceVariant
    val leading = cells.firstOrNull()?.date?.dayOfWeek?.value?.minus(1) ?: 0
    val padded = List(leading) { null } + cells
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        padded.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    if (cell == null) {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val color = when {
                            !cell.scheduled -> empty.copy(alpha = 0.45f)
                            cell.rate <= 0f -> empty
                            else -> primary.copy(alpha = 0.25f + 0.75f * cell.rate)
                        }
                        val label = when {
                            !cell.scheduled -> "${cell.date}: no habits scheduled"
                            else -> "${cell.date}: ${(cell.rate * 100).toInt()} percent complete"
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(color)
                                .semantics { contentDescription = label },
                        )
                    }
                }
                repeat(7 - week.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
