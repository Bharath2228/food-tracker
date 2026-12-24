package com.bharath.foodtracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bharath.foodtracker.FoodEntry
import com.bharath.foodtracker.parseFoodLogText
import com.bharath.foodtracker.ui.theme.MacroCarbs
import com.bharath.foodtracker.ui.theme.MacroEnergy
import com.bharath.foodtracker.ui.theme.MacroFat
import com.bharath.foodtracker.ui.theme.MacroProtein
import com.bharath.foodtracker.ui.theme.TextSecondary

private val servingUnits = listOf("gram", "ml", "oz", "serving")

private val numberInput = Regex("\\d*\\.?\\d*")

/** Blank is fine (the field is optional); anything else must be a number of zero or more. */
private fun isValidAmount(text: String): Boolean =
    text.isBlank() || (text.toDoubleOrNull()?.let { it >= 0 } ?: false)

/** Passes on typed text only while it still looks like a number; a decimal comma becomes a dot. */
private fun acceptNumber(new: String, onAccept: (String) -> Unit) {
    val normalized = new.replace(',', '.')
    if (numberInput.matches(normalized)) onAccept(normalized)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomLogScreen(
    statusMessage: StatusMessage?,
    isLogging: Boolean,
    onDismissStatus: () -> Unit,
    onViewHistory: () -> Unit,
    onSyncSheet: () -> Unit,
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
        parsed.servingValue?.let { value ->
            val unit = parsed.servingUnit
            val knownUnit = if (unit == null) {
                servingUnit
            } else {
                servingUnits.firstOrNull { it.startsWith(unit) || unit.startsWith(it) }
            }
            // With a unit the app doesn't offer, leave the serving blank rather than mislabel it.
            servingSize = if (knownUnit != null) value else ""
            knownUnit?.let { servingUnit = it }
        }
        parsed.energyKcal?.let { energy = it }
        parsed.fatGrams?.let { fat = it }
        parsed.proteinGrams?.let { protein = it }
        parsed.carbsGrams?.let { carbs = it }
    }

    fun clearForm() {
        energy = ""; fat = ""; protein = ""; carbs = ""
        customName = ""; servingSize = ""; servingUnit = servingUnits.first()
    }

    val macros = listOf(energy, fat, protein, carbs)
    val canLog = !isLogging && macros.any { it.isNotBlank() } && (macros + servingSize).all(::isValidAmount)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = ScreenTopPadding, bottom = 32.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppLogo()
            Text(
                text = "Custom log",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TonalIconButton(Icons.Filled.ContentPaste, "Paste from clipboard", ::applyPastedText)
                TonalIconButton(Icons.Filled.CloudSync, "Sync from Google Sheet", onSyncSheet)
                TonalIconButton(Icons.Filled.History, "View today's log", onViewHistory)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "custom food or just quickly log macros — tap the paste icon to fill this in from muse",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(end = 8.dp),
        )

        StatusBanner(
            message = statusMessage,
            onDismiss = onDismissStatus,
            modifier = Modifier.padding(top = 16.dp),
        )

        Spacer(Modifier.height(32.dp))
        SectionLabel("Nutrition facts")
        Spacer(Modifier.height(14.dp))

        NumberField(label = "Energy", value = energy, onValueChange = { energy = it }, suffix = "kcal", dotColor = MacroEnergy)
        Spacer(Modifier.height(12.dp))
        NumberField(label = "Fat", value = fat, onValueChange = { fat = it }, suffix = "g", dotColor = MacroFat)
        Spacer(Modifier.height(12.dp))
        NumberField(label = "Protein", value = protein, onValueChange = { protein = it }, suffix = "g", dotColor = MacroProtein)
        Spacer(Modifier.height(12.dp))
        NumberField(label = "Carbs", value = carbs, onValueChange = { carbs = it }, suffix = "g", dotColor = MacroCarbs)

        Spacer(Modifier.height(32.dp))
        SectionLabel("Food details (optional)")
        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = customName,
            onValueChange = { customName = it },
            placeholder = { Text("Food name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = filledFieldColors(),
        )

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = servingSize,
                onValueChange = { new -> acceptNumber(new) { servingSize = it } },
                isError = !isValidAmount(servingSize),
                placeholder = { Text("Serving size", maxLines = 1) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1.6f),
                shape = RoundedCornerShape(16.dp),
                colors = filledFieldColors(),
            )
            ExposedDropdownMenuBox(
                expanded = unitMenuExpanded,
                onExpandedChange = { unitMenuExpanded = it },
                modifier = Modifier.weight(1f),
            ) {
                OutlinedTextField(
                    value = servingUnit,
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitMenuExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = filledFieldColors(),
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

        Spacer(Modifier.height(36.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = ::clearForm,
                enabled = !isLogging,
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f).height(54.dp),
            ) {
                Text("Clear")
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
                            serving = servingSize.ifBlank { null }?.let { "$it $servingUnit" },
                        ),
                        ::clearForm,
                    )
                },
                enabled = canLog,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.weight(1f).height(54.dp),
            ) {
                Text(if (isLogging) "Logging…" else "Log", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    suffix: String,
    dotColor: androidx.compose.ui.graphics.Color,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { new -> acceptNumber(new, onValueChange) },
        isError = !isValidAmount(value),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End),
        leadingIcon = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(start = 16.dp),
            ) {
                MacroDot(dotColor)
                Text(label, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
            }
        },
        suffix = { Text(suffix, color = TextSecondary) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = filledFieldColors(),
    )
}
