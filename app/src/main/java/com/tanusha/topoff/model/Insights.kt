package com.tanusha.topoff.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

/** One bar in a chart: a label like "Nov" or "W48" and a dollar amount. */
data class SpendBucket(val label: String, val amount: Double)

/** One point on the MPG line: the date of a fill-up and the MPG achieved since the previous one. */
data class MpgPoint(val date: LocalDate, val mpg: Double)

/**
 * The answers TopOff gives. All math lives here so it is easy to test and explain.
 */
data class Insights(
    val costPerMile: Double,        // dollars per mile
    val milesPerGallon: Double,
    val spentThisMonth: Double,
    val cheapestStation: String?,
    val cheapestStationPrice: Double?,
    val cheapestDay: String?,       // e.g. "Tuesday"
    val cheapestDayPrice: Double?,
    val totalMiles: Int,
    val totalSpent: Double,
    val weeklySpend: List<SpendBucket>,   // last 8 weeks, oldest first
    val monthlySpend: List<SpendBucket>,  // last 6 months, oldest first
    val mpgTrend: List<MpgPoint>          // oldest first
)

object InsightsCalculator {

    fun from(fillUps: List<FillUp>): Insights {
        val sorted = fillUps.sortedBy { it.odometerMiles }
        val totalSpent = fillUps.sumOf { it.totalCost }

        if (sorted.size < 2) {
            return Insights(
                0.0, 0.0, spentThisMonth(sorted), null, null, null, null, 0, totalSpent,
                weeklySpend(fillUps), monthlySpend(fillUps), emptyList()
            )
        }

        val totalMiles = sorted.last().odometerMiles - sorted.first().odometerMiles

        // MPG is only trustworthy between FULL tanks: a partial fill hides how much fuel
        // was really burned. So measure from the first full tank to the last full tank,
        // counting every fill-up in between (partial ones included).
        // With fewer than two full tanks, fall back to the whole range (all but the last fill-up).
        val fullIdx = sorted.indices.filter { sorted[it].isFullTank }
        val span: List<FillUp>
        val miles: Int
        if (fullIdx.size >= 2) {
            span = sorted.subList(fullIdx.first() + 1, fullIdx.last() + 1)
            miles = sorted[fullIdx.last()].odometerMiles - sorted[fullIdx.first()].odometerMiles
        } else {
            span = sorted.dropLast(1)
            miles = totalMiles
        }
        val gallonsUsed = span.sumOf { it.gallons }
        val dollarsUsed = span.sumOf { it.totalCost }   // price-less fill-ups count as $0 until priced

        val priced = fillUps.filter { !it.needsPrice }
        val cheapestStation = priced
            .groupBy { it.station }
            .mapValues { (_, list) -> list.map { it.pricePerGallon }.average() }
            .minByOrNull { it.value }

        val cheapestDay = priced
            .groupBy { it.date.dayOfWeek }
            .mapValues { (_, list) -> list.map { it.pricePerGallon }.average() }
            .minByOrNull { it.value }

        return Insights(
            costPerMile = if (miles > 0) dollarsUsed / miles else 0.0,
            milesPerGallon = if (gallonsUsed > 0) miles / gallonsUsed else 0.0,
            spentThisMonth = spentThisMonth(fillUps),
            cheapestStation = cheapestStation?.key,
            cheapestStationPrice = cheapestStation?.value,
            cheapestDay = cheapestDay?.key?.displayName(),
            cheapestDayPrice = cheapestDay?.value,
            totalMiles = totalMiles,
            totalSpent = totalSpent,
            weeklySpend = weeklySpend(fillUps),
            monthlySpend = monthlySpend(fillUps),
            mpgTrend = mpgTrend(sorted)
        )
    }

    private fun spentThisMonth(fillUps: List<FillUp>): Double {
        val now = YearMonth.now()
        return fillUps.filter { YearMonth.from(it.date) == now }.sumOf { it.totalCost }
    }

    /** Last 6 calendar months, including empty ones, oldest first. */
    private fun monthlySpend(fillUps: List<FillUp>, months: Int = 6): List<SpendBucket> {
        val now = YearMonth.now()
        return (months - 1 downTo 0).map { back ->
            val ym = now.minusMonths(back.toLong())
            val amount = fillUps.filter { YearMonth.from(it.date) == ym }.sumOf { it.totalCost }
            SpendBucket(ym.month.getDisplayName(TextStyle.SHORT, Locale.US), amount)
        }
    }

    /** Last 8 weeks (Mon–Sun), including empty ones, oldest first. Label = Monday's date, e.g. "11/24". */
    private fun weeklySpend(fillUps: List<FillUp>, weeks: Int = 8): List<SpendBucket> {
        val thisMonday = LocalDate.now().with(WeekFields.ISO.dayOfWeek(), 1)
        return (weeks - 1 downTo 0).map { back ->
            val start = thisMonday.minusWeeks(back.toLong())
            val end = start.plusDays(6)
            val amount = fillUps
                .filter { !it.date.isBefore(start) && !it.date.isAfter(end) }
                .sumOf { it.totalCost }
            SpendBucket("${start.monthValue}/${start.dayOfMonth}", amount)
        }
    }

    /**
     * MPG between consecutive full tanks (gallons of every fill-up in between are added up).
     * With fewer than two full tanks, falls back to each consecutive pair of fill-ups.
     * Points with no gallons or no distance are skipped instead of drawn as 0 MPG.
     */
    private fun mpgTrend(sorted: List<FillUp>): List<MpgPoint> {
        val fullIdx = sorted.indices.filter { sorted[it].isFullTank }
        val points = if (fullIdx.size >= 2) {
            fullIdx.zipWithNext { a, b ->
                val gallons = sorted.subList(a + 1, b + 1).sumOf { it.gallons }
                MpgPoint(sorted[b].date, ratio(sorted[b].odometerMiles - sorted[a].odometerMiles, gallons))
            }
        } else {
            sorted.zipWithNext { prev, next ->
                MpgPoint(next.date, ratio(next.odometerMiles - prev.odometerMiles, prev.gallons))
            }
        }
        return points.filter { it.mpg > 0.0 }
    }

    private fun ratio(miles: Int, gallons: Double) = if (miles > 0 && gallons > 0) miles / gallons else 0.0

    private fun DayOfWeek.displayName() = getDisplayName(TextStyle.FULL, Locale.US)
}

@Suppress("unused")
private fun daysBetween(a: LocalDate, b: LocalDate) = ChronoUnit.DAYS.between(a, b)
