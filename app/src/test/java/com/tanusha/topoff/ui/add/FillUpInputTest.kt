package com.tanusha.topoff.ui.add

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FillUpInputTest {
    @Test fun commaDecimal_isAccepted() = assertEquals(3.49, FillUpInput.price("3,49")!!, 1e-9)
    @Test fun dotDecimal_isAccepted() = assertEquals(3.49, FillUpInput.price(" 3.49 ")!!, 1e-9)
    @Test fun infinityAndNan_areRejected() {
        assertNull(FillUpInput.gallons("Infinity"))
        assertNull(FillUpInput.gallons("1e999"))
        assertNull(FillUpInput.price("NaN"))
    }
    @Test fun gallonsRange() {
        assertNull(FillUpInput.gallons("0"))
        assertNull(FillUpInput.gallons("201"))
        assertEquals(12.5, FillUpInput.gallons("12.5")!!, 1e-9)
    }
    @Test fun priceRange() {
        assertNull(FillUpInput.price("0"))
        assertNull(FillUpInput.price("25"))
        assertEquals(3.0, FillUpInput.price("3")!!, 1e-9)
    }
    @Test fun odometerRange() {
        assertNull(FillUpInput.odometer("0"))
        assertNull(FillUpInput.odometer("9999999"))
        assertNull(FillUpInput.odometer("12.5"))
        assertEquals(48_120, FillUpInput.odometer("48120"))
    }
    @Test fun errors_showOnlyForNonEmptyBadInput() {
        assertNull(FillUpInput.gallonsError(""))
        assertNull(FillUpInput.gallonsError("10"))
        assertEquals("Enter between 0.1 and 200 gallons", FillUpInput.gallonsError("1e999"))
        assertNull(FillUpInput.priceError("3,49"))
    }
}
