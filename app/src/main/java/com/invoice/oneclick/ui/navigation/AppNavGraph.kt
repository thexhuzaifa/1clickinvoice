package com.invoice.oneclick.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.invoice.oneclick.ui.theme.PrimaryRed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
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
import com.invoice.oneclick.ui.screens.NotificationsScreen
import com.invoice.oneclick.ui.screens.OnboardingScreen
import com.invoice.oneclick.ui.screens.PdfPreviewScreen
import com.invoice.oneclick.ui.screens.PrivacyPolicyScreen
import com.invoice.oneclick.ui.screens.SettingsScreen
import com.invoice.oneclick.ui.screens.TemplatePickerScreen
import com.invoice.oneclick.util.AppAnalytics
import com.invoice.oneclick.util.CurrencyConverter
import com.invoice.oneclick.util.CurrencyFormatter
import com.invoice.oneclick.util.InvoiceTemplates
import com.invoice.oneclick.util.NotificationDeepLink
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun AppNavGraph(
    navController: NavHostController,
    startDestination: String,
    showAddItemSheet: Boolean = false,
    onAddItemSheetDismiss: () -> Unit = {},
    pendingDeepLink: NotificationDeepLink? = null,
    onDeepLinkHandled: () -> Unit = {},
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
    val paymentsList by invoiceRepository.allPayments.collectAsState(initial = emptyList())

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
                        userPreferences.setOnboardingCompleted(true)
                        val profile = BusinessProfile(
                            name = name,
                            phone = phone,
                            currencyCode = currency.ifEmpty { "$ — USD" },
                            defaultTaxPercent = defaultTax.toDoubleOrNull() ?: 0.0,
                            logoUri = logoUri
                        )
                        businessProfileRepository.saveBusinessProfile(profile)
                        AppAnalytics.setupCompleted(hasLogo = logoUri != null, currencyCode = CurrencyConverter.extractCode(profile.currencyCode))
                    }
                },
                onSetupComplete = {
                    // Runs after the notification permission dialog is answered (or straight away when no dialog is needed).
                    navController.navigate(NavRoutes.Invoices.route) {
                        popUpTo(NavRoutes.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        // Screen 2 - Invoices (tab)
        composable(NavRoutes.Invoices.route) {
            val currencySymbol = CurrencyFormatter.extractSymbol(businessProfile?.currencyCode ?: "$ — USD")
            InvoicesScreen(
                currencySymbol = currencySymbol,
                invoices = invoicesList,
                payments = paymentsList,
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
                        invoiceRepository.markAsPaid(id)
                        AppAnalytics.paymentRecorded("mark_as_paid")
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
                },
                onChangeCurrency = { newCurrency, rate ->
                    scope.launch {
                        // Read the saved profile again so the conversion uses what's really stored.
                        val saved = businessProfileRepository.getBusinessProfileDirect() ?: businessProfile ?: BusinessProfile()
                        if (rate != null) {
                            CurrencyConverter.convertAllAmounts(db, rate, CurrencyConverter.extractCode(newCurrency))
                        }
                        businessProfileRepository.saveBusinessProfile(saved.copy(currencyCode = newCurrency))
                        AppAnalytics.currencyChanged(
                            from = CurrencyConverter.extractCode(saved.currencyCode),
                            to = CurrencyConverter.extractCode(newCurrency),
                            converted = rate != null
                        )
                    }
                },
                onOpenPrivacyPolicy = {
                    navController.navigate(NavRoutes.PrivacyPolicy.route) { launchSingleTop = true }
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

        // Screen 7 & 8 - New Invoice Details & Summary
        composable(
            route = NavRoutes.NewInvoice.route,
            arguments = listOf(navArgument("invoiceId") { nullable = true; type = NavType.StringType })
        ) { backStackEntry ->
            val invoiceId = backStackEntry.arguments?.getString("invoiceId")
            // When editing, wait for the saved invoice before showing the form, so the form starts
            // filled in (its fields are only initialised once).
            var editLoaded by remember(invoiceId) { mutableStateOf(invoiceId == null) }
            val existing by produceState<Pair<Invoice, List<InvoiceLineItem>>?>(initialValue = null, invoiceId) {
                if (invoiceId != null) {
                    val id = invoiceId.toLongOrNull() ?: 0L
                    val inv = invoiceRepository.getInvoiceById(id)
                    if (inv != null) {
                        val items = invoiceRepository.getLineItemsForInvoiceDirect(id)
                        value = inv to items
                    }
                }
                editLoaded = true
            }
            if (!editLoaded) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryRed)
                }
                return@composable
            }
            val profile = businessProfile ?: BusinessProfile()
            val suggestedNumber = remember(invoicesList) {
                com.invoice.oneclick.util.InvoiceNumbering.nextNumber(profile.invoicePrefix, invoicesList.map { it.number })
            }

            // Saves a new invoice or updates the one being edited; returns its id.
            suspend fun persist(invoice: Invoice, items: List<InvoiceLineItem>): Long {
                val cleanItems = items.map { it.copy(id = 0) }
                val original = existing?.first
                return if (original != null) {
                    invoiceRepository.updateInvoiceWithItems(
                        invoice.copy(
                            id = original.id,
                            createdAt = original.createdAt,
                            templateId = original.templateId,
                            paidAt = original.paidAt,
                            // Payments stay with the invoice when it is edited.
                            amountPaid = original.amountPaid
                        ),
                        cleanItems
                    )
                    // The total may have changed: re-check paid / partly paid / unpaid.
                    invoiceRepository.refreshPaymentState(original.id)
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
                        AppAnalytics.invoiceSaved(isNew = existing == null, isDraft = true, itemCount = items.size)
                        navController.popBackStack()
                    }
                },
                onSaveAndProceed = { invoice, items ->
                    scope.launch {
                        // persist() works out paid / partly paid / unpaid from the recorded payments.
                        val id = persist(invoice.copy(status = "UNPAID"), items)
                        AppAnalytics.invoiceSaved(isNew = existing == null, isDraft = false, itemCount = items.size)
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
                invoiceId = invoiceId,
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

        // Settings > Privacy policy
        composable(NavRoutes.PrivacyPolicy.route) {
            PrivacyPolicyScreen()
        }

        // Screen 12 - Notifications
        composable(NavRoutes.Notifications.route) {
            NotificationsScreen(
                onInvoiceClick = { invoiceId ->
                    navController.navigate(NavRoutes.InvoiceDetails.createRoute(invoiceId))
                }
            )
        }
    }

    // Screen views for Firebase Analytics (route names only, no ids).
    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            destination.route?.let { AppAnalytics.screenView(it) }
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }

    // Opens the screen a tapped notification points to. Kept here, after NavHost, so the graph is already set.
    LaunchedEffect(pendingDeepLink) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        // Wait until the start screen is on the back stack (cold start), then open the target on top of it.
        val current = navController.currentBackStackEntryFlow.first().destination.route
        if (current == NavRoutes.Onboarding.route) {
            // Setup isn't finished yet, so there is nothing to open.
            onDeepLinkHandled()
            return@LaunchedEffect
        }
        val target = link.toRoute()
        try {
            navController.navigate(target) { launchSingleTop = true }
        } catch (e: IllegalArgumentException) {
            navController.navigate(NavRoutes.Notifications.route) { launchSingleTop = true }
        }
        onDeepLinkHandled()
    }
}
