package com.invoice.oneclick.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.invoice.oneclick.domain.model.Item
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ItemsUiState(
    val searchQuery: String = "",
    val items: List<Item> = emptyList(),
    val isLoading: Boolean = false
)

class ItemsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ItemsUiState())
    val uiState: StateFlow<ItemsUiState> = _uiState.asStateFlow()

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }
}
