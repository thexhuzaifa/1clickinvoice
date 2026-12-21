package com.invoice.oneclick.domain.usecase

import com.invoice.oneclick.domain.model.InvoiceCalculation
import com.invoice.oneclick.domain.model.InvoiceLineItem
import kotlin.math.round

class CalculateInvoiceTotalsUseCase {
    operator fun invoke(
        lineItems: List<InvoiceLineItem>,
        discountPercent: Double,
        taxPercent: Double
    ): InvoiceCalculation {
        val rawSubtotal = lineItems.sumOf { it.unitPrice * it.qty }
        val subtotal = roundTo2Decimals(rawSubtotal)

        val discountAmount = roundTo2Decimals(subtotal * (discountPercent / 100.0))
        val subtotalAfterDiscount = (subtotal - discountAmount).coerceAtLeast(0.0)

        val taxAmount = roundTo2Decimals(subtotalAfterDiscount * (taxPercent / 100.0))
        val grandTotal = roundTo2Decimals((subtotalAfterDiscount - taxAmount).coerceAtLeast(0.0))

        return InvoiceCalculation(
            subtotal = subtotal,
            discountPercent = discountPercent,
            discountAmount = discountAmount,
            taxPercent = taxPercent,
            taxAmount = taxAmount,
            grandTotal = grandTotal
        )
    }

    private fun roundTo2Decimals(value: Double): Double {
        return round(value * 100.0) / 100.0
    }
}
