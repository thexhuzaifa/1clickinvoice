package com.invoice.oneclick.domain.model

data class Payment(
    val id: Long = 0,
    val invoiceId: Long,
    val amount: Double,
    val paidAt: Long = System.currentTimeMillis(),
    val note: String = ""
)
