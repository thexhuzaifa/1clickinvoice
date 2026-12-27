package com.invoice.oneclick.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.invoice.oneclick.domain.model.BusinessProfile
import com.invoice.oneclick.domain.model.Client
import com.invoice.oneclick.domain.model.Invoice
import com.invoice.oneclick.domain.model.InvoiceLineItem
import com.invoice.oneclick.domain.usecase.CalculateInvoiceTotalsUseCase
import com.invoice.oneclick.util.InvoiceTemplates.Layout
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.ceil

/**
 * Draws invoices as A4 PDFs. Each of the 10 templates in [InvoiceTemplates] has its own
 * header structure, table style and totals style. Long invoices continue on extra pages.
 */
object PdfGenerator {

    fun generateInvoicePdf(
        context: Context,
        invoice: Invoice,
        client: Client?,
        items: List<InvoiceLineItem>,
        business: BusinessProfile,
        templateId: String,
        isUnlocked: Boolean
    ): File {
        val safeNumber = invoice.number.ifBlank { "Invoice" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(context.cacheDir, "Invoice_$safeNumber.pdf")
        val document = PdfDocument()
        try {
            InvoiceRenderer(invoice, client, items, business, InvoiceTemplates.byId(templateId), isUnlocked).render(document)
            FileOutputStream(file).use { document.writeTo(it) }
        } finally {
            document.close()
        }
        return file
    }
}

internal class InvoiceRenderer(
    private val invoice: Invoice,
    private val client: Client?,
    private val items: List<InvoiceLineItem>,
    private val business: BusinessProfile,
    template: InvoiceTemplates.Template,
    private val isUnlocked: Boolean
) {
    private val pageW = 595f
    private val pageH = 842f
    private val rowH = 22f
    private val layout = template.layout
    private val accent = template.accent.toInt()
    private val dark = Color.parseColor("#212121")
    private val muted = Color.parseColor("#757575")
    private val line = Color.parseColor("#E0E0E0")

    private val left = if (layout == Layout.SIDEBAR) 64f else 40f
    private val right = pageW - 40f
    private val contentBottom = pageH - (if (layout == Layout.BOLD) 70f else 56f)

    private val baseFace: Typeface = if (layout == Layout.CLASSIC) Typeface.SERIF else Typeface.DEFAULT
    private val numberFace: Typeface = if (layout == Layout.DARK) Typeface.MONOSPACE else baseFace

    private val symbol = CurrencyFormatter.extractSymbol(business.currencyCode)
    private val calc = CalculateInvoiceTotalsUseCase()(items, invoice.discountPercent, invoice.taxPercent)

    // Table columns
    private val itemX = left + 8f
    private val qtyX = left + (right - left) * 0.58f
    private val priceX = left + (right - left) * 0.79f
    private val amountX = right - 8f

    private fun paint(size: Float, color: Int = dark, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT, face: Typeface = baseFace) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create(face, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textAlign = align
        }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
    private fun stroke(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = width }
    private fun tint(alpha: Int) = Color.argb(alpha, Color.red(accent), Color.green(accent), Color.blue(accent))

    private fun money(value: Double) = "$symbol ${CurrencyFormatter.formatNumber(value, symbol)}"

    private fun date(millis: Long): String {
        val pattern = business.dateFormat
            .replace("DD", "dd").replace("YYYY", "yyyy").replace("YY", "yy")
            .ifBlank { "dd MMM yyyy" }
        return try {
            SimpleDateFormat(pattern, Locale.US).format(millis)
        } catch (e: IllegalArgumentException) {
            SimpleDateFormat("dd MMM yyyy", Locale.US).format(millis)
        }
    }

    // ---------- Text helpers ----------

    private fun ellipsize(text: String, p: Paint, maxWidth: Float): String {
        if (p.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 0 && p.measureText(text.substring(0, end) + "...") > maxWidth) end--
        return text.substring(0, end).trimEnd() + "..."
    }

    private fun wrap(text: String, p: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val result = mutableListOf<String>()
        for (paragraph in text.split("\n")) {
            var current = ""
            for (word in paragraph.split(" ").filter { it.isNotEmpty() }) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (p.measureText(candidate) <= maxWidth) {
                    current = candidate
                } else {
                    if (current.isNotEmpty()) result += current
                    current = word
                }
            }
            if (current.isNotEmpty()) result += current
        }
        if (result.size <= maxLines) return result.map { ellipsize(it, p, maxWidth) }
        val kept = result.take(maxLines).toMutableList()
        kept[maxLines - 1] = ellipsize(kept[maxLines - 1] + " ...", p, maxWidth)
        return kept
    }

