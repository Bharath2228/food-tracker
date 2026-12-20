package com.bharath.foodtracker.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.bharath.foodtracker.ui.theme.MacroCarbs
import com.bharath.foodtracker.ui.theme.MacroFat
import com.bharath.foodtracker.ui.theme.MacroProtein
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
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    suspend fun reload() {
        entries = healthConnectManager.readTodayEntries()
    }

    LaunchedEffect(Unit) {
        isLoading = true
        reload()
        isLoading = false
    }

    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a") }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(top = 48.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TonalIconButton(Icons.Filled.ArrowBack, "Back", onBack)
            Text(
                text = "Today's log",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
        }

        Spacer(Modifier.height(20.dp))

        val totalKcal = entries.sumOf { it.energy?.inKilocalories ?: 0.0 }
        Column {
            SectionLabel("Total today")
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${totalKcal.toInt()} kcal",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Spacer(Modifier.height(24.dp))

        if (isLoading) {
            ScreenLoadingIndicator()
        }

        AnimatedVisibility(visible = !isLoading && entries.isEmpty(), enter = fadeIn(), exit = fadeOut()) {
            Text("Nothing logged yet today.", color = TextSecondary, modifier = Modifier.padding(top = 8.dp))
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(entries, key = { it.metadata.id }) { record ->
                Card(
                    shape = RoundedCornerShape(20.dp),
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
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = record.startTime.atZone(ZoneId.systemDefault()).format(timeFormatter),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                record.energy?.let { MacroChip("${it.inKilocalories.toInt()} kcal", null) }
                                record.totalFat?.let { MacroChip("${it.inGrams.toInt()}g", MacroFat) }
                                record.protein?.let { MacroChip("${it.inGrams.toInt()}g", MacroProtein) }
                                record.totalCarbohydrate?.let { MacroChip("${it.inGrams.toInt()}g", MacroCarbs) }
                            }
                        }
                        TonalIconButton(
                            icon = Icons.Filled.Delete,
                            contentDescription = "Delete",
                            onClick = {
                                scope.launch {
                                    healthConnectManager.deleteEntry(record.metadata.id)
                                    reload()
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroChip(text: String, dotColor: androidx.compose.ui.graphics.Color?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (dotColor != null) MacroDot(dotColor)
        Text(text, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
