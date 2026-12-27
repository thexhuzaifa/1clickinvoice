package com.invoice.oneclick.util

object PaymentStatus {
    /** Stored status after a change of payments or total. Drafts stay drafts. */
    fun statusFor(current: String, grandTotal: Double, paid: Double): String = when {
        current.equals("DRAFT", ignoreCase = true) -> "DRAFT"
        paid > 0.0 && paid >= grandTotal - 0.005 -> "PAID"
        paid > 0.0 -> "PARTIAL"
        else -> "UNPAID"
    }
}
