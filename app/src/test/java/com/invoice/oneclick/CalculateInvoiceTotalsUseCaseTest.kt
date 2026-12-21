package com.invoice.oneclick

import com.invoice.oneclick.domain.model.InvoiceLineItem
import com.invoice.oneclick.domain.usecase.CalculateInvoiceTotalsUseCase
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculateInvoiceTotalsUseCaseTest {

    private val calculateTotals = CalculateInvoiceTotalsUseCase()

    @Test
    fun testInvoiceCalculationWithDiscountAndTaxDeduction() {
        val lineItems = listOf(
            InvoiceLineItem(name = "Logo design", unitPrice = 15000.0, qty = 1),
            InvoiceLineItem(name = "Tailoring - shirt", unitPrice = 1800.0, qty = 5)
        )
        // Subtotal = 15000 + 9000 = 24000.0
        // Discount 10% -> discountAmount = 2400.0
        // Base After Discount = 21600.0
        // Tax 5% -> taxAmount = 1080.0
        // Grand Total (Tax Deducted) = 21600.0 - 1080.0 = 20520.0

        val calculation = calculateTotals(
            lineItems = lineItems,
            discountPercent = 10.0,
            taxPercent = 5.0
        )

        assertEquals(24000.0, calculation.subtotal, 0.001)
        assertEquals(10.0, calculation.discountPercent, 0.001)
        assertEquals(2400.0, calculation.discountAmount, 0.001)
        assertEquals(5.0, calculation.taxPercent, 0.001)
        assertEquals(1080.0, calculation.taxAmount, 0.001)
        assertEquals(20520.0, calculation.grandTotal, 0.001)
    }
}
