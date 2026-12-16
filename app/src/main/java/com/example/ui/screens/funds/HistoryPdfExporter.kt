package com.example.ui.screens.funds

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import com.example.domain.model.BidReferenceItem
import com.example.domain.model.PassbookReferenceItem
import com.example.ui.i18n.tr
import java.io.File
import java.io.FileOutputStream
import java.util.Date
import java.util.Locale

private const val PDF_PAGE_WIDTH = 595
private const val PDF_PAGE_HEIGHT = 842
private const val PDF_MARGIN = 26f
private const val PDF_ROW_HEIGHT = 17f
private const val PDF_TABLE_HEADER_HEIGHT = 19f

private val PdfInk = Color.rgb(58, 36, 22)
private val PdfMuted = Color.rgb(130, 100, 75)
private val PdfAccent = Color.rgb(196, 122, 55)
private val PdfLine = Color.rgb(230, 215, 198)
private val PdfHeaderFill = Color.rgb(246, 237, 226)

private data class PdfColumn(
    val title: String,
    val weight: Float,
    val alignRight: Boolean = false
)

/** Builds a table PDF for the member's bid history. Returns the saved location, or null on failure. */
internal fun exportBidHistoryPdf(
    context: Context,
    bids: List<BidReferenceItem>,
    selectedDate: String?
): String? {
    if (bids.isEmpty()) return null
    val totalPoints = bids.sumOf { it.amount }
    val scopeText = if (selectedDate == null) "All dates" else prettyPdfDate(selectedDate)
    val pdf = StatementPdf(
        title = tr("Bid History"),
        subtitle = tr("Period: {0}  |  Total bids: {1}  |  Total points: Rs. {2}", scopeText, bids.size, pdfMoney(totalPoints)),
        meta = "Generated: ${pdfNow()}",
        columns = listOf(
            PdfColumn("Date & Time", 1.5f),
            PdfColumn("Market", 1.45f),
            PdfColumn("Session", 0.72f),
            PdfColumn("Game", 0.95f),
            PdfColumn("Digits", 0.58f),
            PdfColumn("Points", 0.68f, alignRight = true),
            PdfColumn("Status", 1.05f),
            PdfColumn("Bid Id", 1.05f)
        ),
        footer = "Royal Club Pro - Bid History - $scopeText"
    )
    bids.forEachIndexed { index, bid ->
        val stamp = pdfBidStamp(bid.createdAt).ifBlank { bid.dateLabel.trim() }
        pdf.addRow(
            listOf(
                stamp,
                tr(bid.marketName.trim()).uppercase(Locale.US),
                bid.sessionLabel.trim().uppercase(Locale.US),
                tr(pdfBidGameLabel(bid.gameType)),
                bid.numberValue.trim(),
                pdfMoney(bid.amount),
                bid.statusLabel.trim().ifBlank { "PLACED" },
                bid.id.trim()
            )
        )
        if (index == 0) pdf.markFirstRow()
    }
    val stampPart = selectedDate?.takeIf { it.isNotBlank() } ?: "ALL"
    val fileName = "RoyalClubPro-BidHistory-${stampPart}-${pdfFileStamp()}.pdf"
    return writePdfToDownloads(context, fileName, pdf.build())
}

/** Builds a table PDF for the member's passbook. Returns the saved location, or null on failure. */
internal fun exportPassbookPdf(
    context: Context,
    entries: List<PassbookReferenceItem>,
    selectedDate: String?
): String? {
    if (entries.isEmpty()) return null
    val totalCredit = entries.filter { !it.isDebit }.sumOf { it.amount }
    val totalDebit = entries.filter { it.isDebit }.sumOf { it.amount }
    val scopeText = if (selectedDate == null) "All dates" else prettyPdfDate(selectedDate)
    val pdf = StatementPdf(
        title = tr("Passbook Statement"),
        subtitle = tr("Period: {0}  |  Entries: {1}  |  Credit: Rs. {2}  |  Debit: Rs. {3}", scopeText, entries.size, pdfMoney(totalCredit), pdfMoney(totalDebit)),
        meta = "Generated: ${pdfNow()}",
        columns = listOf(
            PdfColumn("Date & Time", 1.35f),
            PdfColumn("Particulars", 1.3f),
            PdfColumn("Type", 0.82f),
            PdfColumn("Ref No.", 1.0f),
            PdfColumn("Debit", 0.64f, alignRight = true),
            PdfColumn("Credit", 0.64f, alignRight = true),
            PdfColumn("Balance", 0.85f, alignRight = true)
        ),
        footer = "Royal Club Pro - Passbook Statement - $scopeText"
    )
    entries.forEachIndexed { index, entry ->
        val particular = entry.title.trim().ifBlank {
            if (entry.isDebit) "Debit entry" else "Credit entry"
        }
        val remark = entry.details.trim()
        val particulars = if (remark.isNotBlank()) "$particular - $remark" else particular
        pdf.addRow(
            listOf(
                pdfPassbookStamp(entry.dateTimeLabel),
                particulars,
                pdfPassbookTypeLabel(entry.transactionType),
                entry.referenceCode.trim().ifBlank { entry.id.trim() },
                if (entry.isDebit) pdfMoney(entry.amount) else "-",
                if (!entry.isDebit) pdfMoney(entry.amount) else "-",
                pdfMoney(entry.balanceAfter)
            )
        )
        if (index == 0) pdf.markFirstRow()
    }
    val stampPart = selectedDate?.takeIf { it.isNotBlank() } ?: "ALL"
    val fileName = "RoyalClubPro-Passbook-${stampPart}-${pdfFileStamp()}.pdf"
    return writePdfToDownloads(context, fileName, pdf.build())
}

