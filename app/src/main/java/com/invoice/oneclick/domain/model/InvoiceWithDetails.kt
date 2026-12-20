package com.invoice.oneclick.domain.model

data class InvoiceWithDetails(
    val invoice: Invoice,
    val client: Client?,
    val lineItems: List<InvoiceLineItem>
)
