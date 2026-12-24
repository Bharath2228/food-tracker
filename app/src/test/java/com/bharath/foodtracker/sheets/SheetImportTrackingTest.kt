package com.bharath.foodtracker.sheets

import androidx.health.connect.client.records.MealType
import org.junit.Assert.assertEquals
import org.junit.Test

class SheetImportTrackingTest {
    private val header = listOf("Date", "Meal", "Name", "Energy (kcal)")

    private fun sheet(vararg names: String) =
        parseSheetRows(listOf(header) + names.map { listOf("2026-12-24", "Lunch", it, "1,200") })

    private fun pending(entries: List<SheetFoodEntry>, stored: Set<String>, legacy: Int? = null): List<String?> {
        val imported = importedKeysInSheet(entries, stored, legacy, entries.size + 1)
        return entries.filterNot { it.importKey in imported }.map { it.name }
    }

    @Test
    fun `logging a later row keeps earlier rows pending`() {
        val entries = sheet("a", "b", "c")
        assertEquals(listOf("a", "b"), pending(entries, setOf(entries[2].importKey)))
    }

    @Test
    fun `sheet refilled to the same length shows its new rows`() {
        val old = sheet("a", "b").map { it.importKey }.toSet()
        assertEquals(listOf("c", "d"), pending(sheet("c", "d"), old))
    }

    @Test
    fun `identical rows are tracked separately`() {
        val entries = sheet("coffee", "coffee")
        assertEquals(listOf("coffee"), pending(entries, setOf(entries[0].importKey)))
    }

    @Test
    fun `rows logged by older app versions stay logged`() {
        assertEquals(listOf("c"), pending(sheet("a", "b", "c"), emptySet(), legacy = 3))
        assertEquals(listOf("a"), pending(sheet("a"), emptySet(), legacy = 3))
    }

    @Test
    fun `maps meal names`() {
        assertEquals(MealType.MEAL_TYPE_LUNCH, sheet("a").single().toMealType())
        assertEquals(MealType.MEAL_TYPE_UNKNOWN, sheet("a").single().copy(meal = "Brunch").toMealType())
    }
}
