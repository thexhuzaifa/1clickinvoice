package com.invoice.oneclick

import com.invoice.oneclick.domain.model.Invoice
import com.invoice.oneclick.ui.navigation.NavRoutes
import com.invoice.oneclick.ui.screens.sanitizeTax
import com.invoice.oneclick.util.InvoiceNotificationWorker
import com.invoice.oneclick.util.NotificationDeepLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationTest {

    private val now = 1_800_000_000_000L
    private val day = 24L * 60 * 60 * 1000

    // ---------- Deep links ----------

    @Test
    fun parsesReminderAndInvoiceLinks() {
        assertEquals(NotificationDeepLink.Reminders, NotificationDeepLink.parse("reminders", -1))
        assertEquals(NotificationDeepLink.InvoiceDetails(42), NotificationDeepLink.parse("invoice", 42))
    }

    @Test
    fun invoiceLinkWithoutIdFallsBackToReminders() {
        assertEquals(NotificationDeepLink.Reminders, NotificationDeepLink.parse("invoice", -1))
    }

    @Test
    fun normalLaunchHasNoLink() {
        assertNull(NotificationDeepLink.parse(null, -1))
        assertNull(NotificationDeepLink.parse("something_else", 5))
    }

    @Test
    fun linksMapToAppRoutes() {
        assertEquals(NavRoutes.Notifications.route, NotificationDeepLink.Reminders.toRoute())
        assertEquals("invoice_details/7", NotificationDeepLink.InvoiceDetails(7).toRoute())
    }

    // ---------- Reminder content ----------

    @Test
    fun remindersSkipPaidAndDraftAndPutOverdueFirst() {
        val invoices = listOf(
            Invoice(id = 1, number = "INV-1", status = "PAID", dueDate = now - day),
            Invoice(id = 2, number = "INV-2", status = "DRAFT", dueDate = now - day),
            Invoice(id = 3, number = "INV-3", status = "UNPAID", dueDate = now + day),
            Invoice(id = 4, number = "INV-4", status = "UNPAID", dueDate = now - day)
        )
        val pending = InvoiceNotificationWorker.filterReminders(invoices, now)
        assertEquals(listOf(4L, 3L), pending.map { it.id })
    }

    @Test
    fun singleInvoiceOpensThatInvoice() {
        val content = InvoiceNotificationWorker.buildContent(
            listOf(Invoice(id = 9, number = "INV-9", clientNames = "Ali", status = "UNPAID", dueDate = now - day)),
            now
        )
        assertEquals("Invoice INV-9 is overdue", content.title)
        assertEquals(NotificationDeepLink.InvoiceDetails(9), content.deepLink)
    }

    @Test
    fun severalInvoicesOpenTheReminderList() {
        val content = InvoiceNotificationWorker.buildContent(
            listOf(
                Invoice(id = 1, number = "INV-1", status = "UNPAID", dueDate = now - day),
                Invoice(id = 2, number = "INV-2", status = "UNPAID", dueDate = now + day)
            ),
            now
        )
        assertEquals("2 invoices need attention", content.title)
        assertEquals(NotificationDeepLink.Reminders, content.deepLink)
        assertEquals(2, content.lines.size)
        assertTrue(content.text.startsWith("1 overdue"))
    }

    // ---------- Setup screen tax field ----------

    @Test
    fun taxFieldAcceptsOnlyValidPercentages() {
        assertEquals("17.5", sanitizeTax("17.5"))
        assertEquals("", sanitizeTax(""))
        assertNull(sanitizeTax("1.2.3"))
        assertNull(sanitizeTax("12a"))
        assertNull(sanitizeTax("150"))
    }
}
