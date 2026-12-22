package com.invoice.oneclick.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.graphics.vector.ImageVector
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

/**
 * Main App Scaffold with Crimson Red TopAppBar, custom frosted pill header action buttons ("New Invoice", "Add Client", "Add Item") with circular plus icon.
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
    var showAddItemSheet by remember { mutableStateOf(false) }

    val screenTitle = when {
        currentRoute.startsWith("invoices") -> stringResource(R.string.app_name)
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
                    Text(
                        text = screenTitle,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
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
                        HeaderPillButton(
                            label = "New Invoice",
                            onClick = { navController.navigate(NavRoutes.NewInvoice.createRoute()) }
                        )
                    } else if (currentRoute == NavRoutes.Clients.route) {
                        HeaderPillButton(
                            label = "Add Client",
                            leadingIcon = Icons.Default.Person,
                            onClick = { navController.navigate(NavRoutes.AddClientSheet.route) }
                        )
                    } else if (currentRoute == NavRoutes.Items.route) {
                        HeaderPillButton(
                            label = "Add Item",
                            leadingIcon = Icons.Default.Inventory2,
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

/** Colors taken from the pill design Huzaifa sent (light peach pill, dark brown text and round + button). */
private val PillContainer = Color(0xFFFFE9CC)
private val PillContent = Color(0xFF7A5418)

@Composable
fun HeaderPillButton(
    label: String,
    onClick: () -> Unit,
    leadingIcon: ImageVector = Icons.Default.Bolt
) {
    Surface(
        shape = PillShape,
        color = PillContainer,
        modifier = Modifier
            .padding(end = 12.dp)
            .clip(PillShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = PillContent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = PillContent,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .padding(start = 2.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(PillContent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
