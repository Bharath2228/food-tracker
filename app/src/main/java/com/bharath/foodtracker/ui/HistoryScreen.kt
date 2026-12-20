package com.bharath.foodtracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.records.NutritionRecord
import com.bharath.foodtracker.HealthConnectManager
import com.bharath.foodtracker.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(
    healthConnectManager: HealthConnectManager,
    onBack: () -> Unit,
) {
    var entries by remember { mutableStateOf<List<NutritionRecord>>(emptyList()) }
    val scope = rememberCoroutineScope()

    suspend fun reload() {
        entries = healthConnectManager.readTodayEntries()
    }

    LaunchedEffect(Unit) { reload() }

    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a") }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(top = 48.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = "Today's log",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
        }

        Spacer(Modifier.height(16.dp))

        val totalKcal = entries.sumOf { it.energy?.inKilocalories ?: 0.0 }
        Text(
            text = "Total today: ${totalKcal.toInt()} kcal",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
        )

        Spacer(Modifier.height(16.dp))

        if (entries.isEmpty()) {
            Text("Nothing logged yet today.", color = TextSecondary)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(entries, key = { it.metadata.id }) { record ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = record.name?.takeIf { it.isNotBlank() } ?: "Custom log",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = buildString {
                                    append(record.startTime.atZone(ZoneId.systemDefault()).format(timeFormatter))
                                    record.energy?.let { append("  ·  ${it.inKilocalories.toInt()} kcal") }
                                    record.totalFat?.let { append("  ·  F ${it.inGrams.toInt()}g") }
                                    record.protein?.let { append("  ·  P ${it.inGrams.toInt()}g") }
                                    record.totalCarbohydrate?.let { append("  ·  C ${it.inGrams.toInt()}g") }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                        IconButton(onClick = {
                            scope.launch {
                                healthConnectManager.deleteEntry(record.metadata.id)
                                reload()
                            }
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
