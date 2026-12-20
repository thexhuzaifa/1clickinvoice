package com.invoice.oneclick.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.invoice.oneclick.domain.model.InvoiceLineItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class NewInvoiceUiState(
    val invoiceNumber: String = "INV-0007",
    val issueDate: Long = System.currentTimeMillis(),
    val dueDate: Long? = System.currentTimeMillis() + 14 * 24 * 3600 * 1000L,
    val clientName: String = "Ahmed Traders",
    val clientPhone: String = "+92 300 1112233",
    val lineItems: List<InvoiceLineItem> = listOf(
        InvoiceLineItem(name = "Logo design", unitPrice = 15000.0, qty = 1),
        InvoiceLineItem(name = "Tailoring - shirt", unitPrice = 1800.0, qty = 5)
    ),
    val discountPercent: Double = 10.0,
    val taxPercent: Double = 5.0,
    val notes: String = "Payment due within 15 days.",
    val subtotal: Double = 24000.0,
    val discountAmount: Double = 2400.0,
    val taxAmount: Double = 1080.0,
    val grandTotal: Double = 22680.0,
    val isSaving: Boolean = false
)

class NewInvoiceViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(NewInvoiceUiState())
    val uiState: StateFlow<NewInvoiceUiState> = _uiState.asStateFlow()

    fun updateDiscount(discount: Double) {
        _uiState.update { it.copy(discountPercent = discount) }
    }

    fun updateTax(tax: Double) {
        _uiState.update { it.copy(taxPercent = tax) }
    }

    fun updateNotes(notes: String) {
        _uiState.update { it.copy(notes = notes) }
    }
}
