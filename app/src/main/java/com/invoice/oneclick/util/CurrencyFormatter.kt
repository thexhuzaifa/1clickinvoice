package com.invoice.oneclick.util

import java.text.DecimalFormat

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
     */
    fun format(amount: Double, rawCurrency: String = "$"): String {
        val symbol = extractSymbol(rawCurrency)
        val longVal = amount.toLong()
        val formattedNumber = if (symbol.equals("Rs", ignoreCase = true)) {
            formatSouthAsian(longVal)
        } else {
            val formatter = DecimalFormat("#,##0")
            formatter.format(longVal)
        }
        return "$symbol $formattedNumber"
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
