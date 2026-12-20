package com.invoice.oneclick.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.invoice.oneclick.domain.model.BusinessProfile

@Entity(tableName = "business_profile")
data class BusinessProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val logoUri: String? = null,
    val phone: String = "",
    val address: String = "",
    val email: String = "",
    val taxId: String = "",
    val currencyCode: String = "Rs",
    val defaultTaxPercent: Double = 0.0,
    val defaultNotes: String = "Payment due within 15 days.",
    val paymentDetails: String = "",
    val invoicePrefix: String = "INV-",
    val nextInvoiceNumber: Int = 1,
    val dateFormat: String = "DD/MM/YYYY"
) {
    fun toDomain(): BusinessProfile = BusinessProfile(
        id = id,
        name = name,
        logoUri = logoUri,
        phone = phone,
        address = address,
        email = email,
        taxId = taxId,
        currencyCode = currencyCode,
        defaultTaxPercent = defaultTaxPercent,
        defaultNotes = defaultNotes,
        paymentDetails = paymentDetails,
        invoicePrefix = invoicePrefix,
        nextInvoiceNumber = nextInvoiceNumber,
        dateFormat = dateFormat
    )

    companion object {
        fun fromDomain(domain: BusinessProfile): BusinessProfileEntity = BusinessProfileEntity(
            id = domain.id,
            name = domain.name,
            logoUri = domain.logoUri,
            phone = domain.phone,
            address = domain.address,
            email = domain.email,
            taxId = domain.taxId,
            currencyCode = domain.currencyCode,
            defaultTaxPercent = domain.defaultTaxPercent,
            defaultNotes = domain.defaultNotes,
            paymentDetails = domain.paymentDetails,
            invoicePrefix = domain.invoicePrefix,
            nextInvoiceNumber = domain.nextInvoiceNumber,
            dateFormat = domain.dateFormat
        )
    }
}
