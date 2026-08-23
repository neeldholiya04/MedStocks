package com.example.medstocks.Utils

import java.util.Locale
import kotlin.math.abs

/** Rupee formatting plus the single definition of the standing discount. */
object Money {

    const val DISCOUNT_RATE = 0.10

    fun format(amount: Double): String =
        "₹" + String.format(Locale.getDefault(), "%,.2f", amount)

    /** Renders a deduction as "- ₹120.00". */
    fun formatDeduction(amount: Double): String =
        (if (amount > 0.0) "- " else "") + format(abs(amount))

    fun discountOn(subtotal: Double): Double = subtotal * DISCOUNT_RATE

    fun payableFor(subtotal: Double): Double = subtotal - discountOn(subtotal)

    /** Compact form for dense table cells: 1.2k, 45.5k, 3.1L. */
    fun compact(amount: Double): String = when {
        abs(amount) >= 10_000_00 -> String.format(Locale.getDefault(), "₹%.1fL", amount / 100_000)
        abs(amount) >= 1_000 -> String.format(Locale.getDefault(), "₹%.1fk", amount / 1_000)
        else -> format(amount)
    }
}