    private fun Canvas.text(value: String, x: Float, y: Float, p: Paint) = drawText(value, x, y, p)

    // ---------- Content ----------

    private val businessName = business.name.ifBlank { "My Business" }

    private fun businessLines(p: Paint, maxWidth: Float): List<String> {
        val lines = mutableListOf<String>()
        if (business.phone.isNotBlank()) lines += ellipsize(business.phone, p, maxWidth)
        if (business.email.isNotBlank()) lines += ellipsize(business.email, p, maxWidth)
        if (business.address.isNotBlank()) lines += wrap(business.address, p, maxWidth, 2)
        if (business.taxId.isNotBlank()) lines += ellipsize("Tax ID: ${business.taxId}", p, maxWidth)
        return lines
    }

    private fun metaLines(): List<String> {
        val lines = mutableListOf("No: ${invoice.number.ifBlank { "-" }}", "Date: ${date(invoice.issueDate)}")
        invoice.dueDate?.let { lines += "Due: ${date(it)}" }
        return lines
    }

    private fun statusLabel(): String = invoice.getComputedStatus().name

    // ---------- Page structure ----------

    // A null canvas measures without drawing, so the page split is known before page 1 is drawn.
    private val pageSplit: List<Int> by lazy {
        val firstBodyTop = drawFirstPageHeader(null) + tableHeaderHeight()
        val otherBodyTop = drawContinuationHeader(null) + tableHeaderHeight()
        val summaryRows = ceil(summaryHeight() / rowH).toInt() + 1
        val firstRows = ((contentBottom - firstBodyTop) / rowH).toInt()
        val otherRows = ((contentBottom - otherBodyTop) / rowH).toInt()
        PdfPagination.split(items.size, firstRows, otherRows, summaryRows)
    }

    val pageCount: Int get() = pageSplit.size

    fun render(document: PdfDocument) {
        for (pageIndex in 0 until pageCount) {
            val page = document.startPage(PdfDocument.PageInfo.Builder(pageW.toInt(), pageH.toInt(), pageIndex + 1).create())
            drawPage(page.canvas, pageIndex)
            document.finishPage(page)
        }
    }

    /** Draws one A4 page (595 x 842 points) onto any canvas. */
    fun drawPage(canvas: Canvas, pageIndex: Int) {
        val count = pageSplit[pageIndex]
        var index = pageSplit.take(pageIndex).sum()
        drawPageDecor(canvas)
        val headerBottom = if (pageIndex == 0) drawFirstPageHeader(canvas) else drawContinuationHeader(canvas)
        var y = headerBottom
        if (count > 0 || pageIndex == 0) {
            y = drawTableHeader(canvas, headerBottom)
            for (i in 0 until count) {
                drawRow(canvas, index, items[index], y)
                index++
                y += rowH
            }
            if (items.isEmpty()) {
                canvas.text("No items added", itemX, y + 15f, paint(10f, muted))
                y += rowH
            }
            finishTable(canvas, headerBottom, y)
        }
        if (pageIndex == pageSplit.lastIndex) drawSummary(canvas, y + 24f)
        drawFooter(canvas, pageIndex + 1, pageCount)
    }

