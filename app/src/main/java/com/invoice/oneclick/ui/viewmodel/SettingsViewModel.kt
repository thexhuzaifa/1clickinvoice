package com.invoice.oneclick.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.invoice.oneclick.domain.model.BusinessProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SettingsUiState(
    val businessProfile: BusinessProfile = BusinessProfile(),
    val currency: String = "Rs",
    val dateFormat: String = "DD/MM/YYYY",
    val invoicePrefix: String = "INV-",
    val defaultNotes: String = "",
    val darkModeOption: String = "System", // System, Light, Dark
    val isLoading: Boolean = false
)

class SettingsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun updateDarkModeOption(option: String) {
        _uiState.update { it.copy(darkModeOption = option) }
    }
}
