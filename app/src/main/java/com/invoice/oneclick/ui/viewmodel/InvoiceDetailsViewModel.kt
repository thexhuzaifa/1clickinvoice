package com.invoice.oneclick.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.invoice.oneclick.domain.model.InvoiceLineItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class InvoiceDetailsUiState(
    val invoiceId: String = "",
    val invoiceNumber: String = "INV-0006",
    val amountDue: String = "Rs 24,500",
    val dueStatusText: String = "Due 12 Dec 2026 · 8 days overdue",
    val clientName: String = "Ahmed Traders",
    val clientPhone: String = "+92 300 1112233",
    val issueDateText: String = "Issued 28 Nov 2026",
    val lineItems: List<InvoiceLineItem> = listOf(
        InvoiceLineItem(name = "Logo design", unitPrice = 15000.0, qty = 1),
        InvoiceLineItem(name = "Website maintenance", unitPrice = 8000.0, qty = 1),
        InvoiceLineItem(name = "Tailoring - shirt", unitPrice = 1500.0, qty = 1)
    ),
    val grandTotalText: String = "Rs 24,500",
    val status: String = "OVERDUE",
    val isLoading: Boolean = false
)

class InvoiceDetailsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(InvoiceDetailsUiState())
    val uiState: StateFlow<InvoiceDetailsUiState> = _uiState.asStateFlow()

    fun markAsPaid() {
        _uiState.update { it.copy(status = "PAID", amountDue = "Rs 0") }
    }
}
