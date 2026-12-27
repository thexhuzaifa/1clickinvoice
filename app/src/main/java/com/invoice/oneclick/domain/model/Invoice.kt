package com.invoice.oneclick.domain.model

import com.invoice.oneclick.util.InvoiceStatus
import java.util.concurrent.TimeUnit

data class Invoice(
    val id: Long = 0,
    val number: String = "",
    val clientId: Long = 0,
    val clientNames: String = "",
    val issueDate: Long = System.currentTimeMillis(),
    val dueDate: Long? = null,
    val status: String = "UNPAID",
    val discountPercent: Double = 0.0,
    val taxPercent: Double = 0.0,
    val notes: String = "",
    val grandTotal: Double = 0.0,
    val templateId: String = "modern",
    val createdAt: Long = System.currentTimeMillis(),
    val paidAt: Long? = null,
    val amountPaid: Double = 0.0
) {
    /** What the client still owes. Never below zero. */
    val balanceDue: Double
        get() = (grandTotal - amountPaid).coerceAtLeast(0.0).let { if (it < 0.005) 0.0 else it }

    fun getComputedStatus(currentTime: Long = System.currentTimeMillis()): InvoiceStatus {
        if (status.equals("DRAFT", ignoreCase = true)) return InvoiceStatus.DRAFT
        // Older data: marked paid before payments were recorded.
        if (status.equals("PAID", ignoreCase = true) && amountPaid <= 0.0) return InvoiceStatus.PAID
        if (amountPaid > 0.0 && balanceDue == 0.0) return InvoiceStatus.PAID
        if (dueDate != null && dueDate < currentTime) {
            return InvoiceStatus.OVERDUE
        }
        if (amountPaid > 0.0) return InvoiceStatus.PARTIAL
        return InvoiceStatus.UNPAID
    }

    /** True while money is still owed on a sent (non-draft) invoice. */
    fun hasBalanceDue(currentTime: Long = System.currentTimeMillis()): Boolean =
        when (getComputedStatus(currentTime)) {
            InvoiceStatus.UNPAID, InvoiceStatus.OVERDUE, InvoiceStatus.PARTIAL -> true
            else -> false
        }

    fun getDaysOverdue(currentTime: Long = System.currentTimeMillis()): Long {
        if (dueDate == null || dueDate >= currentTime) return 0L
        val diffMillis = currentTime - dueDate
        return TimeUnit.MILLISECONDS.toDays(diffMillis).coerceAtLeast(1L)
    }
}
