package com.bharath.foodtracker

/**
 * Result of parsing a pasted block of "Label: value" lines, e.g. what you'd ask
 * an assistant (muse) to produce for a food. Any field can be missing.
 */
data class ParsedLog(
    val name: String? = null,
    val servingValue: String? = null,
    val servingUnit: String? = null,
    val energyKcal: String? = null,
    val fatGrams: String? = null,
    val proteinGrams: String? = null,
    val carbsGrams: String? = null,
)

/** "1,200" or "1,200.5": commas group thousands. */
private val THOUSANDS_NUMBER = Regex("-?\\b\\d{1,3}(?:,\\d{3})+(?:\\.\\d+)?(?![\\d,])")

/** "620", "18.6", ".5", or a decimal comma such as "18,6". */
private val PLAIN_NUMBER = Regex("-?(?:\\d+(?:[.,]\\d+)?|\\.\\d+)")

/**
 * Parses text in the form:
 *
 * ```
 * Name: Chicken Rice
 * Serving: 350 g
 * Energy: 620 kcal
 * Fat: 18 g
 * Protein: 45 g
 * Carbs: 70 g
 * ```
 *
 * Lines can be in any order, any subset of fields can be present, keys are
 * case-insensitive, and a handful of common synonyms are recognized so slightly
 * different wording from muse still parses.
 */
fun parseFoodLogText(text: String): ParsedLog {
    val fields = mutableMapOf<String, String>()
    for (rawLine in text.lines()) {
        val line = rawLine.trim()
        if (line.isEmpty()) continue
        val separatorIndex = line.indexOf(':')
        if (separatorIndex == -1) continue
        val key = line.substring(0, separatorIndex).trim().lowercase()
        val value = line.substring(separatorIndex + 1).trim()
        if (key.isNotEmpty() && value.isNotEmpty()) {
            fields[key] = value
        }
    }

    fun find(vararg keys: String): String? {
        for (key in keys) {
            fields[key]?.let { return it }
        }
        return null
    }

    fun firstNumber(value: String?): String? {
        if (value == null) return null
        THOUSANDS_NUMBER.find(value)?.let { return it.value.replace(",", "") }
        return PLAIN_NUMBER.find(value)?.value?.replace(',', '.')
    }

    fun firstUnit(value: String?): String? {
        if (value == null) return null
        return Regex("[a-zA-Z]+").find(value)?.value?.lowercase()
    }

    val servingRaw = find("serving", "serving size", "portion", "portion size")

    return ParsedLog(
        name = find("name", "food", "food name", "item", "custom name"),
        servingValue = firstNumber(servingRaw),
        servingUnit = firstUnit(servingRaw),
        energyKcal = firstNumber(find("energy", "calories", "kcal", "cal")),
        fatGrams = firstNumber(find("fat", "total fat")),
        proteinGrams = firstNumber(find("protein")),
        carbsGrams = firstNumber(find("carbs", "carb", "carbohydrates", "carbohydrate", "total carbohydrate")),
    )
}
