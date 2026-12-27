package com.invoice.oneclick.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.invoice.oneclick.data.local.AppDatabase
import com.invoice.oneclick.data.repository.BusinessProfileRepository
import com.invoice.oneclick.data.repository.ClientRepository
import com.invoice.oneclick.data.repository.InvoiceRepository
import com.invoice.oneclick.domain.model.Client
import com.invoice.oneclick.domain.model.Payment
import com.invoice.oneclick.ui.theme.PaidGreenText
import com.invoice.oneclick.ui.theme.PillShape
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.ScreenBackgroundLight
import com.invoice.oneclick.util.AppAnalytics
import com.invoice.oneclick.util.CurrencyFormatter
import com.invoice.oneclick.util.InvoiceStatus
import com.invoice.oneclick.util.toStyle
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Screen 11 - Invoice Details
 * Balance due, payments received, items, and actions: Send on WhatsApp, Record payment,
 * Choose template, Edit invoice.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceDetailsScreen(
    invoiceId: String,
    onEditInvoice: (String) -> Unit = {},
    onChooseTemplate: (String) -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { AppDatabase.getDatabase(context.applicationContext) }
    val invoiceRepo = remember { InvoiceRepository(db.invoiceDao()) }
    val clientRepo = remember { ClientRepository(db.clientDao()) }
    val id = invoiceId.toLongOrNull() ?: 0L

    // Live, so a recorded payment updates the balance straight away.
    val invoice by remember(id) { invoiceRepo.observeInvoice(id) }.collectAsState(initial = null)
    val payments by remember(id) { invoiceRepo.getPaymentsForInvoice(id) }.collectAsState(initial = emptyList())
    val lineItems by remember(id) { invoiceRepo.getLineItemsForInvoice(id) }.collectAsState(initial = emptyList())

    var client by remember { mutableStateOf<Client?>(null) }
    val businessRepo = remember { BusinessProfileRepository(db.businessProfileDao()) }
    val business by businessRepo.businessProfile.collectAsState(initial = null)
    val currencyCode = business?.currencyCode ?: "$"
    fun money(value: Double) = CurrencyFormatter.format(value, currencyCode)

    LaunchedEffect(invoice?.clientId) {
        invoice?.let { client = clientRepo.getClientById(it.clientId) }
    }

    var showPaymentDialog by remember { mutableStateOf(false) }
    var paymentToDelete by remember { mutableStateOf<Payment?>(null) }

    val currentInvoice = invoice
    val status = currentInvoice?.getComputedStatus() ?: InvoiceStatus.UNPAID
    val statusStyle = status.toStyle()
    val grandTotal = currentInvoice?.grandTotal ?: 0.0
    val amountPaid = currentInvoice?.amountPaid ?: 0.0
    val balanceDue = currentInvoice?.balanceDue ?: 0.0
    val canRecordPayment = currentInvoice != null && status != InvoiceStatus.DRAFT && balanceDue > 0.0

    val clientDisplayName = when {
        currentInvoice?.clientNames?.isNotBlank() == true -> currentInvoice.clientNames
        client != null -> client?.name ?: "No client assigned"
        else -> "No client assigned"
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
                .padding(bottom = 230.dp), // space for the bottom actions
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Balance card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (amountPaid > 0.0) "Balance due" else "Amount due",
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                        Box(
                            modifier = Modifier
                                .background(statusStyle.backgroundColor, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(text = statusStyle.label, color = statusStyle.textColor, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = money(if (amountPaid > 0.0) balanceDue else grandTotal),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (status == InvoiceStatus.PAID) PaidGreenText else PrimaryRed
                    )

                    if (amountPaid > 0.0 && grandTotal > 0.0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (amountPaid / grandTotal).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = PaidGreenText,
                            trackColor = Color(0xFFEEEEEE)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Paid ${money(amountPaid)} of ${money(grandTotal)}",
                            fontSize = 13.sp,
                            color = Color.DarkGray
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Invoice #${currentInvoice?.number ?: "INV-0001"}",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                }
            }

            // Client card (supports multiple client names)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFEBEE)),
                        contentAlignment = Alignment.Center
                    ) {
                        val initial = clientDisplayName.take(2).uppercase()
                        Text(text = initial, color = PrimaryRed, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = clientDisplayName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
                        if (client?.phone?.isNotEmpty() == true) {
                            Text(text = client?.phone.orEmpty(), fontSize = 13.sp, color = Color.Gray)
                        }
                    }
                }
            }

            // Payments card
            if (status != InvoiceStatus.DRAFT) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "PAYMENTS", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(8.dp))
                        if (payments.isEmpty()) {
                            Text(text = "No payments recorded yet.", fontSize = 13.sp, color = Color.Gray)
                        } else {
                            payments.forEach { payment ->
                                PaymentRow(
                                    date = paymentDate(payment.paidAt),
                                    note = payment.note,
                                    amount = money(payment.amount),
                                    onDelete = { paymentToDelete = payment }
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Color(0xFFEEEEEE)))
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = "Total paid", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color.Black)
                                Text(text = money(amountPaid), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PaidGreenText)
                            }
                        }
                    }
                }
            }

            // Items card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "ITEMS", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (lineItems.isEmpty()) {
                        Text(text = "No items in this invoice.", fontSize = 13.sp, color = Color.Gray)
                    } else {
                        lineItems.forEach { item ->
                            ItemDetailRow(item.name, "${item.qty} × ${money(item.unitPrice)}", money(item.total))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Color(0xFFEEEEEE)))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Grand total", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.Black)
                        Text(text = money(grandTotal), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = PrimaryRed)
                    }
                    if (amountPaid > 0.0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "Amount paid", fontSize = 14.sp, color = Color.DarkGray)
                            Text(text = "- " + money(amountPaid), fontSize = 14.sp, color = Color.DarkGray)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "Balance due", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
                            Text(text = money(balanceDue), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrimaryRed)
                        }
                    }
                }
            }
        }

        // Bottom actions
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WhatsAppSendButton(invoiceId = id, enabled = currentInvoice != null)

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (canRecordPayment) {
                            Button(
                                onClick = { showPaymentDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = PillShape,
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                            ) {
                                Text("Record payment", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                        OutlinedButton(
                            onClick = { onChooseTemplate(invoiceId) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = PillShape,
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text("Choose template", color = PrimaryRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = { onEditInvoice(invoiceId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = PillShape
                    ) {
                        Text("Edit invoice", color = PrimaryRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    if (showPaymentDialog && currentInvoice != null) {
        RecordPaymentDialog(
            balanceDue = balanceDue,
            currencyCode = currencyCode,
            onDismiss = { showPaymentDialog = false },
            onSave = { amount, note ->
                showPaymentDialog = false
                scope.launch {
                    invoiceRepo.addPayment(Payment(invoiceId = currentInvoice.id, amount = amount, note = note))
                    AppAnalytics.paymentRecorded(if (amount >= balanceDue - 0.005) "full" else "partial")
                }
            }
        )
    }

    paymentToDelete?.let { payment ->
        AlertDialog(
            onDismissRequest = { paymentToDelete = null },
            title = { Text("Delete this payment?", fontWeight = FontWeight.Bold) },
            text = { Text("${money(payment.amount)} on ${paymentDate(payment.paidAt)} will be removed and the balance goes back up.") },
            confirmButton = {
                Button(
                    onClick = {
                        paymentToDelete = null
                        scope.launch { invoiceRepo.deletePayment(payment.id) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                    shape = PillShape
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = {
                OutlinedButton(onClick = { paymentToDelete = null }, shape = PillShape) {
                    Text("Cancel", color = PrimaryRed)
                }
            }
        )
    }
}

private fun paymentDate(millis: Long): String = SimpleDateFormat("dd MMM yyyy", Locale.US).format(millis)

@Composable
private fun PaymentRow(date: String, note: String, amount: String, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Payments, contentDescription = null, tint = PaidGreenText, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = date, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = Color.Black)
            if (note.isNotBlank()) Text(text = note, fontSize = 12.sp, color = Color.Gray)
        }
        Text(text = amount, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PaidGreenText)
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Delete payment", tint = Color.Gray, modifier = Modifier.size(20.dp))
        }
    }
}

/** Amount (pre-filled with the balance) and an optional note such as "Cash" or "Bank transfer". */
@Composable
private fun RecordPaymentDialog(
    balanceDue: Double,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (amount: Double, note: String) -> Unit
) {
    val symbol = CurrencyFormatter.extractSymbol(currencyCode)
    var amountText by remember { mutableStateOf(plainAmount(balanceDue)) }
    var note by remember { mutableStateOf("") }
    val amount = amountText.toDoubleOrNull()
    val error = when {
        amountText.isBlank() -> null
        amount == null || amount <= 0.0 -> "Enter an amount above 0"
        amount > balanceDue + 0.005 -> "That's more than the balance due (${CurrencyFormatter.format(balanceDue, currencyCode)})"
        else -> null
    }
    val valid = amount != null && amount > 0.0 && error == null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record payment", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Balance due: ${CurrencyFormatter.format(balanceDue, currencyCode)}",
                    fontSize = 14.sp,
                    color = Color.DarkGray
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || (input.all { it.isDigit() || it == '.' } && input.count { it == '.' } <= 1 && input.length <= 12)) {
                            amountText = input
                        }
                    },
                    label = { Text("Amount received") },
                    prefix = { Text("$symbol ") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryRed, focusedLabelColor = PrimaryRed),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 60) note = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("Cash, bank transfer…") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryRed, focusedLabelColor = PrimaryRed),
                    shape = RoundedCornerShape(12.dp)
                )
                TextButton(onClick = { amountText = plainAmount(balanceDue) }) {
                    Text("Paid in full", color = PrimaryRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { amount?.let { onSave(it, note.trim()) } },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                shape = PillShape
            ) { Text("Save", color = Color.White) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = PillShape) { Text("Cancel", color = PrimaryRed) }
        }
    )
}

/** 1500.0 -> "1500", 99.5 -> "99.50", for the editable amount field. */
internal fun plainAmount(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.2f", value)

@Composable
fun ItemDetailRow(name: String, desc: String, price: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = name, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = Color.Black)
            Text(text = desc, fontSize = 12.sp, color = Color.Gray)
        }
        Text(text = price, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color.Black)
    }
}
