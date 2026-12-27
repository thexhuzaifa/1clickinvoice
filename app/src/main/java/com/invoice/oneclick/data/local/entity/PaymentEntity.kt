package com.invoice.oneclick.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.invoice.oneclick.domain.model.Payment

/** One payment received against an invoice. Deleting the invoice deletes its payments. */
@Entity(
    tableName = "payments",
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
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val amount: Double,
    val paidAt: Long,
    val note: String
) {
    fun toDomain(): Payment = Payment(id = id, invoiceId = invoiceId, amount = amount, paidAt = paidAt, note = note)

    companion object {
        fun fromDomain(domain: Payment): PaymentEntity = PaymentEntity(
            id = domain.id,
            invoiceId = domain.invoiceId,
            amount = domain.amount,
            paidAt = domain.paidAt,
            note = domain.note
        )
    }
}
