package com.invoice.oneclick.data.repository

import com.invoice.oneclick.data.local.entity.PaymentEntity
import com.invoice.oneclick.domain.model.Payment
import com.invoice.oneclick.data.local.dao.InvoiceDao
import com.invoice.oneclick.data.local.entity.InvoiceEntity
import com.invoice.oneclick.data.local.entity.InvoiceLineItemEntity
import com.invoice.oneclick.domain.model.Invoice
import com.invoice.oneclick.domain.model.InvoiceLineItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class InvoiceRepository(private val dao: InvoiceDao) {
    val allInvoices: Flow<List<Invoice>> = dao.getAllInvoices().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getInvoiceById(id: Long): Invoice? {
        return dao.getInvoiceById(id)?.toDomain()
    }

    fun observeInvoice(id: Long): Flow<Invoice?> = dao.observeInvoice(id).map { it?.toDomain() }

    fun getLineItemsForInvoice(invoiceId: Long): Flow<List<InvoiceLineItem>> {
        return dao.getLineItemsForInvoice(invoiceId).map { list ->
            list.map { it.toDomain() }
        }
    }

    suspend fun insertInvoiceWithItems(invoice: Invoice, items: List<InvoiceLineItem>): Long {
        return dao.insertInvoiceWithItems(
            InvoiceEntity.fromDomain(invoice),
            items.map { InvoiceLineItemEntity.fromDomain(it) }
        )
    }

    suspend fun updateInvoiceWithItems(invoice: Invoice, items: List<InvoiceLineItem>) {
        dao.updateInvoiceWithItems(
            InvoiceEntity.fromDomain(invoice),
            items.map { InvoiceLineItemEntity.fromDomain(it) }
        )
    }

    suspend fun updateInvoiceStatus(id: Long, status: String) {
        val entity = dao.getInvoiceById(id)
        if (entity != null) {
            dao.updateInvoice(entity.copy(status = status, paidAt = if (status == "PAID") System.currentTimeMillis() else null))
        }
    }

    suspend fun updateInvoiceTemplate(id: Long, templateId: String) {
        val entity = dao.getInvoiceById(id)
        if (entity != null) {
            dao.updateInvoice(entity.copy(templateId = templateId))
        }
    }

    suspend fun getLineItemsForInvoiceDirect(invoiceId: Long): List<InvoiceLineItem> {
        return dao.getLineItemsForInvoiceDirect(invoiceId).map { it.toDomain() }
    }

    suspend fun deleteInvoiceById(id: Long) {
        val entity = dao.getInvoiceById(id)
        if (entity != null) {
            dao.deleteInvoice(entity)
        }
    }

    suspend fun deleteInvoice(invoice: Invoice) {
        dao.deleteInvoice(InvoiceEntity.fromDomain(invoice))
    }

    // ---------- Payments ----------

    fun getPaymentsForInvoice(invoiceId: Long): Flow<List<Payment>> =
        dao.getPaymentsForInvoice(invoiceId).map { list -> list.map { it.toDomain() } }

    val allPayments: Flow<List<Payment>> = dao.getAllPayments().map { list -> list.map { it.toDomain() } }

    suspend fun addPayment(payment: Payment) = dao.addPayment(PaymentEntity.fromDomain(payment))

    suspend fun deletePayment(paymentId: Long) = dao.deletePayment(paymentId)

    suspend fun markAsPaid(invoiceId: Long) = dao.markAsPaid(invoiceId, "Marked as paid")

    /** After an edit changes the total, re-check paid / partly paid / unpaid. */
    suspend fun refreshPaymentState(invoiceId: Long) = dao.refreshPaymentState(invoiceId)
}
