package com.invoice.oneclick.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.invoice.oneclick.data.local.AppDatabase
import com.invoice.oneclick.data.preferences.UserPreferences
import com.invoice.oneclick.data.repository.BusinessProfileRepository
import com.invoice.oneclick.data.repository.ClientRepository
import com.invoice.oneclick.data.repository.InvoiceRepository
import com.invoice.oneclick.data.repository.ItemRepository
import com.invoice.oneclick.domain.model.BusinessProfile
import com.invoice.oneclick.domain.model.Client
import com.invoice.oneclick.domain.model.Invoice
import com.invoice.oneclick.domain.model.InvoiceLineItem
import com.invoice.oneclick.ui.screens.AddClientSheet
import com.invoice.oneclick.ui.screens.ClientsScreen
import com.invoice.oneclick.ui.screens.InvoiceDetailsScreen
import com.invoice.oneclick.ui.screens.InvoicesScreen
import com.invoice.oneclick.ui.screens.ItemsScreen
import com.invoice.oneclick.ui.screens.NewInvoiceScreen
import com.invoice.oneclick.ui.screens.OnboardingScreen
import com.invoice.oneclick.ui.screens.PdfPreviewScreen
import com.invoice.oneclick.ui.screens.SettingsScreen
import com.invoice.oneclick.ui.screens.TemplatePickerScreen
import com.invoice.oneclick.util.CurrencyFormatter
import com.invoice.oneclick.util.InvoiceNumbering
import com.invoice.oneclick.util.InvoiceTemplates
import kotlinx.coroutines.launch

