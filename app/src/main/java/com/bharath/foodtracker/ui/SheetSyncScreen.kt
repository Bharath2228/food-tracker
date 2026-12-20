package com.bharath.foodtracker.ui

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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bharath.foodtracker.HealthConnectManager
import com.bharath.foodtracker.sheets.SheetFoodEntry
import com.bharath.foodtracker.sheets.SheetSyncConfig
import com.bharath.foodtracker.sheets.SheetSyncManager
import com.bharath.foodtracker.sheets.toFoodEntry
import com.bharath.foodtracker.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetSyncScreen(
    healthConnectManager: HealthConnectManager,
    onBack: () -> Unit,
    onOpenSetup: () -> Unit,
) {
    val context = LocalContext.current
    val config = remember { SheetSyncConfig(context) }
    val syncManager = remember { SheetSyncManager(config) }
    val scope = rememberCoroutineScope()

    var pendingEntries by remember { mutableStateOf<List<SheetFoodEntry>>(emptyList()) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    suspend fun refresh() {
        if (!config.isConfigured) {
            errorMessage = "Connect your Google Sheet first."
            return
        }
        isRefreshing = true
        errorMessage = null
        try {
            pendingEntries = withContext(Dispatchers.IO) { syncManager.fetchNewEntries() }
        } catch (t: Throwable) {
            errorMessage = "Couldn't read the sheet: ${t.message}"
        } finally {
            isRefreshing = false
        }
    }

    fun logEntry(entry: SheetFoodEntry) {
        scope.launch {
            try {
                healthConnectManager.logFood(entry.toFoodEntry())
                syncManager.markImported(entry.rowNumber)
                pendingEntries = pendingEntries.filterNot { it.rowNumber == entry.rowNumber }
            } catch (t: Throwable) {
                errorMessage = "Couldn't save '${entry.name ?: "entry"}': ${t.message}"
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(top = 48.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = "Review sheet log",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            IconButton(onClick = onOpenSetup) {
                Icon(Icons.Filled.Settings, contentDescription = "Connect Google Sheet", tint = MaterialTheme.colorScheme.onBackground)
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Pull down to check for new rows muse added to your sheet.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Spacer(Modifier.height(16.dp))

        if (errorMessage != null) {
            Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(16.dp))
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { scope.launch { refresh() } },
            modifier = Modifier.fillMaxSize(),
        ) {
            if (pendingEntries.isEmpty() && !isRefreshing && errorMessage == null) {
                Text("Nothing new \u2014 you're all caught up.", color = TextSecondary)
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (pendingEntries.size > 1) {
                    item {
                        Button(
                            onClick = { pendingEntries.forEach(::logEntry) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text("Log all ${pendingEntries.size}")
                        }
                    }
                }
                items(pendingEntries, key = { it.rowNumber }) { entry ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = entry.name?.takeIf { it.isNotBlank() } ?: "Row ${entry.rowNumber}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = buildString {
                                    listOfNotNull(entry.date, entry.time, entry.meal, entry.serving)
                                        .forEach { append("$it  \u00b7  ") }
                                    append("${entry.energyKcal?.toInt() ?: 0} kcal")
                                    entry.fatGrams?.let { append("  \u00b7  F ${it.toInt()}g") }
                                    entry.proteinGrams?.let { append("  \u00b7  P ${it.toInt()}g") }
                                    entry.carbsGrams?.let { append("  \u00b7  C ${it.toInt()}g") }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { logEntry(entry) }, shape = RoundedCornerShape(50)) {
                                    Text("Log")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
