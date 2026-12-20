package com.invoice.oneclick.ui.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class InvoiceItemUiModel(
    val id: Long,
    val number: String,
    val clientName: String,
    val formattedAmount: String,
    val dueDateText: String,
    val statusText: String,
    val statusType: String
)

data class InvoicesUiState(
    val selectedTab: String = "All",
    val searchQuery: String = "",
    val totalUnpaid: String = "Rs 0",
    val paidThisMonth: String = "Rs 0",
    val invoices: List<InvoiceItemUiModel> = emptyList(),
    val isLoading: Boolean = false
)

class InvoicesViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(InvoicesUiState())
    val uiState: StateFlow<InvoicesUiState> = _uiState.asStateFlow()

    fun setTab(tab: String) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }
}
