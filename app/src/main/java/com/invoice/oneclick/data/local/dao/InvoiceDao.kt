package com.invoice.oneclick.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.invoice.oneclick.data.local.entity.InvoiceEntity
import com.invoice.oneclick.data.local.entity.InvoiceLineItemEntity
import com.invoice.oneclick.data.local.entity.PaymentEntity
import com.invoice.oneclick.util.PaymentStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices ORDER BY createdAt DESC")
    fun getAllInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices ORDER BY createdAt DESC")
    suspend fun getAllInvoicesDirect(): List<InvoiceEntity>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getInvoiceById(id: Long): InvoiceEntity?

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    fun observeInvoice(id: Long): Flow<InvoiceEntity?>

    @Query("SELECT * FROM invoice_line_items WHERE invoiceId = :invoiceId")
    fun getLineItemsForInvoice(invoiceId: Long): Flow<List<InvoiceLineItemEntity>>

    @Query("SELECT * FROM invoice_line_items WHERE invoiceId = :invoiceId")
    suspend fun getLineItemsForInvoiceDirect(invoiceId: Long): List<InvoiceLineItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Update
    suspend fun updateInvoice(invoice: InvoiceEntity)

    @Delete
    suspend fun deleteInvoice(invoice: InvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLineItems(items: List<InvoiceLineItemEntity>)

    @Query("DELETE FROM invoice_line_items WHERE invoiceId = :invoiceId")
    suspend fun deleteLineItemsForInvoice(invoiceId: Long)

    @Transaction
    suspend fun insertInvoiceWithItems(invoice: InvoiceEntity, items: List<InvoiceLineItemEntity>): Long {
        val invoiceId = insertInvoice(invoice)
        val itemsWithId = items.map { it.copy(invoiceId = invoiceId) }
        insertLineItems(itemsWithId)
        return invoiceId
    }

    @Transaction
    suspend fun updateInvoiceWithItems(invoice: InvoiceEntity, items: List<InvoiceLineItemEntity>) {
        updateInvoice(invoice)
        deleteLineItemsForInvoice(invoice.id)
        val itemsWithId = items.map { it.copy(invoiceId = invoice.id) }
        insertLineItems(itemsWithId)
    }

    /** Currency change: multiply every invoice line price by the exchange rate. */
    @Query("UPDATE invoice_line_items SET unitPrice = ROUND(unitPrice * :rate, :decimals)")
    suspend fun convertLineItemPrices(rate: Double, decimals: Int)

    /** Currency change: multiply every saved invoice total by the exchange rate. */
    @Query("UPDATE invoices SET grandTotal = ROUND(grandTotal * :rate, :decimals)")
    suspend fun convertInvoiceTotals(rate: Double, decimals: Int)

    // ---------- Payments ----------

    @Query("SELECT * FROM payments WHERE invoiceId = :invoiceId ORDER BY paidAt DESC, id DESC")
    fun getPaymentsForInvoice(invoiceId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY paidAt DESC")
    fun getAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM payments WHERE invoiceId = :invoiceId")
    suspend fun sumPayments(invoiceId: Long): Double

    @Query("SELECT MAX(paidAt) FROM payments WHERE invoiceId = :invoiceId")
    suspend fun lastPaymentTime(invoiceId: Long): Long?

    @Insert
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Query("DELETE FROM payments WHERE id = :paymentId")
    suspend fun deletePaymentById(paymentId: Long)

    @Query("SELECT invoiceId FROM payments WHERE id = :paymentId")
    suspend fun invoiceIdForPayment(paymentId: Long): Long?

    /** Adds up the payments and sets amount paid, status and paid date to match. */
    @Transaction
    suspend fun refreshPaymentState(invoiceId: Long) {
        val invoice = getInvoiceById(invoiceId) ?: return
        val paid = sumPayments(invoiceId)
        val status = PaymentStatus.statusFor(invoice.status, invoice.grandTotal, paid)
        val paidAt = if (status == "PAID") lastPaymentTime(invoiceId) ?: invoice.paidAt else null
        updateInvoice(invoice.copy(amountPaid = paid, status = status, paidAt = paidAt))
    }

    @Transaction
    suspend fun addPayment(payment: PaymentEntity) {
        insertPayment(payment)
        refreshPaymentState(payment.invoiceId)
    }

    @Transaction
    suspend fun deletePayment(paymentId: Long) {
        val invoiceId = invoiceIdForPayment(paymentId) ?: return
        deletePaymentById(paymentId)
        refreshPaymentState(invoiceId)
    }

    /** "Mark as paid": records a payment for whatever is still owed. */
    @Transaction
    suspend fun markAsPaid(invoiceId: Long, note: String) {
        val invoice = getInvoiceById(invoiceId) ?: return
        val balance = invoice.grandTotal - sumPayments(invoiceId)
        if (balance > 0.005) {
            insertPayment(PaymentEntity(invoiceId = invoiceId, amount = balance, paidAt = System.currentTimeMillis(), note = note))
        }
        refreshPaymentState(invoiceId)
    }

    /** Currency change: multiply every recorded payment and paid amount by the exchange rate. */
    @Query("UPDATE payments SET amount = ROUND(amount * :rate, :decimals)")
    suspend fun convertPayments(rate: Double, decimals: Int)

    @Query("UPDATE invoices SET amountPaid = ROUND(amountPaid * :rate, :decimals)")
    suspend fun convertAmountsPaid(rate: Double, decimals: Int)
}
