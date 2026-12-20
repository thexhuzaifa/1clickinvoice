package com.invoice.oneclick.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.invoice.oneclick.domain.model.InvoiceLineItem

@Entity(
    tableName = "invoice_line_items",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("invoiceId")]
)
data class InvoiceLineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val name: String,
    val unitPrice: Double,
    val qty: Int
) {
    fun toDomain(): InvoiceLineItem = InvoiceLineItem(
        id = id,
        invoiceId = invoiceId,
        name = name,
        unitPrice = unitPrice,
        qty = qty
    )

    companion object {
        fun fromDomain(domain: InvoiceLineItem): InvoiceLineItemEntity = InvoiceLineItemEntity(
            id = domain.id,
            invoiceId = domain.invoiceId,
            name = domain.name,
            unitPrice = domain.unitPrice,
            qty = domain.qty
        )
    }
}
