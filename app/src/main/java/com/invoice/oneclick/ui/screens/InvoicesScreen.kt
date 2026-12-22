package com.invoice.oneclick.ui.screens

import com.invoice.oneclick.util.CurrencyFormatter

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.invoice.oneclick.domain.model.Client
import com.invoice.oneclick.domain.model.Invoice
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.ScreenBackgroundLight
import com.invoice.oneclick.util.InvoiceStatus
import com.invoice.oneclick.util.toStyle

data class InvoiceCardUiModel(
    val id: String,
    val number: String,
    val clientName: String,
    val formattedAmount: String,
    val dateText: String,
    val status: InvoiceStatus
)

/**
 * Screen 2 - Invoices (tab)
 * Summary cards, search bar, filter chips, and swipeable invoice cards.
 * Real-time summary statistics for Total Unpaid and Paid this Month.
 */
@Composable
fun InvoicesScreen(
    modifier: Modifier = Modifier,
    currencySymbol: String = "$",
    invoices: List<Invoice> = emptyList(),
    clientsList: List<Client> = emptyList(),
    onInvoiceClick: (String) -> Unit = {},
    onNewInvoiceClick: () -> Unit = {},
    onMarkAsPaid: (String) -> Unit = {},
    onDeleteInvoice: (String) -> Unit = {},
    businessName: String = "",
    onAddClientClick: () -> Unit = {},
    onItemsClick: () -> Unit = {}
) {
    var selectedFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    val filters = listOf("All", "Draft", "Unpaid", "Paid", "Overdue")

    val paidInvoices = invoices.filter { it.getComputedStatus() == InvoiceStatus.PAID }
    val monthStart = remember {
        java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_MONTH, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val paidThisMonth = paidInvoices.filter { (it.paidAt ?: it.createdAt) >= monthStart }
    val unpaidInvoices = invoices.filter { it.getComputedStatus() == InvoiceStatus.UNPAID || it.getComputedStatus() == InvoiceStatus.OVERDUE }

    val totalUnpaidAmount = CurrencyFormatter.formatNumber(unpaidInvoices.sumOf { it.grandTotal }, currencySymbol)
    val totalPaidAmount = CurrencyFormatter.formatNumber(paidThisMonth.sumOf { it.grandTotal }, currencySymbol)

    val invoiceCardModels = invoices.map { inv ->
        val status = inv.getComputedStatus()
        val client = clientsList.find { it.id == inv.clientId }
        val displayName = if (inv.clientNames.isNotBlank()) inv.clientNames else (client?.name ?: "Client #${inv.clientId}")
        InvoiceCardUiModel(
            id = inv.id.toString(),
            number = inv.number.ifEmpty { "INV-0001" },
            clientName = displayName,
            formattedAmount = "$currencySymbol ${CurrencyFormatter.formatNumber(inv.grandTotal, currencySymbol)}",
            dateText = inv.dueDate?.let { "Due " + java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.US).format(it) }
                ?: ("Created " + java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.US).format(inv.createdAt)),
            status = status
        )
    }

    val filteredInvoices = invoiceCardModels.filter { invoice ->
        val matchesSearch = invoice.number.contains(searchQuery, true) || invoice.clientName.contains(searchQuery, true)
        val matchesFilter = when (selectedFilter) {
            "Draft" -> invoice.status == InvoiceStatus.DRAFT
            "Unpaid" -> invoice.status == InvoiceStatus.UNPAID
            "Paid" -> invoice.status == InvoiceStatus.PAID
            "Overdue" -> invoice.status == InvoiceStatus.OVERDUE
            else -> true
        }
        matchesSearch && matchesFilter
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackgroundLight)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            // Curved welcome header that continues the red top bar
            item(key = "hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PrimaryRed, RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                        .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 28.dp)
                ) {
                    Text(text = "Welcome", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        text = businessName.ifBlank { "Simple & clean invoices" },
                        fontSize = 15.sp,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Summary Cards Row
            item(key = "summary") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryCard(
                        title = "Total unpaid",
                        amount = "$currencySymbol $totalUnpaidAmount",
                        amountColor = PrimaryRed,
                        caption = invoiceCount(unpaidInvoices.size),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = "Paid this month",
                        amount = "$currencySymbol $totalPaidAmount",
                        amountColor = Color(0xFF2E7D32),
                        caption = invoiceCount(paidThisMonth.size),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "actions_title") { SectionTitle("Quick Actions") }

            item(key = "action_create") {
                QuickActionCard(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "Create Invoice",
                    subtitle = "Client, items and template in one go",
                    onClick = onNewInvoiceClick,
                    showChevron = true,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            item(key = "action_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionCard(
                        icon = Icons.Default.PersonAdd,
                        title = "Add Client",
                        subtitle = "New customer",
                        onClick = onAddClientClick,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionCard(
                        icon = Icons.Default.Inventory2,
                        title = "Items",
                        subtitle = "Your services",
                        onClick = onItemsClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "recent_title") { SectionTitle("Recent Invoices") }

            // Search Field
            item(key = "search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search invoices or clients", color = Color.Gray) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryRed,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )
            }

            // Filter Chips
            item(key = "filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filters.forEach { filter ->
                        val selected = selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFFFEBEE),
                                selectedLabelColor = PrimaryRed,
                                containerColor = Color.White,
                                labelColor = Color.DarkGray
                            ),
                            border = null,
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }
            }

            if (filteredInvoices.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = if (invoices.isEmpty()) "No invoices yet. Tap Create Invoice to make your first one." else "No invoices match this search.",
                        color = Color.Gray,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp)
                    )
                }
            } else {
                items(filteredInvoices, key = { it.id }) { invoice ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SwipeableInvoiceCard(
                            invoice = invoice,
                            onClick = { onInvoiceClick(invoice.id) },
                            onMarkAsPaid = { onMarkAsPaid(invoice.id) },
                            onDelete = { onDeleteInvoice(invoice.id) }
                        )
                    }
                }
            }
        }

        com.invoice.oneclick.ads.AdaptiveBanner()
    }
}

