package com.invoice.oneclick.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.invoice.oneclick.R

/**
 * Navigation destination route definitions for Screens 1-12.
 */
sealed class NavRoutes(val route: String) {
    object Onboarding : NavRoutes("onboarding")
    object Invoices : NavRoutes("invoices")
    object Clients : NavRoutes("clients")
    object Items : NavRoutes("items")
    object Settings : NavRoutes("settings")
    object AddClientSheet : NavRoutes("add_client")
    object NewInvoice : NavRoutes("new_invoice?invoiceId={invoiceId}") {
        fun createRoute(invoiceId: String? = null) = if (invoiceId == null) "new_invoice" else "new_invoice?invoiceId=$invoiceId"
    }
    object TemplatePicker : NavRoutes("template_picker/{invoiceId}") {
        fun createRoute(invoiceId: String) = "template_picker/$invoiceId"
    }
    object PdfPreview : NavRoutes("pdf_preview/{invoiceId}") {
        fun createRoute(invoiceId: String) = "pdf_preview/$invoiceId"
    }
    object InvoiceDetails : NavRoutes("invoice_details/{invoiceId}") {
        fun createRoute(invoiceId: String) = "invoice_details/$invoiceId"
    }
    object Notifications : NavRoutes("notifications")
    object PrivacyPolicy : NavRoutes("privacy_policy")
}

/**
 * Top-level bottom bar / navigation rail items.
 */
data class BottomNavItem(
    val route: String,
    val titleRes: Int,
    val icon: ImageVector
)

val topLevelDestinations = listOf(
    BottomNavItem(NavRoutes.Invoices.route, R.string.nav_invoices, Icons.Default.Description),
    BottomNavItem(NavRoutes.Clients.route, R.string.nav_clients, Icons.Default.People),
    BottomNavItem(NavRoutes.Items.route, R.string.nav_items, Icons.Default.Inventory),
    BottomNavItem(NavRoutes.Settings.route, R.string.nav_settings, Icons.Default.Settings)
)
