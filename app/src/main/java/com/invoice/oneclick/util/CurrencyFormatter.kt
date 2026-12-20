package com.invoice.oneclick.util

import java.text.DecimalFormat

object CurrencyFormatter {
    /**
     * Formats a double amount into currency string with prefix and custom digit grouping.
     * Handles South Asian / PKR locale style (1,26,300) when currency prefix is "Rs" or PKR format.
     */
    fun format(amount: Double, prefix: String = "Rs"): String {
        val longVal = amount.toLong()
        val formattedNumber = if (prefix.equals("Rs", ignoreCase = true) || prefix.contains("PKR", ignoreCase = true)) {
            formatSouthAsian(longVal)
        } else {
            val formatter = DecimalFormat("#,##0")
            formatter.format(longVal)
        }
        return "$prefix $formattedNumber"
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
