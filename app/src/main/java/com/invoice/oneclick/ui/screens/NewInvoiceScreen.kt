package com.invoice.oneclick.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.invoice.oneclick.domain.model.Client
import com.invoice.oneclick.domain.model.Invoice
import com.invoice.oneclick.domain.model.InvoiceLineItem
import com.invoice.oneclick.domain.model.Item
import com.invoice.oneclick.domain.usecase.CalculateInvoiceTotalsUseCase
import com.invoice.oneclick.util.CurrencyFormatter
import com.invoice.oneclick.util.InvoiceDates
import com.invoice.oneclick.ui.theme.PillShape
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.ScreenBackgroundLight

/**
 * Screen 7 & 8 - New Invoice (Details & Summary flow)
 * Supports multi-client selection, multi-item selection with sticky bottom Done buttons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewInvoiceScreen(
    modifier: Modifier = Modifier,
    clientsList: List<Client> = emptyList(),
    itemsList: List<Item> = emptyList(),
    onSaveClient: (Client) -> Unit = {},
    onSaveItem: (Item) -> Unit = {},
    onSaveDraft: (Invoice, List<InvoiceLineItem>) -> Unit = { _, _ -> },
    onSaveAndProceed: (Invoice, List<InvoiceLineItem>) -> Unit = { _, _ -> },
    onBack: () -> Unit = {},
    currencyCode: String = "$",
    suggestedInvoiceNumber: String = "INV-0001",
    defaultTaxPercent: Double = 0.0,
    defaultNotes: String = "Payment due upon receipt.",
    existingInvoice: Invoice? = null,
    existingLineItems: List<InvoiceLineItem> = emptyList()
) {
    val currencySymbol = remember(currencyCode) { CurrencyFormatter.extractSymbol(currencyCode) }
    fun money(value: Double) = CurrencyFormatter.format(value, currencyCode)

    var invoiceNo by rememberSaveable { mutableStateOf(existingInvoice?.number ?: suggestedInvoiceNumber) }

    // Date states
    val initialIssueMillis = existingInvoice?.issueDate ?: System.currentTimeMillis()
    val todayFormatted = remember { InvoiceDates.format(System.currentTimeMillis()) }
    var issueDate by rememberSaveable { mutableStateOf(InvoiceDates.format(initialIssueMillis)) }
    var showIssueDatePicker by rememberSaveable { mutableStateOf(false) }

    var selectedDueOption by rememberSaveable {
        mutableStateOf(if (existingInvoice != null) InvoiceDates.dueOptionFor(existingInvoice.issueDate, existingInvoice.dueDate) else "7 days")
    } // "Today", "7 days", "Custom"
    var customDueDate by rememberSaveable { mutableStateOf(existingInvoice?.dueDate?.let { InvoiceDates.format(it) } ?: todayFormatted) }
    var showDueDatePicker by rememberSaveable { mutableStateOf(false) }

    // Saved with rememberSaveable (custom savers below) so rotation or the app being closed in the
    // background doesn't wipe a half-written invoice.
    var selectedClients by rememberSaveable(stateSaver = ClientListSaver) {
        mutableStateOf(
            if (existingInvoice == null) emptyList() else {
                val names = existingInvoice.clientNames.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                val byName = names.mapNotNull { name -> clientsList.firstOrNull { it.name == name } }
                byName.ifEmpty { clientsList.filter { it.id == existingInvoice.clientId } }
            }
        )
    }
    var showClientPicker by rememberSaveable { mutableStateOf(false) }
    var showAddClientSheet by rememberSaveable { mutableStateOf(false) }

    var lineItems by rememberSaveable(stateSaver = LineItemListSaver) {
        mutableStateOf(existingLineItems.mapIndexed { i, item -> item.copy(id = System.currentTimeMillis() + i) })
    }
    var showItemPicker by rememberSaveable { mutableStateOf(false) }
    var showAddItemSheet by rememberSaveable { mutableStateOf(false) }

    var discountPercent by rememberSaveable { mutableDoubleStateOf(existingInvoice?.discountPercent ?: 0.0) }
    var taxPercent by rememberSaveable { mutableDoubleStateOf(existingInvoice?.taxPercent ?: defaultTaxPercent) }
    var notes by rememberSaveable { mutableStateOf(existingInvoice?.notes ?: defaultNotes) }

    val calculateTotals = remember { CalculateInvoiceTotalsUseCase() }
    val calculation = calculateTotals(lineItems, discountPercent, taxPercent)

    fun buildInvoice(status: String): Invoice {
        val clientId = selectedClients.firstOrNull()?.id ?: 0L
        val namesJoined = selectedClients.joinToString(", ") { it.name }
        val issueMillis = InvoiceDates.parse(issueDate) ?: initialIssueMillis
        return Invoice(
            number = invoiceNo.trim().ifEmpty { suggestedInvoiceNumber },
            clientId = clientId,
            clientNames = namesJoined,
            issueDate = issueMillis,
            dueDate = InvoiceDates.dueDate(selectedDueOption, issueMillis, customDueDate),
            status = status,
            discountPercent = discountPercent,
            taxPercent = taxPercent,
            notes = notes,
            grandTotal = calculation.grandTotal
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackgroundLight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .padding(bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Invoice No & Issue Date (Clickable Date Picker)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = invoiceNo,
                    onValueChange = { invoiceNo = it },
                    label = { Text("Invoice no.") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryRed, focusedLabelColor = PrimaryRed),
                    shape = RoundedCornerShape(12.dp)
                )

                Box(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = issueDate,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Issue date") },
                        placeholder = { Text("DD/MM/YYYY") },
                        trailingIcon = {
                            IconButton(onClick = { showIssueDatePicker = true }) {
                                Icon(imageVector = Icons.Default.CalendarToday, contentDescription = "Select Date", tint = PrimaryRed)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showIssueDatePicker = true },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryRed, focusedLabelColor = PrimaryRed),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Due Date Option Chips (Today, 7 days, Custom)
            Column {
                Text(text = "Due date", fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val dueOptions = listOf("Today", "7 days", "Custom")
                    dueOptions.forEach { option ->
                        val selected = selectedDueOption == option
                        FilterChip(
                            selected = selected,
                            onClick = { selectedDueOption = option },
                            label = { Text(option) },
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

                if (selectedDueOption == "Custom") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = customDueDate,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Custom due date") },
                            placeholder = { Text("DD/MM/YYYY") },
                            trailingIcon = {
                                IconButton(onClick = { showDueDatePicker = true }) {
                                    Icon(imageVector = Icons.Default.CalendarToday, contentDescription = "Select Custom Due Date", tint = PrimaryRed)
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDueDatePicker = true },
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryRed, focusedLabelColor = PrimaryRed),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // BILL TO Section (Multiple Clients)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "BILL TO", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    TextButton(onClick = { showClientPicker = true }) {
                        Icon(imageVector = Icons.Default.PersonAdd, contentDescription = null, tint = PrimaryRed, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = if (selectedClients.isEmpty()) "Select clients" else "Manage clients", color = PrimaryRed, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (selectedClients.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "No clients selected. Tap 'Select clients' above.", color = Color.Gray, fontSize = 13.sp)
                        }
                    }
                } else {
                    selectedClients.forEachIndexed { index, client ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFEBEE)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = client.name.take(2).uppercase(),
                                        color = PrimaryRed,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = client.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.Black)
                                    if (client.phone.isNotEmpty()) {
                                        Text(text = client.phone, fontSize = 12.sp, color = Color.Gray)
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        selectedClients = selectedClients.toMutableList().also { it.removeAt(index) }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Remove client", tint = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }

            // ITEMS Section
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "ITEMS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    TextButton(onClick = { showItemPicker = true }) {
                        Text(text = "+ Select items", color = PrimaryRed, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (lineItems.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "No items added yet. Tap + Select items above.", color = Color.Gray, fontSize = 13.sp)
                        }
                    }
                } else {
                    lineItems.forEachIndexed { index, item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = item.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
                                    IconButton(
                                        onClick = {
                                            lineItems = lineItems.toMutableList().also { it.removeAt(index) }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DecimalTextField(
                                        value = item.unitPrice,
                                        stateKey = item.id,
                                        onValueChange = { p ->
                                            lineItems = lineItems.map { if (it.id == item.id) it.copy(unitPrice = p) else it }
                                        },
                                        label = "Unit price",
                                        prefix = "$currencySymbol ",
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                if (item.qty > 1) {
                                                    lineItems = lineItems.toMutableList().also {
                                                        it[index] = item.copy(qty = item.qty - 1)
                                                    }
                                                }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.Remove, contentDescription = "Decrease")
                                        }
                                        Text(text = "${item.qty}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        IconButton(
                                            onClick = {
                                                lineItems = lineItems.toMutableList().also {
                                                    it[index] = item.copy(qty = item.qty + 1)
                                                }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.Add, contentDescription = "Increase")
                                        }
                                    }

                                    Text(
                                        text = money(item.total),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color.Black
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Summary Section Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DecimalTextField(
                    value = discountPercent,
                    stateKey = "discount",
                    onValueChange = { discountPercent = it.coerceIn(0.0, 100.0) },
                    label = "Discount (%)",
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )

                DecimalTextField(
                    value = taxPercent,
                    stateKey = "tax",
                    onValueChange = { taxPercent = it.coerceAtLeast(0.0) },
                    label = "Tax (%)",
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                minLines = 2
            )

            // Red-outlined Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, PrimaryRed)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NewInvoiceSummaryRow("Subtotal", money(calculation.subtotal), Color.Black)
                    if (calculation.discountAmount > 0) {
                        NewInvoiceSummaryRow("Discount (${CurrencyFormatter.formatPercent(calculation.discountPercent)}%)", "- " + money(calculation.discountAmount), PrimaryRed)
                    }
                    if (calculation.taxAmount > 0) {
                        NewInvoiceSummaryRow("Tax (${CurrencyFormatter.formatPercent(calculation.taxPercent)}%)", "- " + money(calculation.taxAmount), PrimaryRed)
                    }

                    Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Color(0xFFDDDDDD)))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Grand total", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.Black, maxLines = 1)
                        Text(text = money(calculation.grandTotal), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PrimaryRed, maxLines = 1)
                    }
                }
            }
        }

        // Sticky bottom bar
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Grand total", fontSize = 11.sp, color = Color.Gray, maxLines = 1)
                        Text(
                            text = money(calculation.grandTotal),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryRed,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            onSaveDraft(buildInvoice("DRAFT"), lineItems)
                        },
                        modifier = Modifier.heightIn(min = 44.dp),
                        shape = PillShape
                    ) {
                        Text("Draft", color = PrimaryRed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Button(
                        onClick = {
                            onSaveAndProceed(buildInvoice("UNPAID"), lineItems)
                        },
                        modifier = Modifier.heightIn(min = 44.dp),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                    ) {
                        Text("Choose template", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    // Material 3 DatePickerDialog for Issue Date
    if (showIssueDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showIssueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val selectedMillis = datePickerState.selectedDateMillis
                    if (selectedMillis != null) {
                        issueDate = InvoiceDates.formatPickerDate(selectedMillis)
                    }
                    showIssueDatePicker = false
                }) {
                    Text("OK", color = PrimaryRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showIssueDatePicker = false }) {
                    Text("Cancel", color = PrimaryRed)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Material 3 DatePickerDialog for Custom Due Date
    if (showDueDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val selectedMillis = datePickerState.selectedDateMillis
                    if (selectedMillis != null) {
                        customDueDate = InvoiceDates.formatPickerDate(selectedMillis)
                    }
                    showDueDatePicker = false
                }) {
                    Text("OK", color = PrimaryRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) {
                    Text("Cancel", color = PrimaryRed)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Client Picker Sheet (Multiple Selection with Sticky Done Button)
    if (showClientPicker) {
        ClientPickerSheet(
            clients = clientsList,
            initiallySelected = selectedClients,
            onSaveSelection = { clients -> selectedClients = clients },
            onAddNewClient = { showAddClientSheet = true },
            onDismiss = { showClientPicker = false }
        )
    }

    // Add Client Dialog
    if (showAddClientSheet) {
        AddClientSheet(
            onDismiss = { showAddClientSheet = false },
            onSaveClient = { name, phone, email, address ->
                showAddClientSheet = false
                val newClient = Client(name = name, phone = phone, email = email, address = address)
                onSaveClient(newClient)
                selectedClients = selectedClients + newClient
            }
        )
    }

    // Item Picker Sheet (Multiple Selection with Sticky Done Button)
    if (showItemPicker) {
        ItemPickerSheet(
            items = itemsList,
            currencyCode = currencyCode,
            onSaveSelection = { selectedItems ->
                val newLines = selectedItems.map { item ->
                    InvoiceLineItem(
                        id = System.currentTimeMillis() + item.id,
                        name = item.name,
                        unitPrice = item.defaultPrice,
                        qty = 1
                    )
                }
                lineItems = lineItems + newLines
            },
            onAddNewItem = { showAddItemSheet = true },
            onDismiss = { showItemPicker = false }
        )
    }

    // Add Item Dialog
    if (showAddItemSheet) {
        AddItemSheet(
            onDismiss = { showAddItemSheet = false },
            onSaveItem = { name, price, unit ->
                showAddItemSheet = false
                val newItem = Item(name = name, defaultPrice = price, unit = unit)
                onSaveItem(newItem)
                val lineItem = InvoiceLineItem(
                    id = System.currentTimeMillis(),
                    name = newItem.name,
                    unitPrice = newItem.defaultPrice,
                    qty = 1
                )
                lineItems = lineItems + lineItem
            }
        )
    }
}

@Composable
fun NewInvoiceSummaryRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 14.sp, color = Color.DarkGray, maxLines = 1, modifier = Modifier.weight(1f))
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = valueColor, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientPickerSheet(
    clients: List<Client>,
    initiallySelected: List<Client>,
    onSaveSelection: (List<Client>) -> Unit,
    onAddNewClient: () -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var tempSelected by remember { mutableStateOf(initiallySelected.toSet()) }
    val filtered = clients.filter { it.name.contains(searchQuery, ignoreCase = true) || it.phone.contains(searchQuery) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color.White) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Select Clients", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                TextButton(onClick = {
                    onDismiss()
                    onAddNewClient()
                }) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = PrimaryRed)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "New Client", color = PrimaryRed, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search clients") },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No clients found. Tap + New Client above to add one.", color = Color.Gray, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(filtered) { client ->
                        val isSelected = tempSelected.any { it.id == client.id }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    tempSelected = if (isSelected) {
                                        tempSelected.filter { it.id != client.id }.toSet()
                                    } else {
                                        tempSelected + client
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) Color(0xFFFFEBEE) else Color(0xFFF8F9FA)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        tempSelected = if (checked) {
                                            tempSelected + client
                                        } else {
                                            tempSelected.filter { it.id != client.id }.toSet()
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = PrimaryRed)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = client.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    if (client.phone.isNotEmpty()) {
                                        Text(text = client.phone, fontSize = 12.sp, color = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sticky Bottom Done Button
            Button(
                onClick = {
                    onSaveSelection(tempSelected.toList())
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
            ) {
                Text("Done (${tempSelected.size} selected)", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemPickerSheet(
    items: List<Item>,
    onSaveSelection: (List<Item>) -> Unit,
    onAddNewItem: () -> Unit,
    onDismiss: () -> Unit,
    currencyCode: String = "$"
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var tempSelected by remember { mutableStateOf(setOf<Item>()) }
    val filtered = items.filter { it.name.contains(searchQuery, ignoreCase = true) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color.White) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Select Items", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                TextButton(onClick = {
                    onDismiss()
                    onAddNewItem()
                }) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = PrimaryRed)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "New Item", color = PrimaryRed, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search items") },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No saved items found. Tap + New Item above to add one.", color = Color.Gray, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(filtered) { item ->
                        val isSelected = tempSelected.any { it.id == item.id }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    tempSelected = if (isSelected) {
                                        tempSelected.filter { it.id != item.id }.toSet()
                                    } else {
                                        tempSelected + item
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) Color(0xFFFFEBEE) else Color(0xFFF8F9FA)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        tempSelected = if (checked) {
                                            tempSelected + item
                                        } else {
                                            tempSelected.filter { it.id != item.id }.toSet()
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = PrimaryRed)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = item.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(text = item.unit, fontSize = 12.sp, color = Color.Gray)
                                }
                                Text(
                                    text = CurrencyFormatter.format(item.defaultPrice, currencyCode),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = PrimaryRed
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sticky Bottom Done Button
            Button(
                onClick = {
                    onSaveSelection(tempSelected.toList())
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
            ) {
                Text("Done (${tempSelected.size} selected)", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Number field that keeps what the user typed (e.g. "12." or "0.5") instead of
 * reformatting on every keystroke, and reports the parsed value.
 */
