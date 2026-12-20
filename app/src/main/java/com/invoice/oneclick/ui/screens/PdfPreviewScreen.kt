package com.invoice.oneclick.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.invoice.oneclick.data.local.AppDatabase
import com.invoice.oneclick.data.repository.BusinessProfileRepository
import com.invoice.oneclick.data.repository.ClientRepository
import com.invoice.oneclick.data.repository.InvoiceRepository
import com.invoice.oneclick.domain.model.BusinessProfile
import com.invoice.oneclick.domain.model.Client
import com.invoice.oneclick.domain.model.Invoice
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.ui.theme.PillShape
import com.invoice.oneclick.ui.theme.ScreenBackgroundLight
import com.invoice.oneclick.util.PdfGenerator

/**
 * Screen 10 - PDF Preview
 * Renders actual PDF page using PdfRenderer with icon-only action bar. Receives business profile directly.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfPreviewScreen(
    invoiceId: String,
    modifier: Modifier = Modifier,
    businessProfile: BusinessProfile = BusinessProfile(name = "1Click Solutions", phone = "+92 300 1234567", email = "info@1clicksolutions.com", address = "Main Boulevard, Lahore"),
    onSharePdf: () -> Unit = {},
    onSavePdf: () -> Unit = {},
    onPrintPdf: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getDatabase(context.applicationContext) }
    val invoiceRepo = remember { InvoiceRepository(db.invoiceDao()) }
    val clientRepo = remember { ClientRepository(db.clientDao()) }
    val businessRepo = remember { BusinessProfileRepository(db.businessProfileDao()) }

    var invoice by remember { mutableStateOf<Invoice?>(null) }
    var client by remember { mutableStateOf<Client?>(null) }
    var activeBusiness by remember { mutableStateOf(businessProfile) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(invoiceId, businessProfile) {
        val id = invoiceId.toLongOrNull() ?: 0L
        val inv = invoiceRepo.getInvoiceById(id)
        invoice = inv
        if (inv != null) {
            client = clientRepo.getClientById(inv.clientId)
        }
        val dbBiz = businessRepo.getBusinessProfileDirect()
        if (dbBiz != null && dbBiz.name.isNotBlank()) {
            activeBusiness = dbBiz
        } else if (businessProfile.name.isNotBlank()) {
            activeBusiness = businessProfile
        }
    }

    val lineItemsFlow = remember(invoiceId) {
        invoiceRepo.getLineItemsForInvoice(invoiceId.toLongOrNull() ?: 0L)
    }
    val lineItems by lineItemsFlow.collectAsState(initial = emptyList())

    val currentInvoice = invoice

    val pdfFile = remember(currentInvoice, client, lineItems, activeBusiness) {
        val inv = currentInvoice ?: Invoice(number = invoiceId.ifEmpty { "INV-0001" })
        PdfGenerator.generateInvoicePdf(
            context = context,
            invoice = inv,
            client = client,
            items = lineItems,
            business = activeBusiness,
            templateId = inv.templateId.ifEmpty { "modern" },
            isUnlocked = true
        )
    }

    // Render PDF Page 0 into Bitmap using PdfRenderer
    LaunchedEffect(pdfFile) {
        try {
            val fileDescriptor = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(fileDescriptor)
            if (renderer.pageCount > 0) {
                val page = renderer.openPage(0)
                val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                renderedBitmap = bitmap
                page.close()
            }
            renderer.close()
            fileDescriptor.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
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
                .padding(bottom = 90.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Invoice Preview",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color.Black,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // PDF Render Card Preview
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(560.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = renderedBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "PDF Render Preview",
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = "Rendering PDF preview...",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Page 1 of 1",
                fontSize = 12.sp,
                color = Color.Gray
            )
        }

        // Sticky bottom action bar (Icons Only: Share, Save, Print)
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
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Invoice PDF"))
                            onSharePdf()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Share", modifier = Modifier.size(24.dp))
                    }

                    OutlinedButton(
                        onClick = onSavePdf,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = PillShape
                    ) {
                        Icon(imageVector = Icons.Default.SaveAlt, contentDescription = "Save", tint = PrimaryRed, modifier = Modifier.size(24.dp))
                    }

                    OutlinedButton(
                        onClick = onPrintPdf,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = PillShape
                    ) {
                        Icon(imageVector = Icons.Default.Print, contentDescription = "Print", tint = PrimaryRed, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}