@Composable
fun AppNavGraph(
    navController: NavHostController,
    startDestination: String,
    showAddItemSheet: Boolean = false,
    onAddItemSheetDismiss: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val db = remember { AppDatabase.getDatabase(context.applicationContext) }

    val businessProfileRepository = remember { BusinessProfileRepository(db.businessProfileDao()) }
    val businessProfile by businessProfileRepository.businessProfile.collectAsState(initial = BusinessProfile())

    val clientRepository = remember { ClientRepository(db.clientDao()) }
    val clientsList by clientRepository.allClients.collectAsState(initial = emptyList())

    val itemRepository = remember { ItemRepository(db.itemDao()) }
    val itemsList by itemRepository.allItems.collectAsState(initial = emptyList())

    val invoiceRepository = remember { InvoiceRepository(db.invoiceDao()) }
    val invoicesList by invoiceRepository.allInvoices.collectAsState(initial = emptyList())

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        // Screen 1 - Onboarding
        composable(NavRoutes.Onboarding.route) {
            OnboardingScreen(
                onFinishOnboarding = { name, phone, currency, defaultTax, logoUri ->
                    scope.launch {
                        // Save the profile first, then mark setup done, then leave the setup screen.
                        val profile = BusinessProfile(
                            name = name,
                            phone = phone,
                            currencyCode = currency.ifEmpty { "$ — USD" },
                            defaultTaxPercent = defaultTax.toDoubleOrNull() ?: 0.0,
                            logoUri = logoUri
                        )
                        businessProfileRepository.saveBusinessProfile(profile)
                        userPreferences.setOnboardingCompleted(true)
                        navController.navigate(NavRoutes.Invoices.route) {
                            popUpTo(NavRoutes.Onboarding.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        // Screen 2 - Invoices (tab)
        composable(NavRoutes.Invoices.route) {
            val currencySymbol = CurrencyFormatter.extractSymbol(businessProfile?.currencyCode ?: "$")
            InvoicesScreen(
                currencySymbol = currencySymbol,
                businessName = businessProfile?.name.orEmpty(),
                onAddClientClick = { navController.navigate(NavRoutes.AddClientSheet.route) },
                onItemsClick = {
                    navController.navigate(NavRoutes.Items.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                invoices = invoicesList,
                clientsList = clientsList,
                onInvoiceClick = { invoiceId ->
                    navController.navigate(NavRoutes.InvoiceDetails.createRoute(invoiceId))
                },
                onNewInvoiceClick = {
                    navController.navigate(NavRoutes.NewInvoice.createRoute())
                },
                onMarkAsPaid = { invoiceId ->
                    scope.launch {
                        val id = invoiceId.toLongOrNull() ?: 0L
                        invoiceRepository.updateInvoiceStatus(id, "PAID")
                    }
                },
                onDeleteInvoice = { invoiceId ->
                    scope.launch {
                        val id = invoiceId.toLongOrNull() ?: 0L
                        invoiceRepository.deleteInvoiceById(id)
                    }
                }
            )
        }

        // Screen 3 - Clients (tab)
        composable(NavRoutes.Clients.route) {
            ClientsScreen(
                clients = clientsList,
                onSaveClient = { client ->
                    scope.launch {
                        if (client.id == 0L) {
                            clientRepository.insertClient(client)
                        } else {
                            clientRepository.updateClient(client)
                        }
                    }
                },
                onDeleteClient = { client ->
                    scope.launch {
                        clientRepository.deleteClient(client)
                    }
                },
                onClientClick = { clientId -> }
            )
        }

        // Screen 4 - Items (tab)
        composable(NavRoutes.Items.route) {
            ItemsScreen(
                itemsList = itemsList,
                currencyCode = businessProfile?.currencyCode ?: "$",
                showAddItemSheet = showAddItemSheet,
                onAddItemSheetDismiss = onAddItemSheetDismiss,
                onSaveItem = { item ->
                    scope.launch {
                        if (item.id == 0L) {
                            itemRepository.insertItem(item)
                        } else {
                            itemRepository.updateItem(item)
                        }
                    }
                },
                onDeleteItem = { item ->
                    scope.launch {
                        itemRepository.deleteItem(item)
                    }
                }
            )
        }

        // Screen 5 - Settings (tab)
        composable(NavRoutes.Settings.route) {
            SettingsScreen(
                profile = businessProfile ?: BusinessProfile(),
                onUpdateProfile = { updated ->
                    scope.launch {
                        businessProfileRepository.saveBusinessProfile(updated)
                    }
                }
            )
        }

        // Screen 6 - Add Client Sheet
        composable(NavRoutes.AddClientSheet.route) {
            AddClientSheet(
                onDismiss = { navController.popBackStack() },
                onSaveClient = { name, phone, email, address ->
                    scope.launch {
                        val newClient = Client(name = name, phone = phone, email = email, address = address)
                        clientRepository.insertClient(newClient)
                    }
                    navController.popBackStack()
                }
            )
        }

        // Screen 7 & 8 - New Invoice Details & Summary (also used to edit an existing invoice or draft)
        composable(
            route = NavRoutes.NewInvoice.route,
            arguments = listOf(navArgument("invoiceId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            })
        ) { backStackEntry ->
            val editId = backStackEntry.arguments?.getString("invoiceId")?.toLongOrNull()
            val existing by produceState<Pair<Invoice, List<InvoiceLineItem>>?>(initialValue = null, editId) {
                value = editId?.let { id ->
                    invoiceRepository.getInvoiceById(id)?.let { inv -> inv to invoiceRepository.getLineItemsForInvoiceDirect(id) }
                }
            }
            if (editId != null && existing == null) return@composable // wait until the invoice is loaded

            val profile = businessProfile ?: BusinessProfile()
            val suggestedNumber = remember(invoicesList, profile.invoicePrefix) {
                InvoiceNumbering.nextNumber(profile.invoicePrefix, invoicesList.map { it.number })
            }

            // Saves a new invoice or updates the one being edited; returns its id.
            suspend fun persist(invoice: Invoice, items: List<InvoiceLineItem>): Long {
                val cleanItems = items.map { it.copy(id = 0) }
                val original = existing?.first
                return if (original != null) {
                    invoiceRepository.updateInvoiceWithItems(
                        invoice.copy(id = original.id, createdAt = original.createdAt, templateId = original.templateId, paidAt = original.paidAt),
                        cleanItems
                    )
                    original.id
                } else {
                    invoiceRepository.insertInvoiceWithItems(invoice, cleanItems)
                }
            }

            NewInvoiceScreen(
                clientsList = clientsList,
                itemsList = itemsList,
                currencyCode = profile.currencyCode,
                suggestedInvoiceNumber = suggestedNumber,
                defaultTaxPercent = profile.defaultTaxPercent,
                defaultNotes = profile.defaultNotes,
                existingInvoice = existing?.first,
                existingLineItems = existing?.second.orEmpty(),
                onSaveClient = { client ->
                    scope.launch {
                        clientRepository.insertClient(client)
                    }
                },
                onSaveItem = { item ->
                    scope.launch {
                        itemRepository.insertItem(item)
                    }
                },
                onSaveDraft = { invoice, items ->
                    scope.launch {
                        persist(invoice.copy(status = "DRAFT"), items)
                        navController.popBackStack()
                    }
                },
                onSaveAndProceed = { invoice, items ->
                    scope.launch {
                        val keepPaid = existing?.first?.status.equals("PAID", ignoreCase = true)
                        val id = persist(invoice.copy(status = if (keepPaid) "PAID" else "UNPAID"), items)
                        navController.navigate(NavRoutes.TemplatePicker.createRoute(id.toString())) {
                            popUpTo(NavRoutes.NewInvoice.route) { inclusive = true }
                        }
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // Screen 9 - Template Picker (saves the chosen template on the invoice)
        composable(
            route = NavRoutes.TemplatePicker.route,
            arguments = listOf(navArgument("invoiceId") { type = NavType.StringType })
        ) { backStackEntry ->
            val invoiceId = backStackEntry.arguments?.getString("invoiceId") ?: ""
            val currentTemplate by produceState<String?>(initialValue = null, invoiceId) {
                value = invoiceRepository.getInvoiceById(invoiceId.toLongOrNull() ?: 0L)?.templateId ?: InvoiceTemplates.DEFAULT_ID
            }
            val initial = currentTemplate ?: "modern"
            TemplatePickerScreen(
                initialTemplateId = initial,
                onTemplateSelected = { templateId ->
                    scope.launch {
                        invoiceRepository.updateInvoiceTemplate(invoiceId.toLongOrNull() ?: 0L, templateId)
                        navController.navigate(NavRoutes.PdfPreview.createRoute(invoiceId)) {
                            popUpTo(NavRoutes.TemplatePicker.route) { inclusive = true }
                        }
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // Screen 10 - PDF Preview
        composable(
            route = NavRoutes.PdfPreview.route,
            arguments = listOf(navArgument("invoiceId") { type = NavType.StringType })
        ) { backStackEntry ->
            val invoiceId = backStackEntry.arguments?.getString("invoiceId") ?: ""
            PdfPreviewScreen(
                invoiceId = invoiceId,
                businessProfile = businessProfile ?: BusinessProfile(),
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // Screen 11 - Invoice Details
        composable(
            route = NavRoutes.InvoiceDetails.route,
            arguments = listOf(navArgument("invoiceId") { type = NavType.StringType })
        ) { backStackEntry ->
            val invoiceId = backStackEntry.arguments?.getString("invoiceId") ?: ""
            InvoiceDetailsScreen(
                invoiceId = invoiceId,
                onEditInvoice = { id -> navController.navigate(NavRoutes.NewInvoice.createRoute(id)) },
                onChooseTemplate = { id -> navController.navigate(NavRoutes.TemplatePicker.createRoute(id)) },
                onBack = { navController.popBackStack() }
            )
        }
    }
}