private class StatementPdf(
    private val title: String,
    private val subtitle: String,
    private val meta: String,
    private val columns: List<PdfColumn>,
    private val footer: String
) {
    private val document = PdfDocument()
    private val contentWidth = PDF_PAGE_WIDTH - PDF_MARGIN * 2
    private val totalWeight = columns.sumOf { it.weight.toDouble() }.toFloat()
    private val bottomLimit = PDF_PAGE_HEIGHT - 34f
    private var page: PdfDocument.Page? = null
    private var canvas: Canvas? = null
    private var pageNumber = 0
    private var y = 0f
    private var rowCount = 0

    private fun typeface(bold: Boolean): Typeface =
        Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)

    private fun drawText(
        target: Canvas,
        text: String,
        x: Float,
        baseline: Float,
        size: Float,
        bold: Boolean,
        color: Int,
        right: Boolean = false,
        maxWidth: Float? = null
    ) {
        if (text.isEmpty()) return
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG)
        paint.textSize = size
        paint.typeface = typeface(bold)
        paint.color = color
        val shown = if (maxWidth != null && maxWidth > 0f) {
            TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()
        } else {
            text
        }
        if (right) {
            paint.textAlign = Paint.Align.RIGHT
            target.drawText(shown, x, baseline, paint)
        } else {
            target.drawText(shown, x, baseline, paint)
        }
    }

    fun markFirstRow() {
        rowCount = 1
    }

    private fun drawTableHeader(target: Canvas) {
        val fill = Paint().apply { color = PdfHeaderFill }
        target.drawRect(PDF_MARGIN, y, PDF_MARGIN + contentWidth, y + PDF_TABLE_HEADER_HEIGHT, fill)
        var x = PDF_MARGIN
        columns.forEach { column ->
            val width = contentWidth * column.weight / totalWeight
            if (column.alignRight) {
                drawText(
                    target, column.title, x + width - 4f, y + 12.5f, 7.4f, true, PdfInk,
                    right = true, maxWidth = width - 8f
                )
            } else {
                drawText(
                    target, column.title, x + 4f, y + 12.5f, 7.4f, true, PdfInk,
                    maxWidth = width - 8f
                )
            }
            x += width
        }
        y += PDF_TABLE_HEADER_HEIGHT
    }

    private fun startPage() {
        if (page != null) finishPage()
        pageNumber++
        val newPage = document.startPage(
            PdfDocument.PageInfo.Builder(PDF_PAGE_WIDTH, PDF_PAGE_HEIGHT, pageNumber).create()
        )
        page = newPage
        canvas = newPage.canvas
        val target = newPage.canvas
        y = PDF_MARGIN
        val bar = Paint().apply { color = PdfAccent }
        target.drawRect(PDF_MARGIN, y, PDF_MARGIN + contentWidth, y + 3.5f, bar)
        y += 11f
        if (pageNumber == 1) {
            drawText(target, "ROYAL CLUB PRO", PDF_MARGIN, y + 8f, 8.5f, true, PdfAccent)
            y += 15f
            drawText(target, title, PDF_MARGIN, y + 15f, 17f, true, PdfInk)
            y += 23f
            drawText(target, subtitle, PDF_MARGIN, y + 8f, 9f, false, PdfInk, maxWidth = contentWidth)
            y += 14f
            drawText(target, meta, PDF_MARGIN, y + 8f, 8f, false, PdfMuted, maxWidth = contentWidth)
            y += 13f
            y += 7f
        } else {
            drawText(target, "$title (continued)", PDF_MARGIN, y + 9f, 9.5f, true, PdfInk)
            y += 15f
        }
        drawTableHeader(target)
    }

    private fun finishPage() {
        val currentPage = page ?: return
        val target = canvas ?: return
        val footY = PDF_PAGE_HEIGHT - 14f
        val linePaint = Paint().apply {
            color = PdfLine
            strokeWidth = 0.5f
        }
        target.drawLine(PDF_MARGIN, footY - 9f, PDF_MARGIN + contentWidth, footY - 9f, linePaint)
        drawText(target, footer, PDF_MARGIN, footY, 7.5f, false, PdfMuted, maxWidth = contentWidth * 0.75f)
        drawText(target, "Page $pageNumber", PDF_MARGIN + contentWidth, footY, 7.5f, false, PdfMuted, right = true)
        document.finishPage(currentPage)
        page = null
        canvas = null
    }

    fun addRow(cells: List<String>) {
        if (page == null) startPage()
        if (y + PDF_ROW_HEIGHT > bottomLimit) {
            finishPage()
            startPage()
        }
        val target = canvas ?: return
        var x = PDF_MARGIN
        columns.forEachIndexed { index, column ->
            val width = contentWidth * column.weight / totalWeight
            val text = cells.getOrElse(index) { "" }.trim()
            if (column.alignRight) {
                drawText(
                    target, text, x + width - 4f, y + 12f, 7.3f, false, PdfInk,
                    right = true, maxWidth = width - 8f
                )
            } else {
                drawText(
                    target, text, x + 4f, y + 12f, 7.3f, false, PdfInk,
                    maxWidth = width - 8f
                )
            }
            x += width
        }
        val linePaint = Paint().apply {
            color = PdfLine
            strokeWidth = 0.5f
        }
        target.drawLine(PDF_MARGIN, y + PDF_ROW_HEIGHT, PDF_MARGIN + contentWidth, y + PDF_ROW_HEIGHT, linePaint)
        y += PDF_ROW_HEIGHT
        rowCount++
    }

    fun build(): PdfDocument {
        finishPage()
        return document
    }
}

