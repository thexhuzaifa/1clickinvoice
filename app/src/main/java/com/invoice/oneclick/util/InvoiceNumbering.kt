package com.invoice.oneclick.util

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object InvoiceNumbering {

    /**
     * Next invoice number for the business prefix, e.g. existing ["INV-0001", "INV-0007"] -> "INV-0008".
     * Numbers that use another prefix are ignored. Starts at 0001.
     */
    fun nextNumber(prefix: String, existingNumbers: List<String>): String {
        val cleanPrefix = prefix.ifBlank { "INV-" }
        val highest = existingNumbers
            .filter { it.startsWith(cleanPrefix, ignoreCase = true) }
            .mapNotNull { it.substring(cleanPrefix.length).trim().toIntOrNull() }
            .maxOrNull() ?: 0
        return cleanPrefix + (highest + 1).toString().padStart(4, '0')
    }
}

object InvoiceDates {
    private const val PATTERN = "dd/MM/yyyy"

    fun format(millis: Long): String = SimpleDateFormat(PATTERN, Locale.US).format(millis)

    /** Material DatePicker returns UTC midnight; format it in UTC so the chosen day never shifts. */
    fun formatPickerDate(utcMillis: Long): String =
        SimpleDateFormat(PATTERN, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(utcMillis)

    /** Parses "dd/MM/yyyy" to local start-of-day millis, or null when the text is not a valid date. */
    fun parse(text: String): Long? {
        return try {
            val parser = SimpleDateFormat(PATTERN, Locale.US).apply { isLenient = false }
            parser.parse(text.trim())?.time
        } catch (e: ParseException) {
            null
        }
    }

    /**
     * Due date for the "Today" / "7 days" / "Custom" chips, at the end of that day,
     * so an invoice due today is not shown as overdue until the day is over.
     */
    fun dueDate(option: String, issueMillis: Long, customText: String): Long? {
        val dayStart = when (option) {
            "Today" -> startOfDay(issueMillis)
            "7 days" -> startOfDay(issueMillis) + TimeUnit.DAYS.toMillis(7)
            "Custom" -> parse(customText)
            else -> null
        } ?: return null
        return endOfDay(dayStart)
    }

    /** Which chip matches a saved due date, used when an existing invoice is opened for editing. */
    fun dueOptionFor(issueMillis: Long, dueMillis: Long?): String {
        if (dueMillis == null) return "7 days"
        val issueDay = startOfDay(issueMillis)
        val dueDay = startOfDay(dueMillis)
        return when (dueDay) {
            issueDay -> "Today"
            issueDay + TimeUnit.DAYS.toMillis(7) -> "7 days"
            else -> "Custom"
        }
    }

    fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun endOfDay(dayStart: Long): Long = startOfDay(dayStart) + TimeUnit.DAYS.toMillis(1) - 1
}
