package com.invoice.oneclick.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object CurrencyFormatter {

    /**
     * Extracts symbol from raw currency choice (e.g. "$ — USD" -> "$", "Rs — PKR" -> "Rs", "€ — EUR" -> "€", "£ — GBP" -> "£").
     */
    fun extractSymbol(rawCurrency: String): String {
        val trimmed = rawCurrency.trim()
        return when {
            trimmed.startsWith("$") -> "$"
            trimmed.startsWith("Rs", ignoreCase = true) -> "Rs"
            trimmed.startsWith("€") -> "€"
            trimmed.startsWith("£") -> "£"
            trimmed.contains("PKR", ignoreCase = true) -> "Rs"
            trimmed.contains("EUR", ignoreCase = true) -> "€"
            trimmed.contains("GBP", ignoreCase = true) -> "£"
            trimmed.contains("USD", ignoreCase = true) -> "$"
            trimmed.isNotEmpty() -> trimmed.take(3)
            else -> "$"
        }
    }

    /**
     * Formats amount with active currency symbol and proper digit grouping.
     * Whole amounts show no decimals ("$ 1,200"); amounts with cents keep two ("$ 99.50").
     */
    fun format(amount: Double, rawCurrency: String = "$"): String {
        val symbol = extractSymbol(rawCurrency)
        return "$symbol ${formatNumber(amount, symbol)}"
    }

    /**
     * Number part only, grouped for the given symbol (South Asian grouping for Rs).
     */
    fun formatNumber(amount: Double, symbol: String = "$"): String {
        val negative = amount < 0
        val cents = Math.round(Math.abs(amount) * 100.0)
        val whole = cents / 100
        val fraction = (cents % 100).toInt()
        val grouped = if (symbol.equals("Rs", ignoreCase = true)) {
            formatSouthAsian(whole)
        } else {
            DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US)).format(whole)
        }
        val withFraction = if (fraction == 0) grouped else grouped + "." + fraction.toString().padStart(2, '0')
        return if (negative) "-$withFraction" else withFraction
    }

    /**
     * Percent without needless decimals: 10.0 -> "10", 7.5 -> "7.5", 12.25 -> "12.25".
     */
    fun formatPercent(value: Double): String {
        val rounded = Math.round(value * 100.0) / 100.0
        return if (rounded == Math.floor(rounded)) rounded.toLong().toString()
        else rounded.toString().trimEnd('0').trimEnd('.')
    }

    private fun formatSouthAsian(n: Long): String {
        val s = n.toString()
        if (s.length <= 3) return s
        val lastThree = s.substring(s.length - 3)
        var remaining = s.substring(0, s.length - 3)
        val sb = StringBuilder()
        while (remaining.length > 2) {
            sb.insert(0, "," + remaining.substring(remaining.length - 2))
            remaining = remaining.substring(0, remaining.length - 2)
        }
        return remaining + sb.toString() + "," + lastThree
    }
}
