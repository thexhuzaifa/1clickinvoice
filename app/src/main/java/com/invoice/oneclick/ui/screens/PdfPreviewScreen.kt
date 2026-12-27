package com.invoice.oneclick.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.aspectRatio
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.CircularProgressIndicator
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
import com.invoice.oneclick.util.AppAnalytics
import com.invoice.oneclick.util.PdfGenerator

/**
 * Screen 10 - PDF Preview
 * Renders actual PDF page using PdfRenderer with CircularProgressIndicator loading animation and icon action bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfPreviewScreen(
    invoiceId: String,
    modifier: Modifier = Modifier,
    businessProfile: BusinessProfile = BusinessProfile(),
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
    var pdfFile by remember { mutableStateOf<File?>(null) }
    var renderedPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }

    // Build the PDF and render every page off the main thread.
    LaunchedEffect(currentInvoice, client, lineItems, activeBusiness) {
        val inv = currentInvoice ?: Invoice(number = if (invoiceId.toLongOrNull() != null) "INV-$invoiceId" else "INV-0001")
        val (file, pages) = withContext(Dispatchers.IO) {
            val generated = PdfGenerator.generateInvoicePdf(
                context = context,
                invoice = inv,
                client = client,
                items = lineItems,
                business = activeBusiness,
                templateId = inv.templateId.ifEmpty { "modern" },
                isUnlocked = true
            )
            generated to renderPdfPages(generated)
        }
        pdfFile = file
        renderedPages = pages
    }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val source = pdfFile
        if (uri != null && source != null) {
            val ok = try {
                context.contentResolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out) } } != null
            } catch (e: Exception) {
                false
            }
            Toast.makeText(context, if (ok) "Invoice PDF saved" else "Could not save the PDF", Toast.LENGTH_SHORT).show()
            if (ok) {
                AppAnalytics.pdfAction("save_file", currentInvoice?.templateId?.ifEmpty { "modern" } ?: "modern")
                onSavePdf()
            }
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
                .padding(bottom = 150.dp),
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

            if (renderedPages.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(595f / 842f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PrimaryRed)
                    }
                }
            }

            renderedPages.forEachIndexed { index, bmp ->
                // PDF Render Card Preview, one card per page, A4 proportions so nothing is stretched
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(595f / 842f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "PDF page ${index + 1}",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Page ${index + 1} of ${renderedPages.size}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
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
              Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                currentInvoice?.let { inv ->
                    WhatsAppSendButton(invoiceId = inv.id, enabled = pdfFile != null)
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        enabled = pdfFile != null,
                        onClick = {
                            val file = pdfFile ?: return@Button
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Invoice PDF"))
                            AppAnalytics.pdfAction("share_sheet", currentInvoice?.templateId?.ifEmpty { "modern" } ?: "modern")
                            onSharePdf()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Share", modifier = Modifier.size(24.dp))
                    }

                    OutlinedButton(
                        enabled = pdfFile != null,
                        onClick = { pdfFile?.let { saveLauncher.launch(it.name) } },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = PillShape
                    ) {
                        Icon(imageVector = Icons.Default.SaveAlt, contentDescription = "Save", tint = PrimaryRed, modifier = Modifier.size(24.dp))
                    }

                    OutlinedButton(
                        enabled = pdfFile != null,
                        onClick = {
                            val file = pdfFile ?: return@OutlinedButton
                            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                            if (printManager == null) {
                                Toast.makeText(context, "Printing is not available on this device", Toast.LENGTH_SHORT).show()
                            } else {
                                printManager.print(file.nameWithoutExtension, PdfFilePrintAdapter(file), PrintAttributes.Builder().build())
                                AppAnalytics.pdfAction("print", currentInvoice?.templateId?.ifEmpty { "modern" } ?: "modern")
                                onPrintPdf()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = PillShape
                    ) {
                        Icon(imageVector = Icons.Default.Print, contentDescription = "Print", tint = PrimaryRed, modifier = Modifier.size(24.dp))
                    }
                }
              }
            }
        }
    }
}

/** Renders every page of a PDF file to bitmaps (1.5x for sharp text). */
private fun renderPdfPages(file: File): List<Bitmap> {
    val pages = mutableListOf<Bitmap>()
    try {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val bitmap = Bitmap.createBitmap((page.width * 1.5f).toInt(), (page.height * 1.5f).toInt(), Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(android.graphics.Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        pages += bitmap
                    }
                }
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return pages
}

/** Hands an already generated PDF file to the Android print framework. */
private class PdfFilePrintAdapter(private val file: File) : PrintDocumentAdapter() {
    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder(file.name)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        try {
            file.inputStream().use { input ->
                FileOutputStream(destination.fileDescriptor).use { output -> input.copyTo(output) }
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message)
        }
    }
}
