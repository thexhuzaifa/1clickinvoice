package com.invoice.oneclick.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.invoice.oneclick.domain.model.Invoice

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val clientId: Long,
    val clientNames: String = "",
    val issueDate: Long,
    val dueDate: Long?,
    val status: String,
    val discountPercent: Double,
    val taxPercent: Double,
    val notes: String,
    val grandTotal: Double,
    val templateId: String,
    val createdAt: Long,
    val paidAt: Long?
) {
    fun toDomain(): Invoice = Invoice(
        id = id,
        number = number,
        clientId = clientId,
        clientNames = clientNames,
        issueDate = issueDate,
        dueDate = dueDate,
        status = status,
        discountPercent = discountPercent,
        taxPercent = taxPercent,
        notes = notes,
        grandTotal = grandTotal,
        templateId = templateId,
        createdAt = createdAt,
        paidAt = paidAt
    )

    companion object {
        fun fromDomain(domain: Invoice): InvoiceEntity = InvoiceEntity(
            id = domain.id,
            number = domain.number,
            clientId = domain.clientId,
            clientNames = domain.clientNames,
            issueDate = domain.issueDate,
            dueDate = domain.dueDate,
            status = domain.status,
            discountPercent = domain.discountPercent,
            taxPercent = domain.taxPercent,
            notes = domain.notes,
            grandTotal = domain.grandTotal,
            templateId = domain.templateId,
            createdAt = domain.createdAt,
            paidAt = domain.paidAt
        )
    }
}
