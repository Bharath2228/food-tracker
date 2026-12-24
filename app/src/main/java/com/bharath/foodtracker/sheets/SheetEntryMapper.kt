package com.bharath.foodtracker.sheets

import androidx.health.connect.client.records.MealType
import com.bharath.foodtracker.FoodEntry
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Expected sheet formats: Date as yyyy-MM-dd (e.g. 2026-12-20), Time as 24-hour H:mm
 * (e.g. 9:05 or 14:30). If either is missing or doesn't parse, falls back to "now".
 */
private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val TIME_FORMATTER = DateTimeFormatter.ofPattern("H:mm")

fun SheetFoodEntry.toInstant(): Instant {
    val date = date?.let { runCatching { LocalDate.parse(it, DATE_FORMATTER) }.getOrNull() }
        ?: return Instant.now()
    val localTime = time?.let { runCatching { LocalTime.parse(it, TIME_FORMATTER) }.getOrNull() }
        ?: LocalTime.NOON
    return LocalDateTime.of(date, localTime).atZone(ZoneId.systemDefault()).toInstant()
}

fun SheetFoodEntry.toMealType(): Int =
    when (meal?.trim()?.lowercase()) {
        "breakfast" -> MealType.MEAL_TYPE_BREAKFAST
        "lunch" -> MealType.MEAL_TYPE_LUNCH
        "dinner" -> MealType.MEAL_TYPE_DINNER
        "snack" -> MealType.MEAL_TYPE_SNACK
        else -> MealType.MEAL_TYPE_UNKNOWN
    }

fun SheetFoodEntry.toFoodEntry(): FoodEntry = FoodEntry(
    name = name,
    time = toInstant(),
    mealType = toMealType(),
    energyKcal = energyKcal,
    fatGrams = fatGrams,
    proteinGrams = proteinGrams,
    carbsGrams = carbsGrams,
    fiberGrams = fiberGrams,
    sugarGrams = sugarGrams,
    sodiumMilligrams = sodiumMilligrams,
    serving = serving,
)
