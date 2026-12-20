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

    /** Last sheet row (1-based, header = row 1) already imported into Health Connect. */
    var lastSyncedRow: Int
        get() = prefs.getInt("last_synced_row", 1)
        set(value) = prefs.edit().putInt("last_synced_row", value).apply()

    val isConfigured: Boolean
        get() = !serviceAccountJson.isNullOrBlank() && !spreadsheetId.isNullOrBlank()

    fun clear() = prefs.edit().clear().apply()
}
