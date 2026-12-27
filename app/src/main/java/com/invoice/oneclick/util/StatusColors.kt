package com.invoice.oneclick.util

import androidx.compose.ui.graphics.Color
import com.invoice.oneclick.ui.theme.DraftGrayBg
import com.invoice.oneclick.ui.theme.DraftGrayText
import com.invoice.oneclick.ui.theme.OverdueRedBg
import com.invoice.oneclick.ui.theme.OverdueRedText
import com.invoice.oneclick.ui.theme.PaidGreenBg
import com.invoice.oneclick.ui.theme.PaidGreenText
import com.invoice.oneclick.ui.theme.UnpaidOrangeBg
import com.invoice.oneclick.ui.theme.UnpaidOrangeText

enum class InvoiceStatus {
    OVERDUE,
    UNPAID,
    PARTIAL,
    PAID,
    DRAFT
}

data class StatusStyle(
    val label: String,
    val textColor: Color,
    val backgroundColor: Color
)

fun InvoiceStatus.toStyle(): StatusStyle = when (this) {
    InvoiceStatus.OVERDUE -> StatusStyle("OVERDUE", OverdueRedText, OverdueRedBg)
    InvoiceStatus.UNPAID -> StatusStyle("UNPAID", UnpaidOrangeText, UnpaidOrangeBg)
    InvoiceStatus.PARTIAL -> StatusStyle("PARTLY PAID", Color(0xFF1565C0), Color(0xFFE3F2FD))
    InvoiceStatus.PAID -> StatusStyle("PAID", PaidGreenText, PaidGreenBg)
    InvoiceStatus.DRAFT -> StatusStyle("DRAFT", DraftGrayText, DraftGrayBg)
}
