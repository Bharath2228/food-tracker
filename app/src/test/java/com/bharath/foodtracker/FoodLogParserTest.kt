package com.bharath.foodtracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class FoodLogParserTest {
    private fun energy(value: String) = parseFoodLogText("Energy: $value").energyKcal

    @Test
    fun `reads plain, grouped and decimal numbers`() {
        assertEquals("620", energy("620 kcal"))
        assertEquals("1200", energy("1,200 kcal"))
        assertEquals("1200.5", energy("1,200.5 kcal"))
        assertEquals("1234567", energy("1,234,567"))
        assertEquals("18.6", energy("18.6"))
        assertEquals("18.6", energy("18,6"))
        assertEquals("1200", energy("1200"))
        assertEquals(".5", energy(".5"))
        assertNull(energy("unknown"))
    }

    @Test
    fun `reads name and serving`() {
        val parsed = parseFoodLogText("Name: Chicken Rice\nServing: 350 g")
        assertEquals("Chicken Rice", parsed.name)
        assertEquals("350", parsed.servingValue)
        assertEquals("g", parsed.servingUnit)
    }

    @Test
    fun `serving is kept in the saved name`() {
        val entry = FoodEntry(name = "Rice", energyKcal = null, fatGrams = null, proteinGrams = null, carbsGrams = null)
        assertEquals("Rice", entry.displayName)
        assertEquals("Rice (350 gram)", entry.copy(serving = "350 gram").displayName)
        assertEquals("Custom log (350 gram)", entry.copy(name = null, serving = "350 gram").displayName)
        assertFalse(entry.hasNutrition)
    }
}
