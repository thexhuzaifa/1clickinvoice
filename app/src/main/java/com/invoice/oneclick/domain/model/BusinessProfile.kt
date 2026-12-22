package com.invoice.oneclick.domain.model

data class BusinessProfile(
    val id: Int = 1,
    val name: String = "",
    val logoUri: String? = null,
    val phone: String = "",
    val address: String = "",
    val email: String = "",
    val taxId: String = "",
    val currencyCode: String = "$ — USD",
    val defaultTaxPercent: Double = 0.0,
    val defaultNotes: String = "Payment due within 7 days.",
    val paymentDetails: String = "",
    val invoicePrefix: String = "INV-",
    val nextInvoiceNumber: Int = 1,
    val dateFormat: String = "DD/MM/YYYY"
)
