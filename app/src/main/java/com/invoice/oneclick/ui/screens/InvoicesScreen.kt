package com.invoice.oneclick.ui.screens

import com.invoice.oneclick.util.CurrencyFormatter

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.graphics.Color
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
    onDeleteInvoice: (String) -> Unit = {}
) {
    var selectedFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    val filters = listOf("All", "Draft", "Unpaid", "Paid", "Overdue")

    val paidInvoices = invoices.filter { it.getComputedStatus() == InvoiceStatus.PAID }
    val unpaidInvoices = invoices.filter { it.getComputedStatus() == InvoiceStatus.UNPAID || it.getComputedStatus() == InvoiceStatus.OVERDUE }

    val totalUnpaidAmount = CurrencyFormatter.formatNumber(unpaidInvoices.sumOf { it.grandTotal }, currencySymbol)
    val totalPaidAmount = CurrencyFormatter.formatNumber(paidInvoices.sumOf { it.grandTotal }, currencySymbol)

    val invoiceCardModels = invoices.map { inv ->
        val status = inv.getComputedStatus()
        val client = clientsList.find { it.id == inv.clientId }
        val displayName = if (inv.clientNames.isNotBlank()) inv.clientNames else (client?.name ?: "Client #${inv.clientId}")
        InvoiceCardUiModel(
            id = inv.id.toString(),
            number = inv.number.ifEmpty { "INV-0001" },
            clientName = displayName,
            formattedAmount = "$currencySymbol ${CurrencyFormatter.formatNumber(inv.grandTotal, currencySymbol)}",
            dateText = "Created",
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackgroundLight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Summary Cards Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "Total unpaid", fontSize = 12.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "$currencySymbol $totalUnpaidAmount", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PrimaryRed)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = "${unpaidInvoices.size} invoices", fontSize = 11.sp, color = Color.Gray)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "Paid this month", fontSize = 12.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "$currencySymbol $totalPaidAmount", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = "${paidInvoices.size} invoices", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Search Field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search invoices or clients", color = Color.Gray) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryRed,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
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

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredInvoices.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "No invoices yet. Tap + New Invoice in header to start.", color = Color.Gray, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredInvoices, key = { it.id }) { invoice ->
                        SwipeableInvoiceCard(
                            invoice = invoice,
                            onClick = { onInvoiceClick(invoice.id) },
                            onMarkAsPaid = { onMarkAsPaid(invoice.id) },
                            onDelete = { onDeleteInvoice(invoice.id) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            com.invoice.oneclick.ads.AdaptiveBanner()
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
