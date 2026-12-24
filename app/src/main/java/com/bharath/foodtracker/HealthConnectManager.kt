package com.bharath.foodtracker

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.MealType
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** A single food entry, whether typed on the Custom log screen or parsed from the sheet. */
data class FoodEntry(
    val name: String?,
    val time: Instant = Instant.now(),
    val mealType: Int = MealType.MEAL_TYPE_UNKNOWN,
    val energyKcal: Double?,
    val fatGrams: Double?,
    val proteinGrams: Double?,
    val carbsGrams: Double?,
    val fiberGrams: Double? = null,
    val sugarGrams: Double? = null,
    val sodiumMilligrams: Double? = null,
    val serving: String? = null,
) {
    val hasNutrition: Boolean
        get() = listOf(
            energyKcal, fatGrams, proteinGrams, carbsGrams, fiberGrams, sugarGrams, sodiumMilligrams,
        ).any { it != null }

    /** Health Connect has no serving field, so the serving is kept as part of the name. */
    val displayName: String?
        get() {
            val cleanName = name?.trim()?.ifBlank { null }
            val cleanServing = serving?.trim()?.ifBlank { null } ?: return cleanName
            return "${cleanName ?: "Custom log"} ($cleanServing)"
        }
}

class HealthConnectManager(private val context: Context) {

    val client: HealthConnectClient? by lazy {
        if (HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else {
            null
        }
    }

    companion object {
        val PERMISSIONS = setOf(
            HealthPermission.getWritePermission(NutritionRecord::class),
            HealthPermission.getReadPermission(NutritionRecord::class),
        )

        /** True when Health Connect itself needs to be installed/updated from the Play Store. */
        fun isAvailable(context: Context): Boolean =
            HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    suspend fun hasAllPermissions(): Boolean {
        val granted = client?.permissionController?.getGrantedPermissions() ?: return false
        return granted.containsAll(PERMISSIONS)
    }

    fun requestPermissionsContract() = PermissionController.createRequestPermissionResultContract()

    /** Writes one food entry to Health Connect as a single NutritionRecord. */
    suspend fun logFood(entry: FoodEntry) {
        require(entry.hasNutrition) { "it has no nutrition values" }
        val healthConnectClient = client ?: error("Health Connect is not available on this device")
        val zoneOffset = entry.time.atZone(ZoneId.systemDefault()).offset

        val record = NutritionRecord(
            startTime = entry.time,
            startZoneOffset = zoneOffset,
            endTime = entry.time.plusSeconds(1),
            endZoneOffset = zoneOffset,
            name = entry.displayName,
            mealType = entry.mealType,
            energy = entry.energyKcal?.let { Energy.kilocalories(it) },
            totalFat = entry.fatGrams?.let { Mass.grams(it) },
            protein = entry.proteinGrams?.let { Mass.grams(it) },
            totalCarbohydrate = entry.carbsGrams?.let { Mass.grams(it) },
            dietaryFiber = entry.fiberGrams?.let { Mass.grams(it) },
            sugar = entry.sugarGrams?.let { Mass.grams(it) },
            sodium = entry.sodiumMilligrams?.let { Mass.grams(it / 1000.0) },
            metadata = Metadata.manualEntry(),
        )
        healthConnectClient.insertRecords(listOf(record))
    }

    /** Reads today's logged nutrition entries (local day), most recent first. */
    suspend fun readTodayEntries(): List<NutritionRecord> {
        val healthConnectClient = client ?: return emptyList()
        val zone = ZoneId.systemDefault()
        val startOfDay = ZonedDateTime.now(zone).toLocalDate().atStartOfDay(zone).toInstant()
        val now = Instant.now()

        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = NutritionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startOfDay, now),
            )
        )
        return response.records.sortedByDescending { it.startTime }
    }

    suspend fun deleteEntry(recordId: String) {
        val healthConnectClient = client ?: return
        healthConnectClient.deleteRecords(
            recordType = NutritionRecord::class,
            recordIdsList = listOf(recordId),
            clientRecordIdsList = emptyList(),
        )
    }
}
