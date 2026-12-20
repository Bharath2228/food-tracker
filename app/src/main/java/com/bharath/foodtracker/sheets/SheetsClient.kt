package com.bharath.foodtracker.sheets

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Minimal read-only client for the Google Sheets v4 REST API using a bearer token. */
class SheetsClient(private val tokenProvider: ServiceAccountTokenProvider) {

    /** Returns every row of [sheetName] (including the header row), as lists of cell strings. */
    fun fetchRows(spreadsheetId: String, sheetName: String): List<List<String>> {
        val range = URLEncoder.encode(sheetName, "UTF-8")
        val url = URL("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values/$range")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer ${tokenProvider.getAccessToken()}")
            connectTimeout = 15_000
            readTimeout = 15_000
        }

        val responseCode = connection.responseCode
        val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream.bufferedReader().use { it.readText() }
        if (responseCode !in 200..299) {
            error("Sheets API error ($responseCode): $responseText")
        }

        val values = JSONObject(responseText).optJSONArray("values") ?: JSONArray()
        return (0 until values.length()).map { rowIndex ->
            val row = values.getJSONArray(rowIndex)
            (0 until row.length()).map { colIndex -> row.optString(colIndex, "") }
        }
    }
}
