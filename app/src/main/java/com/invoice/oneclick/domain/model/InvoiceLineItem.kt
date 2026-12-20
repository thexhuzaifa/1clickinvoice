package com.invoice.oneclick.domain.model

data class InvoiceLineItem(
    val id: Long = 0,
    val invoiceId: Long = 0,
    val name: String = "",
    val unitPrice: Double = 0.0,
    val qty: Int = 1
) {
    val total: Double
        get() = unitPrice * qty
}
