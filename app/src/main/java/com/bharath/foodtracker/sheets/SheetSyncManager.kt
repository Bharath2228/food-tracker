package com.bharath.foodtracker.sheets

/** Orchestrates: read config -> fetch sheet -> parse -> keep only rows not yet imported. */
class SheetSyncManager(private val config: SheetSyncConfig) {

    /** Returns rows after [SheetSyncConfig.lastSyncedRow], in sheet order. */
    fun fetchNewEntries(): List<SheetFoodEntry> {
        val serviceAccountJson = config.serviceAccountJson
            ?: error("No service account configured yet. Set it up first.")
        val spreadsheetId = config.spreadsheetId
            ?: error("No spreadsheet ID configured yet. Set it up first.")

        val credentials = parseServiceAccountJson(serviceAccountJson)
        val tokenProvider = ServiceAccountTokenProvider(credentials)
        val client = SheetsClient(tokenProvider)

        val rows = client.fetchRows(spreadsheetId, config.sheetName)
        // If the sheet now has fewer rows than our last synced row, it was cleared out from
        // under us (e.g. a daily wipe) — row numbers start over, so forget the old watermark.
        if (rows.size < config.lastSyncedRow) {
            config.lastSyncedRow = 1
        }
        val entries = parseSheetRows(rows)
        return entries.filter { it.rowNumber > config.lastSyncedRow }
    }

    fun markImported(rowNumber: Int) {
        if (rowNumber > config.lastSyncedRow) {
            config.lastSyncedRow = rowNumber
        }
    }
}