    /** Decorations that repeat on every page. */
    private fun drawPageDecor(c: Canvas) {
        when (layout) {
            Layout.SIDEBAR -> c.drawRect(0f, 0f, 22f, pageH, fill(accent))
            Layout.BOLD -> {
                c.drawRect(0f, 0f, pageW, 14f, fill(accent))
                c.drawRect(0f, pageH - 14f, pageW, pageH, fill(accent))
            }
            else -> Unit
        }
    }

    /** Draws the page-1 header and the Bill To block. Returns the Y where the table starts. With a null canvas it only measures. */
    private fun drawFirstPageHeader(c: Canvas?): Float {
        val half = (right - left) / 2f - 10f
        val y = when (layout) {
            Layout.BANNER -> headerBanner(c, half)
            Layout.CLASSIC -> headerClassic(c, half)
            Layout.MINIMAL -> headerMinimal(c, half)
            Layout.SIDEBAR -> headerSidebar(c, half)
            Layout.BAND -> headerBand(c, half)
            Layout.STRIP -> headerStrip(c, half)
            Layout.GRID -> headerGrid(c, half)
            Layout.DARK -> headerDark(c, half)
            Layout.ROUNDED -> headerRounded(c, half)
            Layout.BOLD -> headerBold(c)
        }
        return drawBillTo(c, y + 26f) + 18f
    }

    private fun headerBanner(c: Canvas?, half: Float): Float {
        val title = paint(22f, Color.WHITE, bold = true)
        val small = paint(10.5f, Color.WHITE)
        val bizLines = businessLines(small, half)
        val meta = metaLines()
        val height = maxOf(60f + bizLines.size * 15f, 60f + meta.size * 15f) + 22f
        c?.drawRect(0f, 0f, pageW, height, fill(accent))
        c?.text(ellipsize(businessName, title, half), left, 50f, title)
        bizLines.forEachIndexed { i, s -> c?.text(s, left, 72f + i * 15f, small) }
        c?.text("INVOICE", right, 50f, paint(24f, Color.WHITE, bold = true, align = Paint.Align.RIGHT))
        meta.forEachIndexed { i, s -> c?.text(s, right, 72f + i * 15f, paint(10.5f, Color.WHITE, align = Paint.Align.RIGHT)) }
        return height
    }

    private fun headerClassic(c: Canvas?, half: Float): Float {
        c?.drawRect(left, 30f, right, 32.5f, fill(dark))
        c?.drawRect(left, 35f, right, 35.8f, fill(dark))
        val title = paint(20f, dark, bold = true)
        val small = paint(10.5f, dark)
        val bizLines = businessLines(small, half)
        c?.text(ellipsize(businessName, title, half), left, 64f, title)
        bizLines.forEachIndexed { i, s -> c?.text(s, left, 84f + i * 15f, small) }
        c?.text("INVOICE", right, 64f, paint(24f, dark, bold = true, align = Paint.Align.RIGHT))
        val meta = metaLines()
        meta.forEachIndexed { i, s -> c?.text(s, right, 84f + i * 15f, paint(10.5f, dark, align = Paint.Align.RIGHT)) }
        val bottom = maxOf(84f + bizLines.size * 15f, 84f + meta.size * 15f) + 4f
        c?.drawRect(left, bottom, right, bottom + 0.8f, fill(dark))
        return bottom
    }

    private fun headerMinimal(c: Canvas?, half: Float): Float {
        c?.text("Invoice", left, 70f, paint(32f, accent))
        val meta = metaLines()
        meta.forEachIndexed { i, s -> c?.text(s, left, 94f + i * 15f, paint(10.5f, muted)) }
        val nameP = paint(14f, dark, bold = true, align = Paint.Align.RIGHT)
        val small = paint(10.5f, muted, align = Paint.Align.RIGHT)
        val bizLines = businessLines(small, half)
        c?.text(ellipsize(businessName, nameP, half), right, 58f, nameP)
        bizLines.forEachIndexed { i, s -> c?.text(s, right, 76f + i * 15f, small) }
        val bottom = maxOf(94f + meta.size * 15f, 76f + bizLines.size * 15f) + 6f
        c?.drawLine(left, bottom, right, bottom, stroke(line, 0.6f))
        return bottom
    }