private fun writePdfToDownloads(context: Context, fileName: String, document: PdfDocument): String? {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Royal Club Pro")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri == null) {
                document.close()
                return null
            }
            val stream = resolver.openOutputStream(uri)
            if (stream == null) {
                resolver.delete(uri, null, null)
                document.close()
                return null
            }
            stream.use { output -> document.writeTo(output) }
            val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
            document.close()
            return "Downloads/Royal Club Pro/$fileName"
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { output -> document.writeTo(output) }
            document.close()
            return file.absolutePath
        }
    } catch (_: Throwable) {
        runCatching { document.close() }
        return null
    }
}

private fun pdfMoney(value: Double): String =
    String.format(Locale.US, "%,.2f", Math.round(value * 100.0) / 100.0)

private fun pdfNow(): String =
    java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())

private fun pdfFileStamp(): String =
    java.text.SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())

private fun prettyPdfDate(dateKey: String): String {
    return try {
        val parser = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
        parser.isLenient = false
        val date = parser.parse(dateKey) ?: return dateKey
        java.text.SimpleDateFormat("dd MMM yyyy", Locale.US).format(date)
    } catch (_: Exception) {
        dateKey
    }
}

private fun pdfBidStamp(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return ""
    val patterns = listOf("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'")
    for (pattern in patterns) {
        try {
            val parser = java.text.SimpleDateFormat(pattern, Locale.US)
            parser.timeZone = java.util.TimeZone.getTimeZone("UTC")
            val date = parser.parse(text)
            if (date != null) {
                return java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(date)
            }
        } catch (_: Exception) {
        }
    }
    return pdfPassbookStamp(text)
}

private fun pdfPassbookStamp(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return ""
    if (text.contains("•")) {
        return text.split("•").map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
    }
    var clean = text.replace('T', ' ').removeSuffix("Z")
    val dot = clean.indexOf('.')
    if (dot > 0 && clean.substring(0, dot).contains(':')) clean = clean.substring(0, dot)
    val plus = clean.lastIndexOf('+')
    if (plus > 0 && clean.substring(0, plus).contains(':')) clean = clean.substring(0, plus)
    return clean.trim()
}

private fun pdfWords(raw: String): String {
    val clean = raw.trim().replace('_', ' ').replace('-', ' ')
    if (clean.isEmpty()) return ""
    return clean.split(' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            word.lowercase(Locale.US)
                .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString() }
        }
}

private fun pdfPassbookTypeLabel(raw: String): String = when (raw.trim().lowercase(Locale.US)) {
    "bet", "bid" -> "Bid"
    "win", "winning" -> "Winning"
    "withdrawal" -> "Withdrawal"
    "deposit" -> "Deposit"
    "bonus" -> "Bonus"
    "adjustment" -> "Adjustment"
    "credit" -> "Credit"
    "debit" -> "Debit"
    else -> pdfWords(raw)
}

private fun pdfBidGameLabel(raw: String): String {
    val key = raw.trim().lowercase(Locale.US)
        .replace(" ", "")
        .replace("_", "")
        .replace("-", "")
    return when (key) {
        "single", "singleank", "ank", "singledigit" -> "Single Digit"
        "jodi" -> "Jodi"
        "sp", "singlepanna", "panna" -> "Single Panna"
        "dp", "doublepanna" -> "Double Panna"
        "tp", "triplepanna" -> "Triple Panna"
        "halfsangam" -> "Half Sangam"
        "fullsangam" -> "Full Sangam"
        "bid" -> "Bid"
        "" -> ""
        else -> pdfWords(raw)
    }
}
