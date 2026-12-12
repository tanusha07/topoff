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

    companion object {
        const val JUMP_THRESHOLD = 15f

        /** What a new fuel reading means compared with the last one. No I/O, so it is easy to test. */
        fun judge(previousFuel: Float, currentFuel: Float?): Judgement = when {
            currentFuel == null || currentFuel.isNaN() -> Judgement.NoReading
            previousFuel < 0f -> Judgement.FirstReading
            currentFuel - previousFuel >= JUMP_THRESHOLD -> Judgement.Jump
            else -> Judgement.NoChange
        }

        /** Builds the auto-detected fill-up. The price is unknown: the user taps it in later. */
        fun buildFillUp(
            previousFuel: Float, currentFuel: Float, tankGallons: Float,
            station: String, odometerMiles: Int, date: LocalDate = LocalDate.now()
        ): FillUp {
            val gallons = (currentFuel - previousFuel) / 100f * tankGallons
            return FillUp(
                id = 0,
                date = date,
                station = station,
                gallons = String.format(Locale.US, "%.1f", gallons).toDouble(),
                pricePerGallon = 0.0,
                odometerMiles = odometerMiles,
                isFullTank = currentFuel >= 90f
            )
        }
    }

    enum class Judgement { NoReading, FirstReading, Jump, NoChange }

    sealed class Result {
        data class Detected(val fillUp: FillUp) : Result()
        object NoChange : Result()
        object FirstReading : Result()
        /** The car sent no fuel level this time. Nothing is saved, and the old baseline stays. */
        object NoReading : Result()
    }

    /**
     * Looks at the car's reading but does NOT remember it yet. The caller saves the fill-up first
     * and then calls [commit], so a failed save can never move the baseline past a real fill-up.
     */
    fun check(status: VehicleStatus): Result {
        val previousFuel = tokens.lastFuelPercent
        val fuel = status.fuelPercent
        return when (judge(previousFuel, fuel)) {
            Judgement.NoReading -> Result.NoReading
            Judgement.FirstReading -> Result.FirstReading
            Judgement.NoChange -> Result.NoChange
            Judgement.Jump -> Result.Detected(
                buildFillUp(
                    previousFuel, fuel!!, settings.tankGallons,
                    stationName(status.latitude, status.longitude), status.odometerMiles
                )
            )
        }
    }

    /** Remembers this reading as the new baseline. */
    fun commit(status: VehicleStatus) {
        val fuel = status.fuelPercent ?: return
        tokens.lastFuelPercent = fuel
        tokens.lastOdometerMiles = status.odometerMiles
        tokens.lastSyncMillis = System.currentTimeMillis()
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
