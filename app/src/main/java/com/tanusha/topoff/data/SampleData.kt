package com.tanusha.topoff.data

import com.tanusha.topoff.model.FillUp
import java.time.LocalDate

/** Fake fill-ups so the screen has something to show before the database exists. */
object SampleData {
    private val today: LocalDate = LocalDate.now()

    val fillUps: List<FillUp> = listOf(
        FillUp(1, today.minusDays(42), "Wawa",        11.2, 3.09, 48_120),
        FillUp(2, today.minusDays(35), "Costco",      12.8, 2.89, 48_455),
        FillUp(3, today.minusDays(27), "Shell",       10.9, 3.19, 48_790),
        FillUp(4, today.minusDays(19), "Costco",      13.1, 2.85, 49_150),
        FillUp(5, today.minusDays(10), "Wawa",        11.6, 3.05, 49_470),
        FillUp(6, today.minusDays(2),  "RaceTrac",    12.0, 2.99, 49_810),
    )
}
