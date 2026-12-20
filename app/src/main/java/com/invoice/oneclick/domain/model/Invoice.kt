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
    val paidAt: Long? = null
) {
    fun getComputedStatus(currentTime: Long = System.currentTimeMillis()): InvoiceStatus {
        if (status.equals("PAID", ignoreCase = true)) return InvoiceStatus.PAID
        if (status.equals("DRAFT", ignoreCase = true)) return InvoiceStatus.DRAFT
        if (dueDate != null && dueDate < currentTime) {
            return InvoiceStatus.OVERDUE
        }
        return InvoiceStatus.UNPAID
    }

    fun getDaysOverdue(currentTime: Long = System.currentTimeMillis()): Long {
        if (dueDate == null || dueDate >= currentTime) return 0L
        val diffMillis = currentTime - dueDate
        return TimeUnit.MILLISECONDS.toDays(diffMillis).coerceAtLeast(1L)
    }
}
