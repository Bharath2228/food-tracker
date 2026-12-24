package com.bharath.foodtracker.sheets

/**
 * Gives each row a key made from its content, so rows can be logged in any order and a
 * sheet can be cleared and refilled without new rows being mistaken for old ones.
 * Identical rows are told apart by a counter.
 */
fun List<SheetFoodEntry>.withImportKeys(): List<SheetFoodEntry> {
    val seen = mutableMapOf<String, Int>()
    return map { entry ->
        val content = with(entry) {
            listOf(
                date, time, meal, name, serving, energyKcal, fatGrams, proteinGrams,
                carbsGrams, fiberGrams, sugarGrams, sodiumMilligrams,
            ).joinToString("|") { it?.toString().orEmpty() }
        }
        val occurrence = (seen[content] ?: 0) + 1
        seen[content] = occurrence
        entry.copy(importKey = "$content#$occurrence")
    }
}

/**
 * Keys of the rows in [entries] that were already logged. Keys of rows no longer in the
 * sheet are dropped. [legacyLastRow] is the highest row logged by older app versions; a
 * sheet with fewer rows than that has been cleared since, so it is ignored.
 */
fun importedKeysInSheet(
    entries: List<SheetFoodEntry>,
    storedKeys: Set<String>,
    legacyLastRow: Int?,
    sheetRowCount: Int,
): Set<String> {
    val legacyRows = if (legacyLastRow != null && sheetRowCount >= legacyLastRow) 1..legacyLastRow else IntRange.EMPTY
    return entries
        .filter { it.importKey in storedKeys || it.rowNumber in legacyRows }
        .map { it.importKey }
        .toSet()
}
