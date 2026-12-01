package com.tanusha.topoff.model

import java.time.YearMonth

/**
 * The answers TopOff gives. All math lives here so it is easy to test and explain.
 */
data class Insights(
    val costPerMile: Double,        // dollars per mile
    val milesPerGallon: Double,
    val spentThisMonth: Double,
    val cheapestStation: String?,
    val cheapestStationPrice: Double?,
    val totalMiles: Int,
    val totalSpent: Double
)

object InsightsCalculator {

    fun from(fillUps: List<FillUp>): Insights {
        val sorted = fillUps.sortedBy { it.odometerMiles }
        if (sorted.size < 2) {
            return Insights(0.0, 0.0, spentThisMonth(sorted), null, null, 0, sorted.sumOf { it.totalCost })
        }

        // Miles driven between the first and last fill-up.
        val miles = sorted.last().odometerMiles - sorted.first().odometerMiles

        // The first fill-up's fuel was used to drive *to* the second one,
        // so the fuel that covered `miles` is everything except the LAST fill-up.
        val fuelUsed = sorted.dropLast(1)
        val gallonsUsed = fuelUsed.sumOf { it.gallons }
        val dollarsUsed = fuelUsed.sumOf { it.totalCost }

        val cheapest = fillUps
            .groupBy { it.station }
            .mapValues { (_, list) -> list.map { it.pricePerGallon }.average() }
            .minByOrNull { it.value }

        return Insights(
            costPerMile = if (miles > 0) dollarsUsed / miles else 0.0,
            milesPerGallon = if (gallonsUsed > 0) miles / gallonsUsed else 0.0,
            spentThisMonth = spentThisMonth(fillUps),
            cheapestStation = cheapest?.key,
            cheapestStationPrice = cheapest?.value,
            totalMiles = miles,
            totalSpent = fillUps.sumOf { it.totalCost }
        )
    }

    private fun spentThisMonth(fillUps: List<FillUp>): Double {
        val now = YearMonth.now()
        return fillUps.filter { YearMonth.from(it.date) == now }.sumOf { it.totalCost }
    }
}