    private fun headerSidebar(c: Canvas?, half: Float): Float {
        val title = paint(20f, accent, bold = true)
        val small = paint(10.5f, dark)
        val bizLines = businessLines(small, half)
        c?.text(ellipsize(businessName, title, half), left, 58f, title)
        bizLines.forEachIndexed { i, s -> c?.text(s, left, 78f + i * 15f, small) }
        c?.text("INVOICE", right, 58f, paint(24f, dark, bold = true, align = Paint.Align.RIGHT))
        val meta = metaLines()
        val boxTop = 70f
        val boxBottom = boxTop + 12f + meta.size * 15f
        c?.drawRect(right - 170f, boxTop, right, boxBottom, fill(tint(28)))
        meta.forEachIndexed { i, s -> c?.text(s, right - 160f, boxTop + 18f + i * 15f, paint(10.5f, dark)) }
        return maxOf(78f + bizLines.size * 15f, boxBottom + 6f)
    }

    private fun headerBand(c: Canvas?, half: Float): Float {
        val title = paint(20f, dark, bold = true)
        val small = paint(10.5f, muted)
        val bizLines = businessLines(small, right - left)
        c?.text(ellipsize(businessName, title, right - left), left, 54f, title)
        bizLines.forEachIndexed { i, s -> c?.text(s, left, 74f + i * 15f, small) }
        val bandTop = 74f + bizLines.size * 15f + 4f
        val bandBottom = bandTop + 34f
        c?.drawRect(0f, bandTop, pageW, bandBottom, fill(accent))
        c?.text("INVOICE", left, bandTop + 23f, paint(16f, Color.WHITE, bold = true))
        val metaP = paint(10.5f, Color.WHITE, align = Paint.Align.RIGHT)
        c?.text(ellipsize(metaLines().joinToString("   |   "), metaP, half + 60f), right, bandTop + 22f, metaP)
        return bandBottom
    }

    private fun headerStrip(c: Canvas?, half: Float): Float {
        c?.drawRect(0f, 0f, pageW, 8f, fill(accent))
        val title = paint(22f, dark, bold = true)
        val small = paint(10.5f, muted)
        val bizLines = businessLines(small, half)
        c?.text(ellipsize(businessName, title, half), left, 54f, title)
        bizLines.forEachIndexed { i, s -> c?.text(s, left, 74f + i * 15f, small) }
        val pillW = 104f
        c?.drawRoundRect(RectF(right - pillW, 36f, right, 60f), 12f, 12f, fill(accent))
        c?.text("INVOICE", right - pillW / 2f, 53f, paint(13f, Color.WHITE, bold = true, align = Paint.Align.CENTER))
        val meta = metaLines()
        meta.forEachIndexed { i, s -> c?.text(s, right, 78f + i * 15f, paint(10.5f, dark, align = Paint.Align.RIGHT)) }
        val statusTop = 78f + meta.size * 15f - 4f
        c?.drawRoundRect(RectF(right - 74f, statusTop, right, statusTop + 18f), 9f, 9f, stroke(accent, 1f))
        c?.text(statusLabel(), right - 37f, statusTop + 12.5f, paint(9f, accent, bold = true, align = Paint.Align.CENTER))
        return maxOf(74f + bizLines.size * 15f, statusTop + 18f)
    }

    private fun headerGrid(c: Canvas?, half: Float): Float {
        c?.drawRect(0f, 0f, pageW, 78f, fill(accent))
        val title = paint(20f, Color.WHITE, bold = true)
        c?.text(ellipsize(businessName, title, half), left, 48f, title)
        c?.text("INVOICE", right, 48f, paint(22f, Color.WHITE, bold = true, align = Paint.Align.RIGHT))
        val small = paint(10.5f, muted)
        val bizLines = businessLines(small, half)
        bizLines.forEachIndexed { i, s -> c?.text(s, left, 100f + i * 15f, small) }
        val meta = metaLines()
        meta.forEachIndexed { i, s -> c?.text(s, right, 100f + i * 15f, paint(10.5f, dark, align = Paint.Align.RIGHT)) }
        return maxOf(100f + bizLines.size * 15f, 100f + meta.size * 15f)
    }

