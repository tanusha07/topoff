package com.tanusha.topoff.data.smartcar

import com.tanusha.topoff.data.smartcar.FillUpDetector.Judgement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FillUpDetectorTest {

    @Test fun noBaselineYet_isFirstReading() =
        assertEquals(Judgement.FirstReading, FillUpDetector.judge(-1f, 40f))

    @Test fun smallRise_isNoChange() =
        assertEquals(Judgement.NoChange, FillUpDetector.judge(40f, 54.9f))

    @Test fun exactlyThreshold_isJump() =
        assertEquals(Judgement.Jump, FillUpDetector.judge(40f, 55f))

    @Test fun fuelDroppingWhileDriving_isNoChange() =
        assertEquals(Judgement.NoChange, FillUpDetector.judge(60f, 20f))

    @Test fun missingFuel_isNoReading_evenWithBaseline() =
        assertEquals(Judgement.NoReading, FillUpDetector.judge(10f, null))

    @Test fun missingFuel_isNoReading_evenWithoutBaseline() =
        assertEquals(Judgement.NoReading, FillUpDetector.judge(-1f, null))

    @Test fun nanFuel_isNoReading() =
        assertEquals(Judgement.NoReading, FillUpDetector.judge(10f, Float.NaN))

    @Test fun gallonsAreJumpTimesTank_roundedToTenth() {
        val f = FillUpDetector.buildFillUp(20f, 80f, 15f, "Shell", 1000, LocalDate.of(2026, 1, 5))
        assertEquals(9.0, f.gallons, 0.0001)
        assertEquals("Shell", f.station)
        assertEquals(1000, f.odometerMiles)
        assertEquals(LocalDate.of(2026, 1, 5), f.date)
    }

    @Test fun autoDetectedFillUp_needsPrice() {
        val f = FillUpDetector.buildFillUp(20f, 80f, 15f, "Shell", 1000)
        assertTrue(f.needsPrice)
    }

    @Test fun fullTankFlag_atNinetyPercent() {
        assertTrue(FillUpDetector.buildFillUp(20f, 90f, 15f, "A", 1).isFullTank)
        assertFalse(FillUpDetector.buildFillUp(20f, 89f, 15f, "A", 1).isFullTank)
    }
}
