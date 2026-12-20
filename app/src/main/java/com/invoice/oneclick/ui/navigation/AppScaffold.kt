package com.invoice.oneclick.ui.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.invoice.oneclick.R
import com.invoice.oneclick.ui.theme.PrimaryRed

/**
 * Main App Scaffold with Red TopAppBar, header pill action buttons (+ New Invoice, + Add Client, + Add Item), and zero bottom FABs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    navController: NavHostController,
    startDestination: String,
    widthSizeClass: WindowWidthSizeClass,
    modifier: Modifier = Modifier
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: NavRoutes.Invoices.route

    val isTopLevelDestination = topLevelDestinations.any { it.route == currentRoute }

    var isSearchActive by remember { mutableStateOf(false) }
    var topSearchQuery by remember { mutableStateOf("") }
    var showAddItemSheet by remember { mutableStateOf(false) }

    val screenTitle = when {
        currentRoute.startsWith("invoices") -> stringResource(R.string.title_invoices)
        currentRoute.startsWith("clients") -> stringResource(R.string.title_clients)
        currentRoute.startsWith("items") -> stringResource(R.string.title_items)
        currentRoute.startsWith("settings") -> stringResource(R.string.title_settings)
        currentRoute.startsWith("onboarding") -> stringResource(R.string.title_onboarding)
        currentRoute.startsWith("add_client") -> stringResource(R.string.title_add_client)
        currentRoute.startsWith("new_invoice") -> stringResource(R.string.title_new_invoice)
        currentRoute.startsWith("template_picker") -> stringResource(R.string.title_template_picker)
        currentRoute.startsWith("pdf_preview") -> stringResource(R.string.title_pdf_preview)
        currentRoute.startsWith("invoice_details") -> stringResource(R.string.title_invoice_details)
        else -> stringResource(R.string.app_name)
    }

    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchActive && currentRoute == NavRoutes.Invoices.route) {
                        OutlinedTextField(
                            value = topSearchQuery,
                            onValueChange = { topSearchQuery = it },
                            placeholder = { Text("Search...", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                    } else {
                        Text(
                            text = screenTitle,
                            color = Color.White
                        )
                    }
                },
                navigationIcon = {
                    if (!isTopLevelDestination && currentRoute != NavRoutes.Onboarding.route) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    }
                },
                actions = {
                    if (currentRoute == NavRoutes.Invoices.route) {
                        if (isSearchActive) {
                            IconButton(onClick = {
                                isSearchActive = false
                                topSearchQuery = ""
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Search",
                                    tint = Color.White
                                )
                            }
                        } else {
                            IconButton(onClick = { isSearchActive = true }) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = Color.White
                                )
                            }
                        }

                        // Pill Button "+ New Invoice" in the header
                        Button(
                            onClick = { navController.navigate(NavRoutes.NewInvoice.route) },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = PrimaryRed
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                text = "+ New Invoice",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    } else if (currentRoute == NavRoutes.Clients.route) {
                        // Pill Button "+ Add Client" in the header
                        Button(
                            onClick = { navController.navigate(NavRoutes.AddClientSheet.route) },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = PrimaryRed
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                text = "+ Add Client",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    } else if (currentRoute == NavRoutes.Items.route) {
                        // Pill Button "+ Add Item" in the header
                        Button(
                            onClick = { showAddItemSheet = true },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = PrimaryRed
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                text = "+ Add Item",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryRed,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        bottomBar = {
            if (isCompact && isTopLevelDestination) {
                NavigationBar(
                    containerColor = Color.White,
                    contentColor = PrimaryRed
                ) {
                    topLevelDestinations.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (currentRoute != item.route) {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = stringResource(item.titleRes)
                                )
                            },
                            label = { Text(text = stringResource(item.titleRes)) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = Color(0xFFFFEBEE),
                                selectedIconColor = PrimaryRed,
                                selectedTextColor = PrimaryRed,
                                unselectedIconColor = Color.Gray,
                                unselectedTextColor = Color.Gray
                            )
                        )
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!isCompact && isTopLevelDestination) {
                NavigationRail(
                    containerColor = Color.White,
                    contentColor = PrimaryRed
                ) {
                    topLevelDestinations.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                if (currentRoute != item.route) {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = stringResource(item.titleRes)
                                )
                            },
                            label = { Text(text = stringResource(item.titleRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                indicatorColor = Color(0xFFFFEBEE),
                                selectedIconColor = PrimaryRed,
                                selectedTextColor = PrimaryRed,
                                unselectedIconColor = Color.Gray,
                                unselectedTextColor = Color.Gray
                            )
                        )
                    }
                }
            }

            AppNavGraph(
                navController = navController,
                startDestination = startDestination,
                showAddItemSheet = showAddItemSheet,
                onAddItemSheetDismiss = { showAddItemSheet = false },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