    private fun headerDark(c: Canvas?, half: Float): Float {
        val light = Color.parseColor("#ECEFF1")
        val nameP = paint(14f, Color.WHITE, bold = true, align = Paint.Align.RIGHT)
        val small = paint(10.5f, light, align = Paint.Align.RIGHT)
        val bizLines = businessLines(small, half)
        val meta = metaLines()
        val height = maxOf(78f + meta.size * 15f, 70f + bizLines.size * 15f) + 18f
        c?.drawRect(0f, 0f, pageW, height, fill(accent))
        c?.text("INVOICE", left, 58f, paint(28f, Color.WHITE, bold = true))
        meta.forEachIndexed { i, s -> c?.text(s, left, 80f + i * 15f, paint(10.5f, light, face = Typeface.MONOSPACE)) }
        c?.text(ellipsize(businessName, nameP, half), right, 52f, nameP)
        bizLines.forEachIndexed { i, s -> c?.text(s, right, 70f + i * 15f, small) }
        return height
    }

    private fun headerRounded(c: Canvas?, half: Float): Float {
        val title = paint(20f, Color.WHITE, bold = true)
        val small = paint(10.5f, Color.WHITE)
        val bizLines = businessLines(small, half - 10f)
        val meta = metaLines()
        val bottom = maxOf(84f + bizLines.size * 15f, 84f + meta.size * 15f) + 8f
        c?.drawRoundRect(RectF(left - 10f, 26f, right + 10f, bottom), 16f, 16f, fill(accent))
        c?.text(ellipsize(businessName, title, half - 10f), left + 8f, 62f, title)
        bizLines.forEachIndexed { i, s -> c?.text(s, left + 8f, 82f + i * 15f, small) }
        c?.text("INVOICE", right - 8f, 62f, paint(22f, Color.WHITE, bold = true, align = Paint.Align.RIGHT))
        meta.forEachIndexed { i, s -> c?.text(s, right - 8f, 82f + i * 15f, paint(10.5f, Color.WHITE, align = Paint.Align.RIGHT)) }
        return bottom
    }

    private fun headerBold(c: Canvas?): Float {
        c?.text("INVOICE", left, 82f, paint(44f, accent, bold = true))
        val meta = metaLines()
        meta.forEachIndexed { i, s -> c?.text(s.uppercase(), right, 52f + i * 15f, paint(10.5f, dark, bold = true, align = Paint.Align.RIGHT)) }
        val nameP = paint(15f, dark, bold = true)
        val small = paint(10.5f, muted)
        val bizLines = businessLines(small, right - left)
        c?.text(ellipsize(businessName.uppercase(), nameP, right - left), left, 112f, nameP)
        bizLines.forEachIndexed { i, s -> c?.text(s, left, 130f + i * 15f, small) }
        val bottom = 130f + bizLines.size * 15f
        c?.drawRect(left, bottom, right, bottom + 3f, fill(accent))
        return bottom + 3f
    }