@Composable
fun DecimalTextField(
    value: Double,
    stateKey: Any,
    onValueChange: (Double) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(12.dp)
) {
    var text by remember(stateKey) {
        mutableStateOf(if (value == 0.0) "" else CurrencyFormatter.formatPercent(value))
    }
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            val cleaned = input.replace(',', '.')
            if (cleaned.isEmpty() || cleaned.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))) {
                text = cleaned
                onValueChange(cleaned.toDoubleOrNull() ?: 0.0)
            }
        },
        label = { Text(label) },
        prefix = if (prefix != null) { { Text(prefix) } } else null,
        singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
        modifier = modifier,
        shape = shape
    )
}

/** Saves the invoice's line items as plain values so they survive rotation and process death. */
private val LineItemListSaver = listSaver<List<InvoiceLineItem>, Any>(
    save = { items -> items.flatMap { listOf(it.id, it.invoiceId, it.name, it.unitPrice, it.qty) } },
    restore = { values ->
        values.chunked(5).map {
            InvoiceLineItem(
                id = it[0] as Long,
                invoiceId = it[1] as Long,
                name = it[2] as String,
                unitPrice = it[3] as Double,
                qty = it[4] as Int
            )
        }
    }
)

/** Saves the selected clients as plain values. */
private val ClientListSaver = listSaver<List<Client>, Any>(
    save = { clients -> clients.flatMap { listOf(it.id, it.name, it.phone, it.email, it.address) } },
    restore = { values ->
        values.chunked(5).map {
            Client(
                id = it[0] as Long,
                name = it[1] as String,
                phone = it[2] as String,
                email = it[3] as String,
                address = it[4] as String
            )
        }
    }
)
