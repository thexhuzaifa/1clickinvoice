package com.invoice.oneclick.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val businessName: String = "",
    val phone: String = "",
    val currency: String = "Rs",
    val defaultTax: String = "0",
    val logoUri: String? = null,
    val isLoading: Boolean = false,
    val isCompleted: Boolean = false
)

class OnboardingViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun updateBusinessName(name: String) {
        _uiState.update { it.copy(businessName = name) }
    }

    fun updatePhone(phone: String) {
        _uiState.update { it.copy(phone = phone) }
    }

    fun updateCurrency(currency: String) {
        _uiState.update { it.copy(currency = currency) }
    }

    fun updateDefaultTax(tax: String) {
        _uiState.update { it.copy(defaultTax = tax) }
    }

    fun updateLogoUri(uri: String?) {
        _uiState.update { it.copy(logoUri = uri) }
    }

    fun completeOnboarding(onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            // Save to database / preferences in future wireup
            _uiState.update { it.copy(isLoading = false, isCompleted = true) }
            onSuccess()
        }
    }
}