    private fun drawBillTo(c: Canvas?, top: Float): Float {
        val labelColor = when (layout) {
            Layout.CLASSIC, Layout.BOLD -> dark
            Layout.MINIMAL -> muted
            else -> accent
        }
        val label = if (layout == Layout.BOLD) "BILL TO" else "Bill To"
        c?.text(label, left, top, paint(11f, labelColor, bold = true))
        val nameP = paint(11.5f, dark, bold = true)
        val small = paint(10.5f, muted)
        val width = right - left
        var y = top + 17f
        val multiple = invoice.clientNames.contains(",")
        val names = invoice.clientNames.ifBlank { client?.name ?: "" }.ifBlank { "Walk-in Client" }
        wrap(names, nameP, width, 3).forEach { s -> c?.text(s, left, y, nameP); y += 15f }
        if (client != null && !multiple) {
            if (client.phone.isNotBlank()) { c?.text(ellipsize(client.phone, small, width), left, y, small); y += 14f }
            if (client.email.isNotBlank()) { c?.text(ellipsize(client.email, small, width), left, y, small); y += 14f }
            if (client.address.isNotBlank()) {
                wrap(client.address, small, width, 2).forEach { s -> c?.text(s, left, y, small); y += 14f }
            }
        }
        return y
    }

    private fun drawContinuationHeader(c: Canvas?): Float {
        when (layout) {
            Layout.BANNER, Layout.GRID, Layout.DARK, Layout.ROUNDED, Layout.BAND, Layout.STRIP ->
                c?.drawRect(0f, 0f, pageW, 8f, fill(accent))
            else -> Unit
        }
        val top = if (layout == Layout.BOLD) 50f else 46f
        c?.text("Invoice ${invoice.number} (continued)", left, top, paint(12f, dark, bold = true))
        val nameP = paint(10.5f, muted, align = Paint.Align.RIGHT)
        c?.text(ellipsize(businessName, nameP, (right - left) / 2f), right, top, nameP)
        return top + 22f
    }

    // ---------- Table ----------

    private fun tableHeaderHeight() = 22f

    private fun headerTextColor(): Int = when (layout) {
        Layout.BANNER, Layout.DARK, Layout.BOLD -> Color.WHITE
        Layout.SIDEBAR, Layout.STRIP -> accent
        Layout.MINIMAL -> muted
        else -> dark
    }

    /** Draws the column header row; returns the Y of the first item row's top. */
    private fun drawTableHeader(c: Canvas, top: Float): Float {
        val bottom = top + tableHeaderHeight()
        when (layout) {
            Layout.BANNER, Layout.DARK, Layout.BOLD -> c.drawRect(left, top, right, bottom, fill(accent))
            Layout.GRID -> c.drawRect(left, top, right, bottom, fill(tint(45)))
            Layout.ROUNDED -> c.drawRoundRect(RectF(left, top, right, bottom), 8f, 8f, fill(tint(45)))
            Layout.CLASSIC -> c.drawRect(left, top, right, bottom, fill(Color.parseColor("#F5F5F5")))
            else -> Unit
        }
        val color = headerTextColor()
        val upper = layout == Layout.BOLD || layout == Layout.CLASSIC || layout == Layout.BANNER || layout == Layout.DARK
        fun h(s: String) = if (upper) s.uppercase() else s
        val textY = top + 15f
        val size = if (layout == Layout.MINIMAL) 9.5f else 10.5f
        c.text(h("Item"), itemX, textY, paint(size, color, bold = true))
        c.text(h("Qty"), qtyX, textY, paint(size, color, bold = true, align = Paint.Align.CENTER))
        c.text(h("Price"), priceX, textY, paint(size, color, bold = true, align = Paint.Align.RIGHT))
        c.text(h("Amount"), amountX, textY, paint(size, color, bold = true, align = Paint.Align.RIGHT))
        when (layout) {
            Layout.SIDEBAR -> c.drawRect(left, bottom - 2f, right, bottom, fill(accent))
            Layout.BAND, Layout.STRIP -> c.drawRect(left, bottom - 1.5f, right, bottom, fill(accent))
            Layout.MINIMAL -> c.drawLine(left, bottom, right, bottom, stroke(line, 0.6f))
            else -> Unit
        }
        return bottom
    }

