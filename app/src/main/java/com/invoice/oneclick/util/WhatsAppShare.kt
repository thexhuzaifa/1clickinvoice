package com.invoice.oneclick.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.core.content.FileProvider
import com.invoice.oneclick.domain.model.BusinessProfile
import com.invoice.oneclick.domain.model.Invoice
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Sends an invoice PDF straight to WhatsApp (or WhatsApp Business).
 * Opens the client's chat directly when their phone number can be turned into an
 * international number; otherwise WhatsApp asks which chat to send to.
 */
object WhatsAppShare {

    const val WHATSAPP = "com.whatsapp"
    const val WHATSAPP_BUSINESS = "com.whatsapp.w4b"

    /** WhatsApp apps installed on this phone, regular WhatsApp first. */
    fun installedApps(context: Context): List<String> =
        listOf(WHATSAPP, WHATSAPP_BUSINESS).filter { isInstalled(context, it) }

    fun appLabel(packageName: String): String =
        if (packageName == WHATSAPP_BUSINESS) "WhatsApp Business" else "WhatsApp"

    /**
     * Shares [pdf] to [packageName]. Falls back to the normal Android share sheet when that app
     * can't take it.
     */
    fun share(context: Context, pdf: File, packageName: String, clientPhone: String?, businessPhone: String?, message: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdf)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            setPackage(packageName)
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, message)
            internationalNumber(clientPhone, businessPhone)?.let { number ->
                // Opens this contact's chat directly instead of the chat picker.
                putExtra("jid", "$number@s.whatsapp.net")
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            shareWithChooser(context, pdf, message)
        }
    }

    /** The normal Android share sheet, used when WhatsApp isn't installed. */
    fun shareWithChooser(context: Context, pdf: File, message: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdf)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(
                Intent.createChooser(intent, "Share Invoice PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No app found to share the PDF", Toast.LENGTH_SHORT).show()
        }
    }

    /** Short message that goes with the PDF. */
    fun message(invoice: Invoice, clientName: String?, business: BusinessProfile): String {
        val money = { value: Double -> CurrencyFormatter.format(value, business.currencyCode) }
        val number = invoice.number.ifBlank { "#${invoice.id}" }
        val greeting = clientName?.takeIf { it.isNotBlank() }?.let { "Hi $it," } ?: "Hi,"
        val from = business.name.takeIf { it.isNotBlank() }?.let { " from $it" } ?: ""
        val lines = mutableListOf("$greeting please find invoice $number$from attached.")
        lines += "Total: ${money(invoice.grandTotal)}"
        if (invoice.amountPaid > 0.0) {
            lines += "Paid: ${money(invoice.amountPaid)}"
            lines += "Balance due: ${money(invoice.balanceDue)}"
        }
        if (invoice.balanceDue > 0.0) {
            invoice.dueDate?.let { lines += "Due date: ${SimpleDateFormat("dd MMM yyyy", Locale.US).format(it)}" }
        }
        lines += "Thank you!"
        return lines.joinToString("\n")
    }

    /**
     * Turns a phone number into the digits WhatsApp expects (country code, no +).
     * "+92 300 1234567" and "0092..." work as typed. A local number like "0300 1234567" uses the
     * country code of the business phone, when that one starts with +. Returns null when unsure.
     */
    fun internationalNumber(clientPhone: String?, businessPhone: String?): String? {
        val raw = clientPhone?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val digits = raw.filter { it.isDigit() }
        val number = when {
            raw.startsWith("+") -> digits
            digits.startsWith("00") -> digits.drop(2)
            digits.startsWith("0") -> {
                val code = countryCodeOf(businessPhone) ?: return null
                code + digits.drop(1)
            }
            else -> return null // No country code and no leading 0: can't tell which country.
        }
        return number.takeIf { it.length in 8..15 }
    }

    private val knownCountryCodes = listOf(
        "971", "966", "880", "92", "91", "44", "61", "81", "49", "33", "39", "34", "1"
    )

    private fun countryCodeOf(phone: String?): String? {
        val raw = phone?.trim().orEmpty()
        val digits = when {
            raw.startsWith("+") -> raw.filter { it.isDigit() }
            raw.filter { it.isDigit() }.startsWith("00") -> raw.filter { it.isDigit() }.drop(2)
            else -> return null
        }
        return knownCountryCodes.firstOrNull { digits.startsWith(it) }
    }

    private fun isInstalled(context: Context, packageName: String): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(packageName, 0)
        }
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }
}
