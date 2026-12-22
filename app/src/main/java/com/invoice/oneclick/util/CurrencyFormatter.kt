package com.invoice.oneclick.util

import java.text.DecimalFormat

object CurrencyFormatter {

    /**
     * Extracts symbol from raw currency choice (Top 10 currencies).
     */
    fun extractSymbol(rawCurrency: String): String {
        val trimmed = rawCurrency.trim()
        return when {
            trimmed.startsWith("$") -> "$"
            trimmed.startsWith("€") -> "€"
            trimmed.startsWith("£") -> "£"
            trimmed.startsWith("Rs", ignoreCase = true) -> "Rs"
            trimmed.startsWith("₹") -> "₹"
            trimmed.startsWith("C$") -> "C$"
            trimmed.startsWith("A$") -> "A$"
            trimmed.startsWith("¥") -> "¥"
            trimmed.startsWith("د.إ") -> "د.إ"
            trimmed.startsWith("ر.س") -> "ر.س"
            trimmed.contains("USD", ignoreCase = true) -> "$"
            trimmed.contains("EUR", ignoreCase = true) -> "€"
            trimmed.contains("GBP", ignoreCase = true) -> "£"
            trimmed.contains("PKR", ignoreCase = true) -> "Rs"
            trimmed.contains("INR", ignoreCase = true) -> "₹"
            trimmed.contains("CAD", ignoreCase = true) -> "C$"
            trimmed.contains("AUD", ignoreCase = true) -> "A$"
            trimmed.contains("JPY", ignoreCase = true) -> "¥"
            trimmed.contains("AED", ignoreCase = true) -> "د.إ"
            trimmed.contains("SAR", ignoreCase = true) -> "ر.س"
            else -> "$"
        }
    }

    /**
     * Formats amount with active currency symbol and proper digit grouping, keeping cents when needed.
     */
    fun format(amount: Double, rawCurrency: String = "$"): String {
        val symbol = extractSymbol(rawCurrency)
        val formattedNumber = if (symbol.equals("Rs", ignoreCase = true) || symbol.equals("₹", ignoreCase = true)) {
            formatSouthAsianWithCents(amount)
        } else {
            val pattern = if (amount % 1.0 != 0.0) "#,##0.00" else "#,##0"
            val formatter = DecimalFormat(pattern)
            formatter.format(amount)
        }
        return "$symbol $formattedNumber"
    }

    fun formatNumber(value: Double, symbol: String): String {
        return if (symbol.equals("Rs", ignoreCase = true) || symbol.equals("₹", ignoreCase = true)) {
            formatSouthAsianWithCents(value)
        } else {
            val pattern = if (value % 1.0 != 0.0) "#,##0.00" else "#,##0"
            val formatter = DecimalFormat(pattern)
            formatter.format(value)
        }
    }

    fun formatPercent(percent: Double): String {
        return if (percent % 1.0 == 0.0) percent.toInt().toString() else percent.toString()
    }

    private fun formatSouthAsianWithCents(n: Double): String {
        val longPart = n.toLong()
        val decimalPart = kotlin.math.round((n - longPart) * 100).toLong()
        val formattedInt = formatSouthAsian(longPart)
        return if (decimalPart > 0) {
            val decStr = if (decimalPart < 10) "0$decimalPart" else decimalPart.toString()
            "$formattedInt.$decStr"
        } else {
            formattedInt
        }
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
