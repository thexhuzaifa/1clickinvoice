package com.invoice.oneclick.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.invoice.oneclick.domain.model.InvoiceLineItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class InvoiceDetailsUiState(
    val invoiceId: String = "",
    val invoiceNumber: String = "",
    val amountDue: String = "$ 0",
    val dueStatusText: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val issueDateText: String = "",
    val lineItems: List<InvoiceLineItem> = emptyList(),
    val grandTotalText: String = "$ 0",
    val status: String = "UNPAID",
    val isLoading: Boolean = false
)

class InvoiceDetailsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(InvoiceDetailsUiState())
    val uiState: StateFlow<InvoiceDetailsUiState> = _uiState.asStateFlow()

    fun markAsPaid() {
        _uiState.update { it.copy(status = "PAID", amountDue = "$ 0") }
    }
}
