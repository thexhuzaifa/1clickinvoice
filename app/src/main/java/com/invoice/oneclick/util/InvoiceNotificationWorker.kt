package com.invoice.oneclick.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.invoice.oneclick.MainActivity
import com.invoice.oneclick.R
import com.invoice.oneclick.data.local.AppDatabase
import com.invoice.oneclick.domain.model.Invoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InvoiceNotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val db = AppDatabase.getDatabase(applicationContext)
            val pending = filterReminders(db.invoiceDao().getAllInvoicesDirect().map { it.toDomain() })

            if (pending.isNotEmpty()) {
                showNotification(applicationContext, pending)
            }
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure()
        }
    }

    private fun showNotification(context: Context, pending: List<Invoice>) {
        val manager = NotificationManagerCompat.from(context)
        // Permission denied or notifications switched off in system settings: nothing to show.
        if (!manager.areNotificationsEnabled()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_reminders),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_reminders_desc)
            }
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }

        val content = buildContent(pending)

        // Tapping opens the invoice itself when there is only one, otherwise the reminders list.
        val intent = content.deepLink.writeTo(
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        )
        val pendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setColor(BRAND_COLOR)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setNumber(pending.size)
            .setAutoCancel(true)

        if (content.lines.size > 1) {
            val style = NotificationCompat.InboxStyle().setBigContentTitle(content.title)
            content.lines.forEach { style.addLine(it) }
            if (pending.size > content.lines.size) {
                style.setSummaryText("+${pending.size - content.lines.size} more")
            }
            builder.setStyle(style)
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(content.text))
        }

        try {
            manager.notify(NOTIFICATION_ID, builder.build())
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    data class ReminderContent(
        val title: String,
        val text: String,
        val lines: List<String>,
        val deepLink: NotificationDeepLink
    )

    companion object {
        const val CHANNEL_ID = "invoice_reminders_channel"
        private const val NOTIFICATION_ID = 1001
        private const val REQUEST_CODE = 1001
        private const val MAX_LINES = 5
        private const val BRAND_COLOR = 0xFFA00000.toInt()

        /** Same rule as the Notifications screen: money still owed (unpaid, partly paid, overdue), never paid or draft. */
        fun filterReminders(invoices: List<Invoice>, now: Long = System.currentTimeMillis()): List<Invoice> =
            invoices.filter { it.hasBalanceDue(now) }.sortedWith(
                // Overdue first, then the nearest due date.
                compareBy<Invoice> { if (it.getComputedStatus(now) == InvoiceStatus.OVERDUE) 0 else 1 }
                    .thenBy { it.dueDate ?: Long.MAX_VALUE }
            )

        fun buildContent(pending: List<Invoice>, now: Long = System.currentTimeMillis()): ReminderContent {
            if (pending.size == 1) {
                val invoice = pending.first()
                val number = invoice.number.ifBlank { "#${invoice.id}" }
                val overdue = invoice.getComputedStatus(now) == InvoiceStatus.OVERDUE
                val who = invoice.clientNames.takeIf { it.isNotBlank() }?.let { " for $it" } ?: ""
                return ReminderContent(
                    title = when {
                        overdue -> "Invoice $number is overdue"
                        invoice.amountPaid > 0.0 -> "Invoice $number is partly paid"
                        else -> "Invoice $number is unpaid"
                    },
                    text = "Tap to open the invoice$who.",
                    lines = emptyList(),
                    deepLink = NotificationDeepLink.InvoiceDetails(invoice.id)
                )
            }
            val overdueCount = pending.count { it.getComputedStatus(now) == InvoiceStatus.OVERDUE }
            val title = "${pending.size} invoices need attention"
            val text = if (overdueCount > 0) {
                "$overdueCount overdue, ${pending.size - overdueCount} still to be paid. Tap to review."
            } else {
                "${pending.size} invoices still to be paid. Tap to review."
            }
            val lines = pending.take(MAX_LINES).map { invoice ->
                val number = invoice.number.ifBlank { "#${invoice.id}" }
                val label = when {
                    invoice.getComputedStatus(now) == InvoiceStatus.OVERDUE -> "Overdue"
                    invoice.amountPaid > 0.0 -> "Partly paid"
                    else -> "Unpaid"
                }
                val who = invoice.clientNames.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                "$number$who · $label"
            }
            return ReminderContent(title, text, lines, NotificationDeepLink.Reminders)
        }
    }
}
