package com.invoice.oneclick.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.invoice.oneclick.R
import com.invoice.oneclick.ui.theme.PillShape
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.util.NotificationDeepLink

/**
 * Main App Scaffold with Crimson Red TopAppBar, Notification bell icon (opens the reminders list), header pill action buttons, and zero bottom FABs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    navController: NavHostController,
    startDestination: String,
    widthSizeClass: WindowWidthSizeClass,
    pendingDeepLink: NotificationDeepLink? = null,
    onDeepLinkHandled: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: NavRoutes.Invoices.route

    val isTopLevelDestination = topLevelDestinations.any { it.route == currentRoute }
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
        currentRoute.startsWith("notifications") -> "Notifications"
        currentRoute.startsWith("privacy_policy") -> "Privacy Policy"
        else -> stringResource(R.string.app_name)
    }

    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact
    // Onboarding draws its own red header and pinned button, so it has no top bar and handles the
    // status bar, navigation bar and keyboard insets itself.
    val isOnboarding = currentRoute == NavRoutes.Onboarding.route

    Scaffold(
        topBar = {
            if (!isOnboarding) TopAppBar(
                title = {
                    Text(
                        text = screenTitle,
                        color = Color.White
                    )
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
                        // The permission is asked once, right after business setup. The bell just opens the list;
                        // that screen offers to turn notifications on if they are off.
                        IconButton(onClick = {
                            navController.navigate(NavRoutes.Notifications.route) { launchSingleTop = true }
                        }) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = Color.White
                            )
                        }

                        HeaderPillButton(
                            label = "New Invoice",
                            onClick = { navController.navigate(NavRoutes.NewInvoice.createRoute()) }
                        )
                    } else if (currentRoute == NavRoutes.Clients.route) {
                        HeaderPillButton(
                            label = "Add Client",
                            onClick = { navController.navigate(NavRoutes.AddClientSheet.route) }
                        )
                    } else if (currentRoute == NavRoutes.Items.route) {
                        HeaderPillButton(
                            label = "Add Item",
                            onClick = { showAddItemSheet = true }
                        )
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
        val layoutDirection = LocalLayoutDirection.current
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    if (isOnboarding) {
                        PaddingValues(
                            start = innerPadding.calculateStartPadding(layoutDirection),
                            end = innerPadding.calculateEndPadding(layoutDirection)
                        )
                    } else {
                        innerPadding
                    }
                )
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
                pendingDeepLink = pendingDeepLink,
                onDeepLinkHandled = onDeepLinkHandled,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun HeaderPillButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = PillShape,
        color = Color.White.copy(alpha = 0.2f),
        modifier = Modifier
            .padding(end = 12.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add",
                    tint = PrimaryRed,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
