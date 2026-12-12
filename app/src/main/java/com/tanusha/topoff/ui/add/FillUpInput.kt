package com.tanusha.topoff.ui.add

/**
 * Checks what the user types into the Add form and the price dialog.
 * Plain functions (no Android), so they are easy to test.
 */
object FillUpInput {
    const val MIN_GALLONS = 0.1
    const val MAX_GALLONS = 200.0
    const val MIN_PRICE = 0.1
    const val MAX_PRICE = 20.0
    const val MAX_ODOMETER = 1_500_000

    /** "3,49" (comma keyboards) works like "3.49". Infinity and NaN are rejected. */
    fun parseDecimal(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    fun gallons(text: String): Double? = parseDecimal(text)?.takeIf { it in MIN_GALLONS..MAX_GALLONS }
    fun price(text: String): Double? = parseDecimal(text)?.takeIf { it in MIN_PRICE..MAX_PRICE }
    fun odometer(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..MAX_ODOMETER }

    // Error messages: null while the field is empty or fine.
    fun gallonsError(text: String): String? =
        if (text.isBlank() || gallons(text) != null) null else "Enter between 0.1 and 200 gallons"

    fun priceError(text: String): String? =
        if (text.isBlank() || price(text) != null) null else "Enter between $0.10 and $20 per gallon"

    fun odometerError(text: String): String? =
        if (text.isBlank() || odometer(text) != null) null else "Enter whole miles, up to 1,500,000"
}
