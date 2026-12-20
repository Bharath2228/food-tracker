package com.bharath.foodtracker.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.bharath.foodtracker.ui.theme.OutlineGray
import com.bharath.foodtracker.ui.theme.TextSecondary

@Composable
fun SetupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val config = remember { SheetSyncConfig(context) }
    val clipboardManager = LocalClipboardManager.current

    var serviceAccountJson by remember { mutableStateOf(config.serviceAccountJson.orEmpty()) }
    var spreadsheetId by remember { mutableStateOf(config.spreadsheetId.orEmpty()) }
    var sheetName by remember { mutableStateOf(config.sheetName) }
    var savedMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 48.dp, bottom = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = "Connect Google Sheet",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "One-time setup. See the README for how to create the service account " +
                "and share your sheet with it.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )

        Spacer(Modifier.height(24.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Service account JSON key",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = {
                clipboardManager.getText()?.text?.let { serviceAccountJson = it }
            }) {
                Icon(Icons.Filled.ContentPaste, contentDescription = "Paste", tint = MaterialTheme.colorScheme.onBackground)
            }
        }
        OutlinedTextField(
            value = serviceAccountJson,
            onValueChange = { serviceAccountJson = it },
            placeholder = { Text("Paste the whole .json file contents here") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
            shape = RoundedCornerShape(12.dp),
            colors = fieldColorsFor(),
        )

        Spacer(Modifier.height(24.dp))

        Text("Spreadsheet ID", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = spreadsheetId,
            onValueChange = { spreadsheetId = it },
            placeholder = { Text("The long ID in the sheet's URL") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = fieldColorsFor(),
        )

        Spacer(Modifier.height(24.dp))

        Text("Sheet / tab name", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = sheetName,
            onValueChange = { sheetName = it },
            placeholder = { Text("Sheet1") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = fieldColorsFor(),
        )

        if (savedMessage != null) {
            Spacer(Modifier.height(16.dp))
            Text(savedMessage!!, color = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = {
                config.serviceAccountJson = serviceAccountJson.trim().ifBlank { null }
                config.spreadsheetId = spreadsheetId.trim().ifBlank { null }
                config.sheetName = sheetName.trim().ifBlank { "Sheet1" }
                savedMessage = "Saved."
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(50),
        ) {
            Text("Save")
        }
    }
}

@Composable
private fun fieldColorsFor() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    unfocusedBorderColor = OutlineGray,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedPlaceholderColor = TextSecondary,
    focusedPlaceholderColor = TextSecondary,
)