private fun invoiceCount(n: Int) = if (n == 1) "1 invoice" else "$n invoices"

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = Color.Black,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 2.dp)
    )
}

@Composable
private fun SummaryCard(title: String, amount: String, amountColor: Color, caption: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 12.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = amount, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = amountColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = caption, fontSize = 11.sp, color = Color.Gray)
        }
    }
}

/** White rounded action card with a red icon, in the style of the reference home screen. */
@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showChevron: Boolean = false
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (showChevron) 20.dp else 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = PrimaryRed, modifier = Modifier.size(if (showChevron) 32.dp else 28.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontSize = if (showChevron) 17.sp else 15.sp, fontWeight = FontWeight.Bold, color = Color.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = subtitle, fontSize = 12.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (showChevron) {
                Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.LightGray)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableInvoiceCard(
    invoice: InvoiceCardUiModel,
    onClick: () -> Unit,
    onMarkAsPaid: () -> Unit,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { dismissValue ->
            when (dismissValue) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onMarkAsPaid()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                    true
                }
                else -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val color = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Color(0xFF2E7D32) // Green for Paid
                SwipeToDismissBoxValue.EndToStart -> PrimaryRed // Red for Delete
                else -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color, RoundedCornerShape(14.dp))
                    .padding(horizontal = 20.dp),
                contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = "Paid", tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Paid", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
                    }
                }
            }
        }
    ) {
        InvoiceCard(invoice = invoice, onClick = onClick)
    }
}

@Composable
fun InvoiceCard(
    invoice: InvoiceCardUiModel,
    onClick: () -> Unit
) {
    val style = invoice.status.toStyle()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = invoice.number,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color.Black
                )
                Text(
                    text = invoice.formattedAmount,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color.Black
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = invoice.clientName,
                    fontSize = 14.sp,
                    color = Color.DarkGray
                )

                Box(
                    modifier = Modifier
                        .background(style.backgroundColor, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = style.label,
                        color = style.textColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }

            if (invoice.dateText.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = invoice.dateText,
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
    }
}
