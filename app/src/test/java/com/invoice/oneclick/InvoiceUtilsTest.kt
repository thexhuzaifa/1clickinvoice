package com.invoice.oneclick

import com.invoice.oneclick.util.CurrencyFormatter
import com.invoice.oneclick.util.InvoiceDates
import com.invoice.oneclick.util.InvoiceNumbering
import com.invoice.oneclick.util.InvoiceTemplates
import com.invoice.oneclick.util.PdfPagination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InvoiceUtilsTest {

    // ---------- Templates ----------

    @Test
    fun tenTemplatesWithUniqueIdsAndLayouts() {
        assertEquals(10, InvoiceTemplates.all.size)
        assertEquals(10, InvoiceTemplates.all.map { it.id }.toSet().size)
        assertEquals(10, InvoiceTemplates.all.map { it.layout }.toSet().size)
        assertEquals(10, InvoiceTemplates.all.map { it.accent }.toSet().size)
    }

    @Test
    fun templateLookupHandlesLegacyAndUnknownIds() {
        assertEquals("executive", InvoiceTemplates.byId("navy").id)
        assertEquals("executive", InvoiceTemplates.byId("Executive").id)
        assertEquals("modern", InvoiceTemplates.byId("does-not-exist").id)
        assertEquals("modern", InvoiceTemplates.byId(null).id)
        assertTrue(InvoiceTemplates.isValid("charcoal"))
    }

    // ---------- Money ----------

    @Test
    fun moneyKeepsCentsOnlyWhenNeeded() {
        assertEquals("$ 1,200", CurrencyFormatter.format(1200.0, "$ — USD"))
        assertEquals("$ 99.50", CurrencyFormatter.format(99.5, "$ — USD"))
        assertEquals("$ 0.05", CurrencyFormatter.format(0.05, "$"))
        assertEquals("€ 1,234,567.89", CurrencyFormatter.format(1234567.891, "€ — EUR"))
    }

    @Test
    fun rupeesUseSouthAsianGrouping() {
        assertEquals("Rs 12,34,567", CurrencyFormatter.format(1234567.0, "Rs — PKR"))
        assertEquals("Rs 1,00,000.25", CurrencyFormatter.format(100000.25, "Rs — PKR"))
    }

    @Test
    fun percentFormatting() {
        assertEquals("10", CurrencyFormatter.formatPercent(10.0))
        assertEquals("7.5", CurrencyFormatter.formatPercent(7.5))
        assertEquals("12.25", CurrencyFormatter.formatPercent(12.25))
    }

    // ---------- Invoice numbers ----------

    @Test
    fun nextInvoiceNumberFollowsHighestForPrefix() {
        assertEquals("INV-0001", InvoiceNumbering.nextNumber("INV-", emptyList()))
        assertEquals("INV-0008", InvoiceNumbering.nextNumber("INV-", listOf("INV-0001", "INV-0007", "BILL-0099", "INV-abc")))
        assertEquals("BILL-0100", InvoiceNumbering.nextNumber("BILL-", listOf("BILL-0099")))
        assertEquals("INV-0001", InvoiceNumbering.nextNumber("", emptyList()))
    }

    // ---------- Dates ----------

    @Test
    fun dueDateOptions() {
        val issue = InvoiceDates.parse("10/03/2026")!!
        val today = InvoiceDates.dueDate("Today", issue, "")!!
        val week = InvoiceDates.dueDate("7 days", issue, "")!!
        val custom = InvoiceDates.dueDate("Custom", issue, "25/03/2026")!!
        assertEquals("10/03/2026", InvoiceDates.format(today))
        assertEquals("17/03/2026", InvoiceDates.format(week))
        assertEquals("25/03/2026", InvoiceDates.format(custom))
        assertTrue("due today ends at the end of the day", today > issue)
        assertNull(InvoiceDates.dueDate("Custom", issue, "not a date"))
    }

    @Test
    fun dueOptionRoundTrip() {
        val issue = InvoiceDates.parse("10/03/2026")!!
        assertEquals("Today", InvoiceDates.dueOptionFor(issue, InvoiceDates.dueDate("Today", issue, "")))
        assertEquals("7 days", InvoiceDates.dueOptionFor(issue, InvoiceDates.dueDate("7 days", issue, "")))
        assertEquals("Custom", InvoiceDates.dueOptionFor(issue, InvoiceDates.dueDate("Custom", issue, "01/04/2026")))
    }

    @Test
    fun invalidDateIsRejected() {
        assertNull(InvoiceDates.parse("31/02/2026"))
        assertNotNull(InvoiceDates.parse("28/02/2026"))
        assertEquals("05/01/2026", InvoiceDates.formatPickerDate(1767571200000L)) // 2026-01-05T00:00Z
    }

    // ---------- PDF pagination ----------

    @Test
    fun smallInvoiceFitsOnePage() {
        assertEquals(listOf(5), PdfPagination.split(5, firstPageRows = 20, otherPageRows = 30, summaryRows = 8))
        assertEquals(listOf(0), PdfPagination.split(0, 20, 30, 8))
    }

    @Test
    fun longInvoiceContinuesAndKeepsAllItems() {
        val pages = PdfPagination.split(70, firstPageRows = 20, otherPageRows = 30, summaryRows = 8)
        assertEquals(70, pages.sum())
        assertEquals(listOf(20, 30, 20), pages)
    }

    @Test
    fun summaryMovesToNewPageWhenNoRoom() {
        // 18 items fit page 1 but leave no room for the totals block
        assertEquals(listOf(18, 0), PdfPagination.split(18, firstPageRows = 20, otherPageRows = 30, summaryRows = 8))
        assertEquals(listOf(12), PdfPagination.split(12, 20, 30, 8))
    }
}
