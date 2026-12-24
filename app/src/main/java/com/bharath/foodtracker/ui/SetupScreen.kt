package com.bharath.foodtracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bharath.foodtracker.sheets.SheetSyncConfig
import com.bharath.foodtracker.sheets.parseServiceAccountJson
import com.bharath.foodtracker.ui.theme.TextSecondary

@Composable
fun SetupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val config = remember { SheetSyncConfig(context) }
    val clipboardManager = LocalClipboardManager.current

    var serviceAccountJson by remember { mutableStateOf(config.serviceAccountJson.orEmpty()) }
    var spreadsheetId by remember { mutableStateOf(config.spreadsheetId.orEmpty()) }
    var sheetName by remember { mutableStateOf(config.sheetName) }
    var statusMessage by remember { mutableStateOf<StatusMessage?>(null) }

    // Once a complete key is in place, show whose it is instead of the secret itself.
    val keyEmail = remember(serviceAccountJson) {
        runCatching { parseServiceAccountJson(serviceAccountJson).clientEmail }.getOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = ScreenTopPadding, bottom = 32.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TonalIconButton(Icons.Filled.ArrowBack, "Back", onBack)
            Text(
                text = "Connect Google Sheet",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "One-time setup. See the README for how to create the service account " +
                "and share your sheet with it.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )

        Spacer(Modifier.height(28.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Service account JSON key")
            Spacer(Modifier.weight(1f))
            if (keyEmail == null) {
                TonalIconButton(
                    icon = Icons.Filled.ContentPaste,
                    contentDescription = "Paste",
                    onClick = { clipboardManager.getText()?.text?.let { serviceAccountJson = it } },
                )
            } else {
                TextButton(onClick = { serviceAccountJson = "" }) { Text("Replace") }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (keyEmail == null) {
            OutlinedTextField(
                value = serviceAccountJson,
                onValueChange = { serviceAccountJson = it },
                placeholder = { Text("Paste the whole .json file contents here") },
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
                shape = RoundedCornerShape(16.dp),
                colors = filledFieldColors(),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                    .padding(16.dp),
            ) {
                Text("Key added (hidden)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(keyEmail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        Spacer(Modifier.height(24.dp))

        SectionLabel("Spreadsheet ID")
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = spreadsheetId,
            onValueChange = { spreadsheetId = it },
            placeholder = { Text("The long ID in the sheet's URL") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = filledFieldColors(),
        )

        Spacer(Modifier.height(24.dp))

        SectionLabel("Sheet / tab name")
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = sheetName,
            onValueChange = { sheetName = it },
            placeholder = { Text("Sheet1") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = filledFieldColors(),
        )

        StatusBanner(
            message = statusMessage,
            onDismiss = { statusMessage = null },
            modifier = Modifier.padding(top = 20.dp),
        )

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = {
                if (keyEmail == null && serviceAccountJson.isNotBlank()) {
                    statusMessage = StatusMessage(
                        "That isn't a complete service account key. Paste the whole .json file.",
                        isError = true,
                    )
                } else {
                    config.serviceAccountJson = serviceAccountJson.trim().ifBlank { null }
                    config.setSheet(spreadsheetId.trim().ifBlank { null }, sheetName.trim().ifBlank { "Sheet1" })
                    statusMessage = StatusMessage("Saved.", isError = false)
                }
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text("Save", style = MaterialTheme.typography.labelLarge)
        }
    }
}
