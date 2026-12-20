package com.invoice.oneclick.ui.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PdfPreviewUiState(
    val invoiceId: String = "",
    val selectedTemplate: String = "modern",
    val pdfFilePath: String? = null,
    val isLoading: Boolean = false
)

class PdfPreviewViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PdfPreviewUiState())
    val uiState: StateFlow<PdfPreviewUiState> = _uiState.asStateFlow()

    fun setTemplate(template: String) {
        _uiState.update { it.copy(selectedTemplate = template) }
    }
}
