package com.bharath.foodtracker.sheets

/**
 * One parsed row from the log sheet. [rowNumber] is the 1-based row in the sheet
 * (header is row 1); [importKey] identifies the row by its content, see [withImportKeys].
 */
data class SheetFoodEntry(
    val rowNumber: Int,
    val date: String?,
    val time: String?,
    val meal: String?,
    val name: String?,
    val serving: String?,
    val energyKcal: Double?,
    val fatGrams: Double?,
    val proteinGrams: Double?,
    val carbsGrams: Double?,
    val fiberGrams: Double?,
    val sugarGrams: Double?,
    val sodiumMilligrams: Double?,
    val importKey: String = "",
)

private val columnAliases = mapOf(
    "date" to listOf("date"),
    "time" to listOf("time"),
    "meal" to listOf("meal", "meal type"),
    "name" to listOf("name", "food", "food name", "item"),
    "serving" to listOf("serving", "serving size", "portion"),
    "energy" to listOf("energy", "energy (kcal)", "calories", "kcal"),
    "fat" to listOf("fat", "fat (g)"),
    "protein" to listOf("protein", "protein (g)"),
    "carbs" to listOf("carbs", "carbs (g)", "carbohydrates", "carbohydrate"),
    "fiber" to listOf("fiber", "fiber (g)", "dietary fiber"),
    "sugar" to listOf("sugar", "sugar (g)"),
    "sodium" to listOf("sodium", "sodium (mg)"),
)

/** [rows] must include the header row first (as returned by [SheetsClient.fetchRows]). */
fun parseSheetRows(rows: List<List<String>>): List<SheetFoodEntry> {
    if (rows.isEmpty()) return emptyList()
    val header = rows.first().map { it.trim().lowercase() }

    fun columnIndex(key: String): Int {
        val aliases = columnAliases.getValue(key)
        return header.indexOfFirst { cell -> aliases.any { alias -> cell == alias } }
    }

    val dateIdx = columnIndex("date")
    val timeIdx = columnIndex("time")
    val mealIdx = columnIndex("meal")
    val nameIdx = columnIndex("name")
    val servingIdx = columnIndex("serving")
    val energyIdx = columnIndex("energy")
    val fatIdx = columnIndex("fat")
    val proteinIdx = columnIndex("protein")
    val carbsIdx = columnIndex("carbs")
    val fiberIdx = columnIndex("fiber")
    val sugarIdx = columnIndex("sugar")
    val sodiumIdx = columnIndex("sodium")

    fun cell(row: List<String>, idx: Int): String? =
        if (idx in row.indices) row[idx].trim().ifBlank { null } else null

    fun number(row: List<String>, idx: Int): Double? =
        cell(row, idx)?.replace(Regex("[^0-9.\\-]"), "")?.toDoubleOrNull()

    return rows.drop(1).mapIndexedNotNull { i, row ->
        if (row.all { it.isBlank() }) return@mapIndexedNotNull null
        SheetFoodEntry(
            rowNumber = i + 2,
            date = cell(row, dateIdx),
            time = cell(row, timeIdx),
            meal = cell(row, mealIdx),
            name = cell(row, nameIdx),
            serving = cell(row, servingIdx),
            energyKcal = number(row, energyIdx),
            fatGrams = number(row, fatIdx),
            proteinGrams = number(row, proteinIdx),
            carbsGrams = number(row, carbsIdx),
            fiberGrams = number(row, fiberIdx),
            sugarGrams = number(row, sugarIdx),
            sodiumMilligrams = number(row, sodiumIdx),
        )
    }.withImportKeys()
}
