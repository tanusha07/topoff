package com.tanusha.topoff.data.smartcar

import android.content.Context
import android.location.Geocoder
import com.tanusha.topoff.data.SettingsStore
import com.tanusha.topoff.model.FillUp
import java.time.LocalDate
import java.util.Locale

/**
 * The "zero typing" brain: compares the car's current fuel level with the last one we saw.
 * A jump of 15 percentage points or more means someone filled the tank.
 */
class FillUpDetector(
    private val context: Context,
    private val tokens: TokenStore,
    private val settings: SettingsStore
) {

    companion object { const val JUMP_THRESHOLD = 15f }

    sealed class Result {
        data class Detected(val fillUp: FillUp) : Result()
        object NoChange : Result()
        object FirstReading : Result()
    }

    fun check(status: VehicleStatus): Result {
        val previousFuel = tokens.lastFuelPercent
        val result = when {
            previousFuel < 0f -> Result.FirstReading
            status.fuelPercent - previousFuel >= JUMP_THRESHOLD -> Result.Detected(buildFillUp(status, previousFuel))
            else -> Result.NoChange
        }
        tokens.lastFuelPercent = status.fuelPercent
        tokens.lastOdometerMiles = status.odometerMiles
        tokens.lastSyncMillis = System.currentTimeMillis()
        return result
    }

    private fun buildFillUp(status: VehicleStatus, previousFuel: Float): FillUp {
        val gallons = (status.fuelPercent - previousFuel) / 100f * settings.tankGallons
        return FillUp(
            id = 0,
            date = LocalDate.now(),
            station = stationName(status.latitude, status.longitude),
            gallons = String.format(Locale.US, "%.1f", gallons).toDouble(),
            pricePerGallon = 0.0,          // unknown — the one thing the user taps in
            odometerMiles = status.odometerMiles,
            isFullTank = status.fuelPercent >= 90f
        )
    }

    /** Turns GPS into a readable place. Real station names come later via a Places API. */
    @Suppress("DEPRECATION")
    private fun stationName(lat: Double?, lng: Double?): String {
        if (lat == null || lng == null || lat.isNaN() || lng.isNaN()) return "Unknown station"
        return runCatching {
            val address = Geocoder(context, Locale.US).getFromLocation(lat, lng, 1)?.firstOrNull()
            val street = address?.thoroughfare
            val city = address?.locality
            when {
                street != null && city != null -> "Gas near $street, $city"
                city != null -> "Gas in $city"
                else -> "Unknown station"
            }
        }.getOrDefault("Unknown station")
    }
}