    private fun drawRow(c: Canvas, index: Int, item: InvoiceLineItem, top: Float) {
        val bottom = top + rowH
        if (layout == Layout.BAND && index % 2 == 1) c.drawRect(left, top, right, bottom, fill(tint(22)))
        val textY = top + 15f
        val p = paint(10.5f, dark)
        c.text(ellipsize(item.name.ifBlank { "Item" }, p, qtyX - itemX - 30f), itemX, textY, p)
        c.text(item.qty.toString(), qtyX, textY, paint(10.5f, dark, align = Paint.Align.CENTER, face = numberFace))
        c.text(money(item.unitPrice), priceX, textY, paint(10.5f, dark, align = Paint.Align.RIGHT, face = numberFace))
        c.text(money(item.total), amountX, textY, paint(10.5f, dark, bold = layout == Layout.BOLD, align = Paint.Align.RIGHT, face = numberFace))
        when (layout) {
            Layout.CLASSIC, Layout.GRID, Layout.BAND -> Unit // grid styles draw borders in finishTable, band uses zebra fill
            Layout.BOLD -> c.drawLine(left, bottom, right, bottom, stroke(dark, 1f))
            else -> c.drawLine(left, bottom, right, bottom, stroke(line, 0.6f))
        }
    }

    /** Grid styles draw their borders once all rows on the page are known. */
    private fun finishTable(c: Canvas, top: Float, bottom: Float) {
        if (layout != Layout.CLASSIC && layout != Layout.GRID) return
        val s = stroke(if (layout == Layout.CLASSIC) dark else tint(110), if (layout == Layout.CLASSIC) 0.9f else 0.7f)
        c.drawRect(left, top, right, bottom, s)
        var y = top + tableHeaderHeight()
        while (y < bottom - 1f) { c.drawLine(left, y, right, y, s); y += rowH }
        listOf(qtyX - 30f, qtyX + 30f, priceX + 8f).forEach { x -> c.drawLine(x, top, x, bottom, s) }
    }

    // ---------- Totals, notes, footer ----------

    private fun notesText() = invoice.notes.ifBlank { business.defaultNotes }

    private fun summaryHeight(): Float {
        var h = 24f
        if (calc.discountAmount > 0) h += 18f
        if (calc.taxAmount > 0) h += 18f
        h += 56f // total row and spacing
        if (invoice.amountPaid > 0.0) h += 42f // amount paid + balance due rows
        val p = paint(10.5f, dark)
        val width = right - left
        if (notesText().isNotBlank()) h += 24f + wrap(notesText(), p, width, 4).size * 14f
        if (business.paymentDetails.isNotBlank()) h += 22f + wrap(business.paymentDetails, p, width, 3).size * 14f
        return h
    }

    private fun drawSummary(c: Canvas, top: Float) {
        val labelX = right - 220f
        val label = paint(10.5f, muted)
        val value = paint(10.5f, dark, align = Paint.Align.RIGHT, face = numberFace)
        var y = top
        if (layout == Layout.BAND) {
            var rows = 0f
            if (calc.discountAmount > 0) rows += 18f
            if (calc.taxAmount > 0) rows += 18f
            c.drawRect(labelX - 12f, top - 16f, right, top + rows + 36f, stroke(accent, 1.4f))
        }
        c.text("Subtotal", labelX, y, label)
        c.text(money(calc.subtotal), amountX, y, value)
        if (calc.discountAmount > 0) {
            y += 18f
            c.text("Discount (${CurrencyFormatter.formatPercent(calc.discountPercent)}%)", labelX, y, label)
            c.text("- " + money(calc.discountAmount), amountX, y, value)
        }
        if (calc.taxAmount > 0) {
            y += 18f
            c.text("Tax (${CurrencyFormatter.formatPercent(calc.taxPercent)}%)", labelX, y, label)
            c.text("- " + money(calc.taxAmount), amountX, y, value)
        }
        y += 26f
        drawTotalRow(c, labelX, y)
        if (invoice.amountPaid > 0.0) {
            // Partial or full payments: show what was paid and what is still owed.
            val balance = (calc.grandTotal - invoice.amountPaid).coerceAtLeast(0.0)
            y += 26f
            c.text("Amount paid", labelX, y, label)
            c.text("- " + money(invoice.amountPaid), amountX, y, value)
            y += 18f
            c.text("Balance due", labelX, y, paint(11.5f, dark, bold = true))
            c.text(money(balance), amountX, y, paint(11.5f, if (balance > 0.005) accent else dark, bold = true, align = Paint.Align.RIGHT, face = numberFace))
        }
        y += 30f

        val p = paint(10.5f, dark)
        val heading = paint(10.5f, if (layout == Layout.CLASSIC || layout == Layout.BOLD) dark else accent, bold = true)
        val width = right - left
        if (notesText().isNotBlank()) {
            y += 8f
            c.text(if (layout == Layout.BOLD) "NOTES" else "Notes", left, y, heading)
            y += 16f
            wrap(notesText(), p, width, 4).forEach { s -> c.text(s, left, y, p); y += 14f }
        }
        if (business.paymentDetails.isNotBlank()) {
            y += 6f
            c.text(if (layout == Layout.BOLD) "PAYMENT DETAILS" else "Payment Details", left, y, heading)
            y += 16f
            wrap(business.paymentDetails, p, width, 3).forEach { s -> c.text(s, left, y, p); y += 14f }
        }
    }

