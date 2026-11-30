package com.lilarai.daybook.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

object AmountFormatter {
    private val df = DecimalFormat("#.##", DecimalFormatSymbols(Locale.US))

    fun format(amount: Double): String {
        if (amount.isNaN()) return "0"
        if (amount.isInfinite()) return if (amount > 0) "Infinity" else "-Infinity"

        val absolute = abs(amount)
        if (absolute < 0.005) return "0"

        val sign = if (amount < 0) "-" else ""

        return when {
            absolute < 1000.0 -> {
                if (absolute == absolute.toLong().toDouble()) {
                    "$sign${absolute.toLong()}"
                } else {
                    val formatted = df.format(absolute)
                    if (formatted == "0") "0" else "$sign$formatted"
                }
            }
            absolute < 100000.0 -> {
                val valueK = absolute / 1000.0
                val formatted = df.format(valueK)
                "$sign${formatted}K"
            }
            else -> {
                val valueL = absolute / 100000.0
                val formatted = df.format(valueL)
                "$sign${formatted}L"
            }
        }
    }

    fun formatCurrency(amount: Double): String {
        if (amount.isNaN()) return "Rs. 0.00"
        val absolute = abs(amount)
        if (absolute < 0.005) return "Rs. 0.00"
        val isNegative = amount < -0.005
        val symbols = DecimalFormatSymbols(Locale.US)
        val dfCurrency = DecimalFormat("#,##0.00", symbols)
        val formatted = dfCurrency.format(absolute)
        return if (isNegative) "Rs. -$formatted" else "Rs. $formatted"
    }

    fun formatDebitCredit(amount: Double, isCredit: Boolean): String {
        if (amount.isNaN()) return "0.00"
        val symbols = DecimalFormatSymbols(Locale.US)
        val dfCurrency = DecimalFormat("#,##0.00", symbols)
        val formatted = dfCurrency.format(abs(amount))
        return if (isCredit) "+Rs. $formatted" else "-Rs. $formatted"
    }

    fun formatDateTime(raw: String): String {
        if (raw.isBlank()) return ""
        val parsers = listOf(
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.US),
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US),
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US),
            SimpleDateFormat("yyyy-MM-dd", Locale.US),
            SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US),
            SimpleDateFormat("MMM d, yyyy", Locale.US)
        )
        for (parser in parsers) {
            try {
                val parsed = parser.parse(raw)
                if (parsed != null) {
                    return SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.US).format(parsed)
                }
            } catch (_: Exception) {}
        }
        return raw
    }
}
