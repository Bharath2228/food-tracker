package com.bharath.foodtracker.sheets

/** Orchestrates: read config -> fetch sheet -> parse -> keep only rows not yet imported. */
class SheetSyncManager(private val config: SheetSyncConfig) {

    /** Returns rows that haven't been logged yet, in sheet order. */
    fun fetchNewEntries(): List<SheetFoodEntry> {
        val serviceAccountJson = config.serviceAccountJson
            ?: error("No service account configured yet. Set it up first.")
        val spreadsheetId = config.spreadsheetId
            ?: error("No spreadsheet ID configured yet. Set it up first.")

        val credentials = parseServiceAccountJson(serviceAccountJson)
        val tokenProvider = ServiceAccountTokenProvider(credentials)
        val client = SheetsClient(tokenProvider)

        val rows = client.fetchRows(spreadsheetId, config.sheetName)
        val entries = parseSheetRows(rows)
        val imported = importedKeysInSheet(entries, config.importedKeys, config.legacyLastSyncedRow, rows.size)
        config.importedKeys = imported
        config.clearLegacyLastSyncedRow()
        return entries.filterNot { it.importKey in imported }
    }

    fun markImported(entry: SheetFoodEntry) {
        config.importedKeys = config.importedKeys + entry.importKey
    }
}