    private fun drawTotalRow(c: Canvas, labelX: Float, y: Float) {
        val total = money(calc.grandTotal)
        val boxLeft = labelX - 12f
        val boxTop = y - 17f
        val boxBottom = y + 9f
        when (layout) {
            Layout.BANNER, Layout.SIDEBAR, Layout.DARK -> {
                c.drawRect(boxLeft, boxTop, right, boxBottom, fill(accent))
                totalTexts(c, labelX, y, total, Color.WHITE)
            }
            Layout.CLASSIC -> {
                c.drawRect(boxLeft, boxTop, right, boxBottom, stroke(dark, 1.2f))
                totalTexts(c, labelX, y, total, dark)
            }
            Layout.MINIMAL -> {
                c.drawLine(labelX, boxTop, right, boxTop, stroke(line, 0.6f))
                c.text("Total", labelX, y, paint(12f, dark, bold = true))
                c.text(total, amountX, y, paint(15f, accent, bold = true, align = Paint.Align.RIGHT))
            }
            Layout.BAND -> totalTexts(c, labelX, y, total, accent)
            Layout.STRIP, Layout.ROUNDED -> {
                val radius = if (layout == Layout.STRIP) 13f else 8f
                c.drawRoundRect(RectF(boxLeft, boxTop, right, boxBottom), radius, radius, fill(accent))
                totalTexts(c, labelX, y, total, Color.WHITE)
            }
            Layout.GRID -> {
                c.drawRect(left, boxTop, right, boxBottom, fill(accent))
                c.text("TOTAL", left + 8f, y, paint(12f, Color.WHITE, bold = true))
                c.text(total, amountX, y, paint(12f, Color.WHITE, bold = true, align = Paint.Align.RIGHT))
            }
            Layout.BOLD -> {
                c.text("TOTAL DUE", labelX, y, paint(13f, dark, bold = true))
                c.text(total, amountX, y, paint(15f, dark, bold = true, align = Paint.Align.RIGHT))
                c.drawRect(labelX, y + 6f, right, y + 9f, fill(accent))
            }
        }
    }

    private fun totalTexts(c: Canvas, labelX: Float, y: Float, total: String, color: Int) {
        c.text("TOTAL", labelX, y, paint(12f, color, bold = true))
        c.text(total, amountX, y, paint(12f, color, bold = true, align = Paint.Align.RIGHT, face = numberFace))
    }

    private fun drawFooter(c: Canvas, page: Int, pages: Int) {
        val y = pageH - (if (layout == Layout.BOLD) 28f else 26f)
        c.text("Page $page of $pages", right, y, paint(9f, Color.GRAY, align = Paint.Align.RIGHT))
        if (!isUnlocked) c.text("Created with 1Click Invoice Maker", left, y, paint(9f, Color.GRAY))
    }
}
