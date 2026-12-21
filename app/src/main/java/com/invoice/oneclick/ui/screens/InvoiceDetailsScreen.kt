package com.invoice.oneclick.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.invoice.oneclick.data.local.AppDatabase
import com.invoice.oneclick.data.repository.BusinessProfileRepository
import com.invoice.oneclick.data.repository.ClientRepository
import com.invoice.oneclick.util.CurrencyFormatter
import com.invoice.oneclick.data.repository.InvoiceRepository
import com.invoice.oneclick.domain.model.Client
import com.invoice.oneclick.domain.model.Invoice
import com.invoice.oneclick.ui.theme.PillShape
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.ScreenBackgroundLight
import com.invoice.oneclick.util.InvoiceStatus
import com.invoice.oneclick.util.toStyle

/**
 * Screen 11 - Invoice Details
 * Detailed invoice overview with vertically stacked bottom action buttons for responsive fitting.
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
    val db = remember { AppDatabase.getDatabase(context.applicationContext) }
    val invoiceRepo = remember { InvoiceRepository(db.invoiceDao()) }
    val clientRepo = remember { ClientRepository(db.clientDao()) }

    var invoice by remember { mutableStateOf<Invoice?>(null) }
    var client by remember { mutableStateOf<Client?>(null) }
    val businessRepo = remember { BusinessProfileRepository(db.businessProfileDao()) }
    val business by businessRepo.businessProfile.collectAsState(initial = null)
    val currencyCode = business?.currencyCode ?: "$"
    fun money(value: Double) = CurrencyFormatter.format(value, currencyCode)

    LaunchedEffect(invoiceId) {
        val id = invoiceId.toLongOrNull() ?: 0L
        val inv = invoiceRepo.getInvoiceById(id)
        invoice = inv
        if (inv != null) {
            client = clientRepo.getClientById(inv.clientId)
        }
    }

    val lineItemsFlow = remember(invoiceId) {
        invoiceRepo.getLineItemsForInvoice(invoiceId.toLongOrNull() ?: 0L)
    }
    val lineItems by lineItemsFlow.collectAsState(initial = emptyList())

    val currentInvoice = invoice
    val status = currentInvoice?.getComputedStatus() ?: InvoiceStatus.UNPAID
    val statusStyle = status.toStyle()
    val grandTotal = currentInvoice?.grandTotal ?: 0.0

    val clientDisplayName = when {
        currentInvoice?.clientNames?.isNotBlank() == true -> currentInvoice.clientNames
        client != null -> client!!.name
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
                .padding(bottom = 160.dp), // space for stacked bottom sticky actions
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Amount due card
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
                        Text(text = "Amount due", fontSize = 13.sp, color = Color.Gray)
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
                        text = money(grandTotal),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryRed
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Invoice #${currentInvoice?.number ?: "INV-0001"}",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                }
            }

            // Client Card (Supports Multiple Client Names)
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
                            Text(text = client!!.phone, fontSize = 13.sp, color = Color.Gray)
                        }
                    }
                }
            }

            // Items Card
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
                }
            }
        }

        // Vertically Stacked Bottom Action Buttons for Responsive Fitting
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
                    Button(
                        onClick = { onChooseTemplate(invoiceId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                    ) {
                        Text("Choose template", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    OutlinedButton(
                        onClick = { onEditInvoice(invoiceId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = PillShape
                    ) {
                        Text("Edit invoice", color = PrimaryRed, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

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
