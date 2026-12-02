package com.tanusha.topoff.model

import java.time.LocalDate

/**
 * One visit to the pump.
 * odometerMiles = what the car's odometer read at this fill-up.
 */
data class FillUp(
    val id: Long,
    val date: LocalDate,
    val station: String,
    val gallons: Double,
    val pricePerGallon: Double,
    val odometerMiles: Int,
    val isFullTank: Boolean = true
) {
    val totalCost: Double get() = gallons * pricePerGallon

    /** Auto-detected fill-ups arrive without a price until the user taps one in. */
    val needsPrice: Boolean get() = pricePerGallon <= 0.0
}
