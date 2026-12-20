package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.local.BusinessProfileEntity
import com.example.data.model.MonthlyEarningReport
import com.example.data.model.formatRupeeAmount
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Generates a crisp, single/multi-page A4 PDF ONLY for the Monthly Earning & Expense Report.
 * Does NOT generate or share any PNG image.
 */
object EarningReportPdfHelper {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_RIGHT = PAGE_WIDTH - MARGIN
    private const val CONTENT_WIDTH = CONTENT_RIGHT - MARGIN
    private const val FOOTER_RESERVED = 58f

    internal interface PdfPageSink {
        fun startPage(width: Int, height: Int, pageNumber: Int): Canvas
        fun finishPage()
    }

    private class AndroidPdfDocumentSink(private val pdf: PdfDocument) : PdfPageSink {
        private var activePage: PdfDocument.Page? = null

        override fun startPage(width: Int, height: Int, pageNumber: Int): Canvas {
            val info = PdfDocument.PageInfo.Builder(width, height, pageNumber).create()
            val page = pdf.startPage(info)
            activePage = page
            return page.canvas
        }

        override fun finishPage() {
            activePage?.let { pdf.finishPage(it) }
            activePage = null
        }
    }

    internal fun renderReportToSink(
        sink: PdfPageSink,
        report: MonthlyEarningReport,
        profile: BusinessProfileEntity
    ): Int {
        val renderer = ReportPageRenderer(sink, report, profile)
        return renderer.renderAll()
    }

    fun generatePdfFile(
        context: Context,
        report: MonthlyEarningReport,
        profile: BusinessProfileEntity
    ): File {
        val dir = File(context.cacheDir, "shared_bills").apply { mkdirs() }
        val safeFirm = profile.firmName.ifBlank { "Aman_Cooling" }
            .replace("[^A-Za-z0-9_-]".toRegex(), "_")
        val file = File(dir, "${safeFirm}_Earning_Report_${report.month.toKey()}.pdf")

        val pdf = PdfDocument()
        try {
            renderReportToSink(AndroidPdfDocumentSink(pdf), report, profile)
            FileOutputStream(file).use { out ->
                pdf.writeTo(out)
            }
        } finally {
            pdf.close()
        }
        return file
    }

