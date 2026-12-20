package com.bharath.foodtracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bharath.foodtracker.FoodEntry
import com.bharath.foodtracker.parseFoodLogText
import com.bharath.foodtracker.ui.theme.OutlineGray
import com.bharath.foodtracker.ui.theme.TextSecondary

private val servingUnits = listOf("gram", "ml", "oz", "serving")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomLogScreen(
    statusMessage: String?,
    onDismissStatus: () -> Unit,
    onViewHistory: () -> Unit,
    onSyncSheet: () -> Unit,
    onCancel: () -> Unit,
    onLog: (FoodEntry, onDone: () -> Unit) -> Unit,
) {
    var energy by rememberSaveable { mutableStateOf("") }
    var fat by rememberSaveable { mutableStateOf("") }
    var protein by rememberSaveable { mutableStateOf("") }
    var carbs by rememberSaveable { mutableStateOf("") }
    var customName by rememberSaveable { mutableStateOf("") }
    var servingSize by rememberSaveable { mutableStateOf("") }
    var servingUnit by rememberSaveable { mutableStateOf(servingUnits.first()) }
    var unitMenuExpanded by remember { mutableStateOf(false) }

    val clipboardManager = LocalClipboardManager.current

    fun applyPastedText() {
        val clip = clipboardManager.getText()?.text ?: return
        val parsed = parseFoodLogText(clip)
        parsed.name?.let { customName = it }
        parsed.servingValue?.let { servingSize = it }
        parsed.servingUnit?.let { unit ->
            servingUnits.firstOrNull { it.startsWith(unit) }?.let { servingUnit = it }
        }
        parsed.energyKcal?.let { energy = it }
        parsed.fatGrams?.let { fat = it }
        parsed.proteinGrams?.let { protein = it }
        parsed.carbsGrams?.let { carbs = it }
    }

    fun clearForm() {
        energy = ""; fat = ""; protein = ""; carbs = ""
        customName = ""; servingSize = ""
    }

    val canLog = energy.isNotBlank() || fat.isNotBlank() || protein.isNotBlank() || carbs.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 48.dp, bottom = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = "Custom log",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            IconButton(onClick = { applyPastedText() }) {
                Icon(Icons.Filled.ContentPaste, contentDescription = "Paste from clipboard", tint = MaterialTheme.colorScheme.onBackground)
            }
            IconButton(onClick = onSyncSheet) {
                Icon(Icons.Filled.CloudSync, contentDescription = "Sync from Google Sheet", tint = MaterialTheme.colorScheme.onBackground)
            }
            IconButton(onClick = onViewHistory) {
                Icon(Icons.Filled.History, contentDescription = "View today's log", tint = MaterialTheme.colorScheme.onBackground)
            }
        }
        Text(
            text = "custom food or just quickly log macros — tap the paste icon to fill this in from muse",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(start = 48.dp, top = 0.dp, end = 8.dp),
        )

        if (statusMessage != null) {
            Spacer(Modifier.height(16.dp))
            Snackbar(
                action = {
                    OutlinedButton(onClick = onDismissStatus) { Text("Dismiss") }
                },
            ) {
                Text(statusMessage)
            }
        }

        Spacer(Modifier.height(32.dp))
        SectionHeader("Nutrition facts")
        Spacer(Modifier.height(16.dp))

        NumberField(label = "Energy", value = energy, onValueChange = { energy = it }, suffix = "kcal")
        Spacer(Modifier.height(16.dp))
        NumberField(label = "Fat", value = fat, onValueChange = { fat = it }, suffix = "g")
        Spacer(Modifier.height(16.dp))
        NumberField(label = "Protein", value = protein, onValueChange = { protein = it }, suffix = "g")
        Spacer(Modifier.height(16.dp))
        NumberField(label = "Carbs", value = carbs, onValueChange = { carbs = it }, suffix = "g")

        Spacer(Modifier.height(32.dp))
        SectionHeader("Save as custom food")
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = customName,
            onValueChange = { customName = it },
            placeholder = { Text("Custom name") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = fieldColors(),
        )

        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = servingSize,
                onValueChange = { servingSize = it },
                placeholder = { Text("Serving size") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors(),
            )
            ExposedDropdownMenuBox(
                expanded = unitMenuExpanded,
                onExpandedChange = { unitMenuExpanded = it },
                modifier = Modifier.widthIn(min = 110.dp),
            ) {
                OutlinedTextField(
                    value = servingUnit,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitMenuExpanded) },
                    modifier = Modifier.menuAnchor(),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors(),
                )
                ExposedDropdownMenu(
                    expanded = unitMenuExpanded,
                    onDismissRequest = { unitMenuExpanded = false },
                ) {
                    servingUnits.forEach { unit ->
                        DropdownMenuItem(
                            text = { Text(unit) },
                            onClick = {
                                servingUnit = unit
                                unitMenuExpanded = false
                            },
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(32.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    onLog(
                        FoodEntry(
                            name = customName.ifBlank { null },
                            energyKcal = energy.toDoubleOrNull(),
                            fatGrams = fat.toDoubleOrNull(),
                            proteinGrams = protein.toDoubleOrNull(),
                            carbsGrams = carbs.toDoubleOrNull(),
                        ),
                        ::clearForm,
                    )
                },
                enabled = canLog,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.background,
                ),
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                Text("Log")
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
}

@Composable
private fun NumberField(label: String, value: String, onValueChange: (String) -> Unit, suffix: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { new -> if (new.all { it.isDigit() || it == '.' }) onValueChange(new) },
        placeholder = { Text(label) },
        suffix = { Text(suffix, color = TextSecondary) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = fieldColors(),
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    unfocusedBorderColor = OutlineGray,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedPlaceholderColor = TextSecondary,
    focusedPlaceholderColor = TextSecondary,
)
