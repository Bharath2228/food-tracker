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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.bharath.foodtracker.ui.theme.MacroCarbs
import com.bharath.foodtracker.ui.theme.MacroEnergy
import com.bharath.foodtracker.ui.theme.MacroFat
import com.bharath.foodtracker.ui.theme.MacroProtein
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

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(top = 48.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TonalIconButton(Icons.Filled.ArrowBack, "Back", onBack)
            Text(
                text = "Review sheet log",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
            TonalIconButton(Icons.Filled.Settings, "Connect Google Sheet", onOpenSetup)
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Pull down to check for new rows muse added to your sheet.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Spacer(Modifier.height(16.dp))

        StatusBanner(message = errorMessage, isError = true, onDismiss = { errorMessage = null })
        if (errorMessage != null) Spacer(Modifier.height(16.dp))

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
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text("Log all ${pendingEntries.size}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                items(pendingEntries, key = { it.rowNumber }) { entry ->
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = entry.name?.takeIf { it.isNotBlank() } ?: "Row ${entry.rowNumber}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = listOfNotNull(entry.date, entry.time, entry.meal, entry.serving).joinToString("  \u00b7  "),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MacroDot(MacroEnergy)
                                    Text("${entry.energyKcal?.toInt() ?: 0} kcal", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                entry.fatGrams?.let {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MacroDot(MacroFat)
                                        Text("${it.toInt()}g", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                entry.proteinGrams?.let {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MacroDot(MacroProtein)
                                        Text("${it.toInt()}g", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                entry.carbsGrams?.let {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MacroDot(MacroCarbs)
                                        Text("${it.toInt()}g", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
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
