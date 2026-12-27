package com.invoice.oneclick.util

import android.content.Context
import com.invoice.oneclick.data.local.AppDatabase
import com.invoice.oneclick.domain.model.BusinessProfile
import com.invoice.oneclick.domain.model.Client
import com.invoice.oneclick.domain.model.Invoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Everything needed to send an invoice: the PDF file plus the data it was made from. */
data class InvoicePdf(
    val file: File,
    val invoice: Invoice,
    val client: Client?,
    val business: BusinessProfile
)

object InvoicePdfBuilder {
    /** Builds the PDF for [invoiceId] with its saved template, or returns null if it doesn't exist. */
    suspend fun build(context: Context, invoiceId: Long): InvoicePdf? = withContext(Dispatchers.IO) {
        val db = AppDatabase.getDatabase(context.applicationContext)
        val invoice = db.invoiceDao().getInvoiceById(invoiceId)?.toDomain() ?: return@withContext null
        val client = db.clientDao().getClientById(invoice.clientId)?.toDomain()
        val items = db.invoiceDao().getLineItemsForInvoiceDirect(invoiceId).map { it.toDomain() }
        val business = db.businessProfileDao().getBusinessProfileDirect()?.toDomain() ?: BusinessProfile()
        val file = PdfGenerator.generateInvoicePdf(
            context = context,
            invoice = invoice,
            client = client,
            items = items,
            business = business,
            templateId = invoice.templateId.ifEmpty { "modern" },
            isUnlocked = true
        )
        InvoicePdf(file, invoice, client, business)
    }
}