    fun sharePdf(
        context: Context,
        pdfFile: File,
        report: MonthlyEarningReport,
        profile: BusinessProfileEntity
    ) {
        val authority = "${context.packageName}.fileprovider"
        val uri: Uri = FileProvider.getUriForFile(context, authority, pdfFile)
        val firm = profile.firmName.ifBlank { "Aman Cooling" }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                "$firm — Monthly Earning & Expense Report (${report.month.displayTitle()})"
            )
            putExtra(
                Intent.EXTRA_TEXT,
                "$firm Monthly Earning & Expense Report for ${report.month.displayTitle()} (PDF attached)."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newRawUri("Earning Report PDF", uri)
        }
        context.startActivity(Intent.createChooser(intent, "Share Earning Report PDF"))
    }

    fun printOrSavePdf(
        context: Context,
        pdfFile: File,
        report: MonthlyEarningReport,
        profile: BusinessProfileEntity
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val firm = profile.firmName.ifBlank { "Aman_Cooling" }
            .replace("[^A-Za-z0-9_-]".toRegex(), "_")
        val jobName = "${firm}_Earning_Report_${report.month.toKey()}"

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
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
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }

        printManager.print(
            jobName,
            adapter,
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()
        )
    }

    private class ReportPageRenderer(
        private val sink: PdfPageSink,
        private val report: MonthlyEarningReport,
        private val profile: BusinessProfileEntity
    ) {
        private val deepAqua = Color.parseColor("#0C4A6E")
        private val oceanAqua = Color.parseColor("#0369A1")
        private val primaryAqua = Color.parseColor("#0284C7")
        private val cyanAqua = Color.parseColor("#06B6D4")
        private val lightAquaBg = Color.parseColor("#F0F9FF")
        private val borderAqua = Color.parseColor("#BAE6FD")
        private val darkText = Color.parseColor("#0F172A")
        private val mutedText = Color.parseColor("#475569")
        private val greenColor = Color.parseColor("#16A34A")
        private val greenBg = Color.parseColor("#DCFCE7")
        private val redColor = Color.parseColor("#DC2626")
        private val redBg = Color.parseColor("#FEE2E2")
        private val dividerColor = Color.parseColor("#CBD5E1")

        private val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderAqua
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderAqua
            strokeWidth = 0.8f
        }
        private val altFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightAquaBg }
        private val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        private var pageNumber = 0
        private var canvas: Canvas? = null
        private var y = 0f

        private val firmDisplay = profile.firmName.ifBlank { "Aman Cooling" }

        fun renderAll(): Int {
            startNewPage(includeFullHeader = true)
            drawRevenueSection()
            drawVendorSummarySection()
            drawExpenseCategoriesSection()
            drawNetProfitSection()
            finishCurrentPage(includeFinalNote = true)
            return pageNumber
        }

        private fun startNewPage(includeFullHeader: Boolean) {
            if (canvas != null) {
                finishCurrentPage(includeFinalNote = false)
            }
            pageNumber += 1
            canvas = sink.startPage(PAGE_WIDTH, PAGE_HEIGHT, pageNumber)
            canvas!!.drawColor(Color.WHITE)

            // Crisp page border
            canvas!!.drawRoundRect(
                RectF(16f, 16f, PAGE_WIDTH - 16f, PAGE_HEIGHT - 16f),
                12f,
                12f,
                outerBorderPaint
            )

            if (includeFullHeader) {
                drawFullHeader()
            } else {
                drawContinuationHeader()
            }
        }

        private fun finishCurrentPage(includeFinalNote: Boolean) {
            val c = canvas ?: return
            val divY = PAGE_HEIGHT - 48f
            val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = dividerColor
                strokeWidth = 1f
            }
            c.drawLine(MARGIN, divY, CONTENT_RIGHT, divY, divPaint)

            if (includeFinalNote) {
                val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = mutedText
                    textSize = 8.5f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                }
                c.drawText(
                    "This report is computer generated. If you find any error, please let me know.",
                    PAGE_WIDTH / 2f,
                    divY + 16f,
                    notePaint
                )
            }

            val pageNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedText
                textSize = 8f
                textAlign = Paint.Align.RIGHT
            }
            c.drawText("Page $pageNumber", CONTENT_RIGHT, divY + 16f, pageNumPaint)

            sink.finishPage()
            canvas = null
        }

        private fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - FOOTER_RESERVED) {
                startNewPage(includeFullHeader = false)
            }
        }

        private fun drawFullHeader() {
            val c = canvas!!
            val headerRect = RectF(MARGIN, 28f, CONTENT_RIGHT, 118f)
            val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    MARGIN, 28f, CONTENT_RIGHT, 118f,
                    Color.parseColor("#E0F2FE"),
                    Color.parseColor("#ECFEFF"),
                    Shader.TileMode.CLAMP
                )
            }
            c.drawRoundRect(headerRect, 10f, 10f, headerFill)
            c.drawRoundRect(headerRect, 10f, 10f, outerBorderPaint)

            // Logo
            val logoSize = 54f
            val logoRect = RectF(MARGIN + 12f, 46f, MARGIN + 12f + logoSize, 46f + logoSize)
            c.drawRoundRect(logoRect, 10f, 10f, whiteFill)
            c.drawRoundRect(logoRect, 10f, 10f, outerBorderPaint)
            val logoBmp = ImageUtils.decodeBitmap(profile.logoBytes)
            if (logoBmp != null) {
                val inset = RectF(logoRect.left + 4f, logoRect.top + 4f, logoRect.right - 4f, logoRect.bottom - 4f)
                c.drawBitmap(logoBmp, null, inset, Paint(Paint.FILTER_BITMAP_FLAG))
                logoBmp.recycle()
            } else {
                drawWaterDroplet(c, logoRect, primaryAqua, cyanAqua)
            }

            val tx = logoRect.right + 12f
            val firmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepAqua
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            c.drawText(firmDisplay, tx, 56f, firmPaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = oceanAqua
                textSize = 9.5f
            }
            var sy = 71f
            if (profile.address.isNotBlank()) {
                c.drawText(truncate(profile.address, 50), tx, sy, subPaint)
                sy += 12f
            }
            if (profile.phone.isNotBlank()) {
                c.drawText("Ph: ${profile.phone}", tx, sy, subPaint)
            }

            // Right title
            val rPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.RIGHT
                color = primaryAqua
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            c.drawText("MONTHLY EARNING &", CONTENT_RIGHT - 12f, 52f, rPaint)
            c.drawText("EXPENSE REPORT", CONTENT_RIGHT - 12f, 64f, rPaint)

            rPaint.color = deepAqua
            rPaint.textSize = 12f
            c.drawText(report.month.displayTitle(), CONTENT_RIGHT - 12f, 82f, rPaint)

            rPaint.color = mutedText
            rPaint.textSize = 8f
            rPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            c.drawText("Generated: ${AppDate.today().ddMmmYyyy()}", CONTENT_RIGHT - 12f, 97f, rPaint)

            y = 134f
        }

        private fun drawContinuationHeader() {
            val c = canvas!!
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepAqua
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            c.drawText("$firmDisplay — Earning & Expense Report (${report.month.displayTitle()})", MARGIN, 40f, titlePaint)
            c.drawLine(MARGIN, 46f, CONTENT_RIGHT, 46f, linePaint)
            y = 60f
        }

        private fun drawSectionHeader(title: String, badgeText: String? = null, badgeColor: Int = primaryAqua) {
            ensureSpace(32f)
            val c = canvas!!
            val barRect = RectF(MARGIN, y, CONTENT_RIGHT, y + 22f)
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepAqua }
            c.drawRoundRect(barRect, 5f, 5f, barPaint)

            val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            c.drawText(title, MARGIN + 10f, y + 14.5f, tPaint)

            if (badgeText != null) {
                val bPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (badgeColor == greenColor) Color.parseColor("#BBF7D0") else Color.parseColor("#E0F2FE")
                    textSize = 9f
                    textAlign = Paint.Align.RIGHT
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                c.drawText(badgeText, CONTENT_RIGHT - 10f, y + 14.5f, bPaint)
            }
            y += 26f
        }

        private fun drawRevenueSection() {
            drawSectionHeader("1. REVENUE SUMMARY", "${report.totalJars} Jars Delivered")
            val rows = buildList {
                add(Triple("Total Jars Delivered", "${report.totalJars} jars", primaryAqua))
                add(Triple("Total Billed (Current Month)", "₹${formatRupeeAmount(report.totalBilled)}", deepAqua))
                add(
                    Triple(
                        "Actual Collected (Cash ₹${formatRupeeAmount(report.cashCollected)} • UPI ₹${formatRupeeAmount(report.upiCollected)})",
                        "₹${formatRupeeAmount(report.actualCollected)}",
                        greenColor
                    )
                )
                add(
                    Triple(
                        "Pending Customer Dues",
                        "₹${formatRupeeAmount(report.totalPendingDues)}",
                        if (report.totalPendingDues > 0) redColor else greenColor
                    )
                )
                if (report.totalAdvanceCredits > 0.0) {
                    add(Triple("Advance Credits (Next Month)", "₹${formatRupeeAmount(report.totalAdvanceCredits)}", greenColor))
                }
            }

            val rowH = 20f
            val tblTop = y
            val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 9f
            }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.RIGHT
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            rows.forEachIndexed { idx, (label, value, vColor) ->
                val c = canvas!!
                val rBot = y + rowH
                if (idx % 2 == 1) c.drawRect(MARGIN, y, CONTENT_RIGHT, rBot, altFillPaint)
                lblPaint.typeface = if (idx == 1 || idx == 2) Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                else Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                c.drawText(label, MARGIN + 10f, y + 13.5f, lblPaint)
                valPaint.color = vColor
                c.drawText(value, CONTENT_RIGHT - 10f, y + 13.5f, valPaint)
                if (idx != rows.lastIndex) c.drawLine(MARGIN, rBot, CONTENT_RIGHT, rBot, linePaint)
                y = rBot
            }
            canvas!!.drawRect(MARGIN, tblTop, CONTENT_RIGHT, y, outerBorderPaint)
            y += 14f
        }

        private fun drawVendorSummarySection() {
            drawSectionHeader("2. VENDOR SUMMARY", "${report.vendorSummaries.size} Vendors")
            if (report.vendorSummaries.isEmpty()) {
                drawSimpleEmptyRow("No vendors recorded for this month.")
                y += 12f
                return
            }

            val colVendor = MARGIN + 8f
            val colJars = MARGIN + 220f
            val colColl = MARGIN + 350f
            val colPayout = CONTENT_RIGHT - 8f

            val drawHeaderRow = {
                val c = canvas!!
                val hRect = RectF(MARGIN, y, CONTENT_RIGHT, y + 18f)
                c.drawRect(hRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E0F2FE") })
                val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = deepAqua
                    textSize = 8.2f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                c.drawText("VENDOR", colVendor, y + 12f, hp)
                hp.textAlign = Paint.Align.RIGHT
                c.drawText("JARS", colJars, y + 12f, hp)
                c.drawText("COLLECTION", colColl, y + 12f, hp)
                c.drawText("STAFF PAYOUT", colPayout, y + 12f, hp)
                c.drawRect(MARGIN, y, CONTENT_RIGHT, y + 18f, outerBorderPaint)
                y += 18f
            }

            ensureSpace(40f)
            drawHeaderRow()

            val rowH = 19f
            val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 8.8f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.RIGHT
                textSize = 8.8f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            report.vendorSummaries.forEachIndexed { idx, v ->
                if (y + rowH > PAGE_HEIGHT - FOOTER_RESERVED) {
                    startNewPage(includeFullHeader = false)
                    drawHeaderRow()
                }
                val c = canvas!!
                if (idx % 2 == 1) c.drawRect(MARGIN, y, CONTENT_RIGHT, y + rowH, altFillPaint)
                c.drawText(truncate(v.vendorName, 26), colVendor, y + 13f, lp)
                rp.color = primaryAqua
                c.drawText("${v.totalJars}", colJars, y + 13f, rp)
                rp.color = greenColor
                c.drawText("₹${formatRupeeAmount(v.totalCollection)}", colColl, y + 13f, rp)
                rp.color = oceanAqua
                c.drawText("₹${formatRupeeAmount(v.staffPayoutTotal)}", colPayout, y + 13f, rp)
                c.drawRect(MARGIN, y, CONTENT_RIGHT, y + rowH, outerBorderPaint)
                y += rowH
            }
            y += 14f
        }

        private fun drawExpenseCategoriesSection() {
            drawSectionHeader(
                "3. EXPENSE BREAKDOWN (ALL 5 CATEGORIES)",
                "Total: ₹${formatRupeeAmount(report.totalExpenses)}"
            )

            val colDate = MARGIN + 8f
            val colNote = MARGIN + 78f
            val colMode = MARGIN + 415f
            val colAmt = CONTENT_RIGHT - 8f

            val catTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepAqua
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val catTotalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = oceanAqua
                textSize = 9f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 8.2f
            }
            val amtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 8.4f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            report.categorySummaries.forEach { catSummary ->
                ensureSpace(44f)
                val c0 = canvas!!
                val subHeaderRect = RectF(MARGIN, y, CONTENT_RIGHT, y + 19f)
                c0.drawRect(subHeaderRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E0F2FE") })
                c0.drawRect(subHeaderRect, outerBorderPaint)
                val statusStr = if (catSummary.isLogged) "Logged" else "Pending"
                c0.drawText("${catSummary.category.displayName} ($statusStr • ${catSummary.entries.size} entries)", colDate, y + 13f, catTitlePaint)
                c0.drawText("Subtotal: ₹${formatRupeeAmount(catSummary.totalAmount)}", colAmt, y + 13f, catTotalPaint)
                y += 19f

                if (catSummary.entries.isEmpty()) {
                    drawSimpleEmptyRow("No entries logged for ${catSummary.category.displayName}.")
                } else {
                    catSummary.entries.forEachIndexed { idx, entry ->
                        val dateLabel = AppDate.fromKey(entry.date)?.ddMmm() ?: entry.date
                        val staffPrefix = if (!entry.staffVendorName.isNullOrBlank()) "[${entry.staffVendorName}] " else ""
                        val noteRaw = (staffPrefix + entry.note.ifBlank { if (entry.amount == 0.0) "No Expense Confirmed" else "—" })
                        val modeLabel = if (entry.paymentMode.equals("UPI", ignoreCase = true)) "UPI" else "CASH"

                        val rowH = 17.5f
                        if (y + rowH > PAGE_HEIGHT - FOOTER_RESERVED) {
                            startNewPage(includeFullHeader = false)
                            val cCont = canvas!!
                            val contRect = RectF(MARGIN, y, CONTENT_RIGHT, y + 17f)
                            cCont.drawRect(contRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E0F2FE") })
                            cCont.drawRect(contRect, outerBorderPaint)
                            cCont.drawText("${catSummary.category.displayName} (continued)", colDate, y + 12f, catTitlePaint)
                            y += 17f
                        }

                        val c = canvas!!
                        if (idx % 2 == 1) c.drawRect(MARGIN, y, CONTENT_RIGHT, y + rowH, altFillPaint)
                        rowPaint.color = mutedText
                        c.drawText(dateLabel, colDate, y + 12f, rowPaint)
                        rowPaint.color = darkText
                        c.drawText(truncate(noteRaw, 60), colNote, y + 12f, rowPaint)
                        rowPaint.color = if (modeLabel == "UPI") primaryAqua else greenColor
                        rowPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        c.drawText(modeLabel, colMode, y + 12f, rowPaint)
                        rowPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                        amtPaint.color = darkText
                        c.drawText("₹${formatRupeeAmount(entry.amount)}", colAmt, y + 12f, amtPaint)
                        c.drawRect(MARGIN, y, CONTENT_RIGHT, y + rowH, outerBorderPaint)
                        y += rowH
                    }
                }
                y += 8f
            }
            y += 6f
        }

        private fun drawNetProfitSection() {
            ensureSpace(112f)
            drawSectionHeader("4. NET PROFIT SUMMARY", report.month.displayTitle())

            val rows = listOf(
                Triple(
                    "Actual Collected − Total Expenses (Net Cash Profit)",
                    "${if (report.netCashProfit < 0) "-" else ""}₹${formatRupeeAmount(kotlin.math.abs(report.netCashProfit))}",
                    if (report.netCashProfit >= 0) greenColor else redColor
                ),
                Triple(
                    "Total Billed − Total Expenses (Net Billed Profit)",
                    "${if (report.netBilledProfit < 0) "-" else ""}₹${formatRupeeAmount(kotlin.math.abs(report.netBilledProfit))}",
                    if (report.netBilledProfit >= 0) greenColor else redColor
                ),
                Triple(
                    "Cash Balance (Collected ₹${formatRupeeAmount(report.cashCollected)} − Expense ₹${formatRupeeAmount(report.cashExpenses)})",
                    "${if (report.cashBalance < 0) "-" else ""}₹${formatRupeeAmount(kotlin.math.abs(report.cashBalance))}",
                    if (report.cashBalance >= 0) deepAqua else redColor
                ),
                Triple(
                    "UPI Balance (Collected ₹${formatRupeeAmount(report.upiCollected)} − Expense ₹${formatRupeeAmount(report.upiExpenses)})",
                    "${if (report.upiBalance < 0) "-" else ""}₹${formatRupeeAmount(kotlin.math.abs(report.upiBalance))}",
                    if (report.upiBalance >= 0) deepAqua else redColor
                )
            )

            val tblTop = y
            val rowH = 22f
            val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 9f
            }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.RIGHT
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            rows.forEachIndexed { idx, (label, value, vColor) ->
                val c = canvas!!
                if (idx == 0) {
                    val bg = if (report.netCashProfit >= 0) greenBg else redBg
                    c.drawRect(MARGIN, y, CONTENT_RIGHT, y + rowH, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
                    lblPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                } else {
                    if (idx % 2 == 1) c.drawRect(MARGIN, y, CONTENT_RIGHT, y + rowH, altFillPaint)
                    lblPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                c.drawText(label, MARGIN + 10f, y + 14.5f, lblPaint)
                valPaint.color = vColor
                c.drawText(value, CONTENT_RIGHT - 10f, y + 14.5f, valPaint)
                if (idx != rows.lastIndex) c.drawLine(MARGIN, y + rowH, CONTENT_RIGHT, y + rowH, linePaint)
                y += rowH
            }
            canvas!!.drawRect(MARGIN, tblTop, CONTENT_RIGHT, y, outerBorderPaint)
            y += 12f
        }

        private fun drawSimpleEmptyRow(text: String) {
            ensureSpace(18f)
            val c = canvas!!
            val rowH = 18f
            c.drawRect(MARGIN, y, CONTENT_RIGHT, y + rowH, outerBorderPaint)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedText
                textSize = 8.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            }
            c.drawText(text, MARGIN + 10f, y + 12f, p)
            y += rowH
        }

        private fun drawWaterDroplet(canvas: Canvas, bounds: RectF, primary: Int, cyan: Int) {
            val w = bounds.width()
            val h = bounds.height()
            val cx = bounds.centerX()
            val top = bounds.top + h * 0.14f
            val bottom = bounds.bottom - h * 0.14f
            val path = Path().apply {
                moveTo(cx, top)
                cubicTo(cx - w * 0.34f, top + h * 0.34f, cx - w * 0.34f, bottom, cx, bottom)
                cubicTo(cx + w * 0.34f, bottom, cx + w * 0.34f, top + h * 0.34f, cx, top)
                close()
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(cx, top, cx, bottom, cyan, primary, Shader.TileMode.CLAMP)
            }
            canvas.drawPath(path, paint)
        }

        private fun truncate(text: String, maxChars: Int): String {
            return if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
        }
    }
}
