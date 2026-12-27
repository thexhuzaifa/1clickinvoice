package com.invoice.oneclick.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.invoice.oneclick.ui.theme.PillShape
import com.invoice.oneclick.ui.theme.PrimaryRed
import com.invoice.oneclick.util.AppAnalytics
import com.invoice.oneclick.util.InvoicePdf
import com.invoice.oneclick.util.InvoicePdfBuilder
import com.invoice.oneclick.util.WhatsAppShare
import kotlinx.coroutines.launch

private val WhatsAppGreen = Color(0xFF1FAF54)

/**
 * One tap: builds the invoice PDF and sends it to the client on WhatsApp.
 * If both WhatsApp and WhatsApp Business are installed, asks which one once per tap.
 * Without WhatsApp, opens the normal share sheet.
 */
@Composable
fun WhatsAppSendButton(
    invoiceId: Long,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var pendingPdf by remember { mutableStateOf<InvoicePdf?>(null) }

    fun send(pdf: InvoicePdf, packageName: String?) {
        val message = WhatsAppShare.message(pdf.invoice, pdf.client?.name ?: pdf.invoice.clientNames, pdf.business)
        AppAnalytics.whatsAppShare(
            app = when (packageName) {
                null -> "share_sheet"
                WhatsAppShare.WHATSAPP_BUSINESS -> "whatsapp_business"
                else -> "whatsapp"
            },
            openedChat = packageName != null && WhatsAppShare.internationalNumber(pdf.client?.phone, pdf.business.phone) != null
        )
        if (packageName == null) {
            Toast.makeText(context, "WhatsApp isn't installed, choose another app", Toast.LENGTH_SHORT).show()
            WhatsAppShare.shareWithChooser(context, pdf.file, message)
        } else {
            WhatsAppShare.share(context, pdf.file, packageName, pdf.client?.phone, pdf.business.phone, message)
        }
    }

    Button(
        onClick = {
            if (busy) return@Button
            busy = true
            scope.launch {
                val pdf = InvoicePdfBuilder.build(context, invoiceId)
                busy = false
                if (pdf == null) {
                    Toast.makeText(context, "Couldn't find this invoice", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val apps = WhatsAppShare.installedApps(context)
                when (apps.size) {
                    0 -> send(pdf, null)
                    1 -> send(pdf, apps.first())
                    else -> pendingPdf = pdf
                }
            }
        },
        enabled = enabled && !busy,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = PillShape,
        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White)
    ) {
        if (busy) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        } else {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Send on WhatsApp", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }

    pendingPdf?.let { pdf ->
        AlertDialog(
            onDismissRequest = { pendingPdf = null },
            title = { Text("Send with", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    listOf(WhatsAppShare.WHATSAPP, WhatsAppShare.WHATSAPP_BUSINESS).forEach { pkg ->
                        TextButton(
                            onClick = {
                                pendingPdf = null
                                send(pdf, pkg)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(WhatsAppShare.appLabel(pkg), color = WhatsAppGreen, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pendingPdf = null }) { Text("Cancel", color = PrimaryRed) }
            }
        )
    }
}
