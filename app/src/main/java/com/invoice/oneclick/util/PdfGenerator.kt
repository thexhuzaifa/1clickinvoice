package com.invoice.oneclick.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.invoice.oneclick.domain.model.BusinessProfile
import com.invoice.oneclick.domain.model.Client
import com.invoice.oneclick.domain.model.Invoice
import com.invoice.oneclick.domain.model.InvoiceLineItem
import java.io.File
import java.io.FileOutputStream

object PdfGenerator {
    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842

    fun generateInvoicePdf(
        context: Context,
        invoice: Invoice,
        client: Client?,
        items: List<InvoiceLineItem>,
        business: BusinessProfile,
        templateId: String,
        isUnlocked: Boolean
    ): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val currSymbol = CurrencyFormatter.extractSymbol(business.currencyCode)

        val paint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            isAntiAlias = true
        }

        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            isAntiAlias = true
        }

        val accentColorInt = when (templateId.lowercase()) {
            "navy" -> Color.parseColor("#1A237E")
            "emerald" -> Color.parseColor("#2E7D32")
            "sunset" -> Color.parseColor("#E65100")
            "purple" -> Color.parseColor("#4A148C")
            "slate" -> Color.parseColor("#37474F")
            "teal" -> Color.parseColor("#00796B")
            "classic" -> Color.parseColor("#212121")
            "minimal" -> Color.parseColor("#607D8B")
            "charcoal" -> Color.parseColor("#212121")
            else -> Color.parseColor("#A00000") // modern crimson #A00000
        }

        val accentPaint = Paint().apply {
            color = accentColorInt
            isAntiAlias = true
        }

        val grayPaint = Paint().apply {
            color = Color.GRAY
            textSize = 10f
            isAntiAlias = true
        }

        var startY = 40f
        val leftMargin = 40f
        val rightMargin = A4_WIDTH - 40f

        // Header Accent Block for templates
        if (!templateId.equals("classic", true) && !templateId.equals("minimal", true)) {
            canvas.drawRect(0f, 0f, A4_WIDTH.toFloat(), 125f, accentPaint)
            paint.color = Color.WHITE
            titlePaint.color = Color.WHITE
        } else if (templateId.equals("classic", true)) {
            canvas.drawRect(leftMargin, startY - 10f, rightMargin, startY - 6f, accentPaint)
            paint.color = Color.BLACK
            titlePaint.color = Color.BLACK
        } else {
            // Minimalist
            paint.color = Color.BLACK
            titlePaint.color = Color.BLACK
        }

        val bizName = business.name.ifBlank { "My Business" }
        val bizPhone = business.phone.ifBlank { "" }
        val bizEmail = business.email.ifBlank { "" }
        val bizAddress = business.address.ifBlank { "" }

        // Business & Invoice Header
        canvas.drawText(bizName, leftMargin, startY + 15f, titlePaint)
        canvas.drawText("INVOICE", rightMargin - 100f, startY + 15f, titlePaint)

        startY += 35f
        paint.textSize = 11f
        if (bizPhone.isNotEmpty()) {
            canvas.drawText("Phone: $bizPhone", leftMargin, startY, paint)
        } else if (bizEmail.isNotEmpty()) {
            canvas.drawText("Email: $bizEmail", leftMargin, startY, paint)
        }
        canvas.drawText("No: ${invoice.number}", rightMargin - 100f, startY, paint)

        startY += 18f
        if (bizPhone.isNotEmpty() && bizEmail.isNotEmpty()) {
            canvas.drawText("Email: $bizEmail", leftMargin, startY, paint)
        } else if (bizAddress.isNotEmpty()) {
            canvas.drawText("Address: $bizAddress", leftMargin, startY, paint)
        }
        canvas.drawText("Date: ${android.text.format.DateFormat.format("dd MMM yyyy", invoice.issueDate)}", rightMargin - 100f, startY, paint)

        if (bizAddress.isNotEmpty() && bizPhone.isNotEmpty() && bizEmail.isNotEmpty()) {
            startY += 18f
            canvas.drawText("Address: $bizAddress", leftMargin, startY, paint)
        }

        // Reset text paint color for body
        paint.color = Color.BLACK

        startY += 40f
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("BILL TO:", leftMargin, startY, paint)
        paint.typeface = Typeface.DEFAULT

        startY += 18f
        canvas.drawText(client?.name ?: "Walk-in Client", leftMargin, startY, paint)
        if (client != null && client.phone.isNotEmpty()) {
            startY += 16f
            canvas.drawText(client.phone, leftMargin, startY, paint)
        }
        if (client != null && client.address.isNotEmpty()) {
            startY += 16f
            canvas.drawText(client.address, leftMargin, startY, paint)
        }

        // Table Header
        startY += 40f
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("ITEM", leftMargin, startY, paint)
        canvas.drawText("QTY", leftMargin + 280f, startY, paint)
        canvas.drawText("PRICE", leftMargin + 350f, startY, paint)
        canvas.drawText("AMOUNT", rightMargin - 60f, startY, paint)
        paint.typeface = Typeface.DEFAULT

        startY += 8f
        canvas.drawLine(leftMargin, startY, rightMargin, startY, Paint().apply { color = Color.GRAY; strokeWidth = 1f })

        // Line Items
        startY += 20f
        items.forEach { item ->
            canvas.drawText(item.name, leftMargin, startY, paint)
            canvas.drawText(item.qty.toString(), leftMargin + 280f, startY, paint)
            canvas.drawText("$currSymbol ${item.unitPrice.toInt()}", leftMargin + 350f, startY, paint)
            canvas.drawText("$currSymbol ${item.total.toInt()}", rightMargin - 60f, startY, paint)
            startY += 22f
        }

        // Totals Block
        startY += 20f
        val subtotal = items.sumOf { it.total }
        val discount = subtotal * (invoice.discountPercent / 100.0)
        val taxable = (subtotal - discount).coerceAtLeast(0.0)
        val tax = taxable * (invoice.taxPercent / 100.0)
        val grandTotal = taxable + tax

        val rightAlignX = rightMargin - 150f

        canvas.drawText("Subtotal:", rightAlignX, startY, paint)
        canvas.drawText("$currSymbol ${subtotal.toInt()}", rightMargin - 60f, startY, paint)

        if (invoice.discountPercent > 0) {
            startY += 20f
            canvas.drawText("Discount (${invoice.discountPercent.toInt()}%):", rightAlignX, startY, paint)
            canvas.drawText("- $currSymbol ${discount.toInt()}", rightMargin - 60f, startY, paint)
        }

        if (invoice.taxPercent > 0) {
            startY += 20f
            canvas.drawText("Tax (${invoice.taxPercent.toInt()}%):", rightAlignX, startY, paint)
            canvas.drawText("+ $currSymbol ${tax.toInt()}", rightMargin - 60f, startY, paint)
        }

        startY += 25f
        if (!templateId.equals("classic", true)) {
            canvas.drawRect(rightAlignX - 10f, startY - 15f, rightMargin, startY + 10f, accentPaint)
            paint.color = Color.WHITE
            paint.typeface = Typeface.DEFAULT_BOLD
        }

        canvas.drawText("TOTAL:", rightAlignX, startY + 2f, paint)
        canvas.drawText("$currSymbol ${grandTotal.toInt()}", rightMargin - 60f, startY + 2f, paint)
        paint.color = Color.BLACK
        paint.typeface = Typeface.DEFAULT

        // Notes & Payment details
        startY += 50f
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("Notes:", leftMargin, startY, paint)
        paint.typeface = Typeface.DEFAULT
        startY += 16f
        canvas.drawText(invoice.notes.ifEmpty { business.defaultNotes }, leftMargin, startY, paint)

        // Footer / Watermark
        val footerY = A4_HEIGHT.toFloat() - 40f
        canvas.drawText("Page 1 of 1", rightMargin - 60f, footerY, grayPaint)
        if (!isUnlocked) {
            canvas.drawText("Created with 1Click Invoice Maker", leftMargin, footerY, grayPaint)
        }

        document.finishPage(page)

        val file = File(context.cacheDir, "Invoice_${invoice.number}.pdf")
        document.writeTo(FileOutputStream(file))
        document.close()

        return file
    }
}
