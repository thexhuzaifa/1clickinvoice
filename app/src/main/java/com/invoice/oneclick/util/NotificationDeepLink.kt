package com.invoice.oneclick.util

import android.content.Intent
import com.invoice.oneclick.ui.navigation.NavRoutes

/**
 * Where a tapped notification should take the user.
 * The notification puts these values in the intent extras; MainActivity reads them back.
 */
sealed class NotificationDeepLink {
    /** The list of unpaid / overdue invoice reminders. */
    data object Reminders : NotificationDeepLink()

    /** One specific invoice. */
    data class InvoiceDetails(val invoiceId: Long) : NotificationDeepLink()

    fun toRoute(): String = when (this) {
        Reminders -> NavRoutes.Notifications.route
        is InvoiceDetails -> NavRoutes.InvoiceDetails.createRoute(invoiceId.toString())
    }

    fun writeTo(intent: Intent): Intent = intent.apply {
        when (this@NotificationDeepLink) {
            Reminders -> putExtra(EXTRA_OPEN_SCREEN, SCREEN_REMINDERS)
            is InvoiceDetails -> {
                putExtra(EXTRA_OPEN_SCREEN, SCREEN_INVOICE)
                putExtra(EXTRA_INVOICE_ID, invoiceId)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_SCREEN = "com.invoice.oneclick.extra.OPEN_SCREEN"
        const val EXTRA_INVOICE_ID = "com.invoice.oneclick.extra.INVOICE_ID"
        const val SCREEN_REMINDERS = "reminders"
        const val SCREEN_INVOICE = "invoice"

        /** Reads the link from an intent, or null when the app was opened normally. */
        fun from(intent: Intent?): NotificationDeepLink? {
            if (intent == null) return null
            // Opening the app from Recents replays the old intent; don't jump to the old screen again.
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
            return parse(
                screen = intent.getStringExtra(EXTRA_OPEN_SCREEN),
                invoiceId = intent.getLongExtra(EXTRA_INVOICE_ID, -1L)
            )
        }

        /** Pure parsing, kept separate so it can be unit tested. */
        fun parse(screen: String?, invoiceId: Long): NotificationDeepLink? = when (screen) {
            SCREEN_REMINDERS -> Reminders
            SCREEN_INVOICE -> if (invoiceId > 0) InvoiceDetails(invoiceId) else Reminders
            else -> null
        }
    }
}
