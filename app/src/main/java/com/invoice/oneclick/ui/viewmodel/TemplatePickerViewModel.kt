package com.invoice.oneclick.ui.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TemplatePickerUiState(
    val selectedTemplateId: String = "modern",
    val isMinimalUnlocked: Boolean = false
)

class TemplatePickerViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(TemplatePickerUiState())
    val uiState: StateFlow<TemplatePickerUiState> = _uiState.asStateFlow()

    fun selectTemplate(templateId: String) {
        _uiState.update { it.copy(selectedTemplateId = templateId) }
    }

    fun unlockMinimal() {
        _uiState.update { it.copy(isMinimalUnlocked = true) }
    }
}
