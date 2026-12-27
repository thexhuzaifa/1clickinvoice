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
import kotlinx.coroutines.flow.Flow

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices ORDER BY createdAt DESC")
    fun getAllInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices ORDER BY createdAt DESC")
    suspend fun getAllInvoicesDirect(): List<InvoiceEntity>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getInvoiceById(id: Long): InvoiceEntity?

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
}
