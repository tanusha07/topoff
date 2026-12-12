package com.tanusha.topoff.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class InsightsCalculatorTest {

    private val today = LocalDate.now()

    private fun fill(
        id: Long, daysAgo: Long, gallons: Double, price: Double, odo: Int,
        station: String = "Shell", full: Boolean = true
    ) = FillUp(id, today.minusDays(daysAgo), station, gallons, price, odo, full)

    @Test fun noFillUps_givesZerosAndFullChartRanges() {
        val i = InsightsCalculator.from(emptyList())
        assertEquals(0.0, i.milesPerGallon, 0.0)
        assertEquals(0.0, i.costPerMile, 0.0)
        assertEquals(0, i.totalMiles)
        assertNull(i.cheapestStation)
        assertEquals(8, i.weeklySpend.size)
        assertEquals(6, i.monthlySpend.size)
        assertTrue(i.mpgTrend.isEmpty())
    }

    @Test fun oneFillUp_hasNoMpgButCountsSpend() {
        val i = InsightsCalculator.from(listOf(fill(1, 1, 10.0, 3.0, 1000)))
        assertEquals(0.0, i.milesPerGallon, 0.0)
        assertEquals(30.0, i.totalSpent, 1e-9)
        assertTrue(i.mpgTrend.isEmpty())
    }

    @Test fun twoFullTanks_mpgUsesGallonsOfTheSecondFill() {
        // Drove 300 miles, then 10 gal refilled the tank -> 30 mpg.
        val i = InsightsCalculator.from(listOf(
            fill(1, 10, 12.0, 3.0, 1000),
            fill(2, 1, 10.0, 3.0, 1300)
        ))
        assertEquals(30.0, i.milesPerGallon, 1e-9)
        assertEquals(0.1, i.costPerMile, 1e-9)       // $30 over 300 miles
        assertEquals(300, i.totalMiles)
        assertEquals(1, i.mpgTrend.size)
        assertEquals(30.0, i.mpgTrend[0].mpg, 1e-9)
    }

    @Test fun partialFillInTheMiddle_isAddedToTheSpanNotTreatedAsATank() {
        // Full at 1000, partial 4 gal at 1100, full 6 gal at 1300: 10 gal burned over 300 miles.
        val i = InsightsCalculator.from(listOf(
            fill(1, 20, 12.0, 3.0, 1000),
            fill(2, 10, 4.0, 3.0, 1100, full = false),
            fill(3, 1, 6.0, 3.0, 1300)
        ))
        assertEquals(30.0, i.milesPerGallon, 1e-9)
        assertEquals(1, i.mpgTrend.size)                 // one full-to-full point, not two
        assertEquals(30.0, i.mpgTrend[0].mpg, 1e-9)
    }

    @Test fun fewerThanTwoFullTanks_fallsBackToWholeRange() {
        val i = InsightsCalculator.from(listOf(
            fill(1, 10, 5.0, 3.0, 1000, full = false),
            fill(2, 1, 5.0, 3.0, 1100, full = false)
        ))
        assertEquals(20.0, i.milesPerGallon, 1e-9)       // 100 miles / 5 gal (all but the last)
    }

    @Test fun sameOdometerTwice_doesNotDivideByZero() {
        val i = InsightsCalculator.from(listOf(
            fill(1, 10, 10.0, 3.0, 1000),
            fill(2, 1, 10.0, 3.0, 1000)
        ))
        assertEquals(0.0, i.costPerMile, 0.0)
        assertEquals(0.0, i.milesPerGallon, 0.0)
        assertTrue(i.mpgTrend.isEmpty())                 // no zero-MPG points
    }

    @Test fun zeroGallonFillUp_isSkippedInTrend() {
        val i = InsightsCalculator.from(listOf(
            fill(1, 20, 0.0, 3.0, 1000),
            fill(2, 10, 10.0, 3.0, 1300)
        ))
        assertTrue(i.mpgTrend.none { it.mpg == 0.0 })
    }

    @Test fun unpricedFillUp_countsAsZeroDollars_andIsNotCheapest() {
        val i = InsightsCalculator.from(listOf(
            fill(1, 10, 10.0, 0.0, 1000, station = "Auto"),
            fill(2, 1, 10.0, 3.0, 1300, station = "Wawa")
        ))
        assertEquals(30.0, i.totalSpent, 1e-9)
        assertEquals("Wawa", i.cheapestStation)
    }

    @Test fun cheapestStationAndDay_useAveragePrice() {
        val i = InsightsCalculator.from(listOf(
            fill(1, 30, 10.0, 3.50, 1000, station = "Shell"),
            fill(2, 20, 10.0, 2.50, 1300, station = "Costco"),
            fill(3, 10, 10.0, 3.00, 1600, station = "Shell")
        ))
        assertEquals("Costco", i.cheapestStation)
        assertEquals(2.50, i.cheapestStationPrice!!, 1e-9)
    }

    @Test fun spendBuckets_includeTodaysFillUp() {
        val i = InsightsCalculator.from(listOf(
            fill(1, 0, 10.0, 3.0, 1000),
            fill(2, 0, 5.0, 2.0, 1100)
        ))
        assertEquals(40.0, i.weeklySpend.last().amount, 1e-9)
        assertEquals(40.0, i.monthlySpend.last().amount, 1e-9)
        assertEquals(40.0, i.spentThisMonth, 1e-9)
    }

    @Test fun oldFillUps_fallOutOfTheWeeklyChartButStayInTotals() {
        val i = InsightsCalculator.from(listOf(
            fill(1, 200, 10.0, 3.0, 1000),
            fill(2, 0, 10.0, 3.0, 1300)
        ))
        assertEquals(30.0, i.weeklySpend.sumOf { it.amount }, 1e-9)
        assertEquals(60.0, i.totalSpent, 1e-9)
    }
}
