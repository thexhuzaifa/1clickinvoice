package com.invoice.oneclick.domain.model

data class InvoiceCalculation(
    val subtotal: Double,
    val discountPercent: Double,
    val discountAmount: Double,
    val taxPercent: Double,
    val taxAmount: Double,
    val grandTotal: Double
)
