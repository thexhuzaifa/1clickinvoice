package com.invoice.oneclick.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.invoice.oneclick.domain.model.InvoiceLineItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class NewInvoiceUiState(
    val invoiceNumber: String = "INV-0001",
    val issueDate: Long = System.currentTimeMillis(),
    val dueDate: Long? = null,
    val clientName: String = "",
    val clientPhone: String = "",
    val lineItems: List<InvoiceLineItem> = emptyList(),
    val discountPercent: Double = 0.0,
    val taxPercent: Double = 0.0,
    val notes: String = "Payment due upon receipt.",
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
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
