package com.invoice.oneclick

import com.invoice.oneclick.domain.model.BusinessProfile
import com.invoice.oneclick.domain.model.Invoice
import com.invoice.oneclick.ui.screens.plainAmount
import com.invoice.oneclick.util.InvoiceNotificationWorker
import com.invoice.oneclick.util.InvoiceStatus
import com.invoice.oneclick.util.PaymentStatus
import com.invoice.oneclick.util.WhatsAppShare
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentsAndWhatsAppTest {

    private val now = 1_800_000_000_000L
    private val day = 24L * 60 * 60 * 1000

    // ---------- Partial payments ----------

    @Test
    fun partlyPaidInvoiceShowsBalance() {
        val inv = Invoice(grandTotal = 1000.0, amountPaid = 400.0, status = "PARTIAL", dueDate = now + day)
        assertEquals(600.0, inv.balanceDue, 1e-9)
        assertEquals(InvoiceStatus.PARTIAL, inv.getComputedStatus(now))
        assertTrue(inv.hasBalanceDue(now))
    }

    @Test
    fun fullyPaidInvoiceIsPaidEvenIfStatusLags() {
        val inv = Invoice(grandTotal = 1000.0, amountPaid = 1000.0, status = "UNPAID")
        assertEquals(0.0, inv.balanceDue, 0.0)
        assertEquals(InvoiceStatus.PAID, inv.getComputedStatus(now))
        assertFalse(inv.hasBalanceDue(now))
    }

    @Test
    fun overdueWinsOverPartlyPaidButStillOwes() {
        val inv = Invoice(grandTotal = 1000.0, amountPaid = 400.0, status = "PARTIAL", dueDate = now - day)
        assertEquals(InvoiceStatus.OVERDUE, inv.getComputedStatus(now))
        assertTrue(inv.hasBalanceDue(now))
    }

    @Test
    fun legacyPaidInvoicesStayPaid() {
        assertEquals(InvoiceStatus.PAID, Invoice(grandTotal = 500.0, status = "PAID").getComputedStatus(now))
    }

    @Test
    fun storedStatusFollowsPayments() {
        assertEquals("UNPAID", PaymentStatus.statusFor("UNPAID", 1000.0, 0.0))
        assertEquals("PARTIAL", PaymentStatus.statusFor("UNPAID", 1000.0, 250.0))
        assertEquals("PAID", PaymentStatus.statusFor("PARTIAL", 1000.0, 1000.0))
        // Edited to a higher total after being paid: back to partly paid.
        assertEquals("PARTIAL", PaymentStatus.statusFor("PAID", 1200.0, 1000.0))
        assertEquals("DRAFT", PaymentStatus.statusFor("DRAFT", 1000.0, 0.0))
    }

    @Test
    fun remindersIncludePartlyPaidAndSkipPaid() {
        val invoices = listOf(
            Invoice(id = 1, grandTotal = 100.0, amountPaid = 100.0, status = "PAID"),
            Invoice(id = 2, grandTotal = 100.0, amountPaid = 40.0, status = "PARTIAL", dueDate = now + day)
        )
        assertEquals(listOf(2L), InvoiceNotificationWorker.filterReminders(invoices, now).map { it.id })
        val content = InvoiceNotificationWorker.buildContent(InvoiceNotificationWorker.filterReminders(invoices, now), now)
        assertTrue(content.title.contains("partly paid"))
    }

    @Test
    fun paymentAmountFieldIsPlain() {
        assertEquals("1500", plainAmount(1500.0))
        assertEquals("99.50", plainAmount(99.5))
    }

    // ---------- WhatsApp ----------

    @Test
    fun phoneNumbersBecomeInternational() {
        assertEquals("923001234567", WhatsAppShare.internationalNumber("+92 300 1234567", null))
        assertEquals("923001234567", WhatsAppShare.internationalNumber("0092-300-1234567", null))
        assertEquals("923001234567", WhatsAppShare.internationalNumber("0300 1234567", "+92 41 1234567"))
        assertEquals("447700900123", WhatsAppShare.internationalNumber("07700 900123", "+44 20 7946 0000"))
    }

    @Test
    fun unclearNumbersOpenTheChatPicker() {
        assertNull(WhatsAppShare.internationalNumber("0300 1234567", null))
        assertNull(WhatsAppShare.internationalNumber("3001234567", "+92 41 1234567"))
        assertNull(WhatsAppShare.internationalNumber("", null))
    }

    @Test
    fun messageMentionsBalanceForPartlyPaid() {
        val business = BusinessProfile(name = "Ali Traders", currencyCode = "Rs — PKR (Pakistani Rupee)")
        val inv = Invoice(number = "INV-0007", grandTotal = 10000.0, amountPaid = 4000.0)
        val msg = WhatsAppShare.message(inv, "Ahmed", business)
        assertTrue(msg.startsWith("Hi Ahmed, please find invoice INV-0007 from Ali Traders attached."))
        assertTrue(msg.contains("Balance due: Rs 6,000"))
    }
}
