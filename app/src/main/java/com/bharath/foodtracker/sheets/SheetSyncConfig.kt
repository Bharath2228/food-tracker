package com.bharath.foodtracker.sheets

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * On-device, encrypted storage for the service account key and sheet details. This never
 * leaves the device and is never written to source control — the whole point of asking
 * for it in-app rather than bundling it at build time.
 */
class SheetSyncConfig(context: Context) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "sheet_sync_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    var serviceAccountJson: String?
        get() = prefs.getString("service_account_json", null)
        set(value) = prefs.edit().putString("service_account_json", value).apply()

    var spreadsheetId: String?
        get() = prefs.getString("spreadsheet_id", null)
        set(value) = prefs.edit().putString("spreadsheet_id", value).apply()

    var sheetName: String
        get() = prefs.getString("sheet_name", null) ?: "Sheet1"
        set(value) = prefs.edit().putString("sheet_name", value).apply()

    /** Import keys of the rows already logged from the current sheet, tracked per sheet and tab. */
    var importedKeys: Set<String>
        get() = prefs.getStringSet(importedKeysPref, null)?.toSet().orEmpty()
        set(value) = prefs.edit().putStringSet(importedKeysPref, value).apply()

    private val importedKeysPref: String
        get() = "imported_rows:$spreadsheetId/$sheetName"

    /**
     * Highest row imported by older versions of the app, which only tracked a row number.
     * Null once it has been converted to [importedKeys].
     */
    val legacyLastSyncedRow: Int?
        get() = prefs.getInt("last_synced_row", 1).takeIf { it > 1 }

    fun clearLegacyLastSyncedRow() = prefs.edit().remove("last_synced_row").apply()

    /** Points sync at a sheet. The legacy row number only ever applied to the previous one. */
    fun setSheet(newSpreadsheetId: String?, newSheetName: String) {
        if (newSpreadsheetId != spreadsheetId || newSheetName != sheetName) clearLegacyLastSyncedRow()
        spreadsheetId = newSpreadsheetId
        sheetName = newSheetName
    }

    val isConfigured: Boolean
        get() = !serviceAccountJson.isNullOrBlank() && !spreadsheetId.isNullOrBlank()

    fun clear() = prefs.edit().clear().apply()
}
