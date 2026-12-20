package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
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
import com.example.data.model.BillSlipData
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder

object BillDocumentHelper {

    fun buildCustomShareMessage(slip: BillSlipData, firmName: String): String {
        val cleanFirm = firmName.ifBlank { "Aman Cooling" }
        val cleanBillNo = slip.billNumber.removePrefix("#")
        val monthName = slip.month.monthFullName()
        val nextMonthName = slip.month.next().monthFullName()
        return when {
            slip.balanceDue > 0 ->
                "Hello ${slip.customerName}, your $monthName month due for $cleanFirm (#$cleanBillNo) is ₹${slip.balanceDue}. Please pay before the 10th of $nextMonthName to continue your service. Thank you!"
            slip.balanceDue < 0 ->
                "Hello ${slip.customerName}, your $monthName water bill from $cleanFirm (#$cleanBillNo) is fully paid with an advance credit of ₹${kotlin.math.abs(slip.balanceDue)} for next month. Thank you!"
            else ->
                "Hello ${slip.customerName}, your $monthName water bill from $cleanFirm (#$cleanBillNo) is fully paid (₹0 due). Thank you!"
        }
    }

    fun printOrSavePdf(
        context: Context,
        slip: BillSlipData,
        profile: BusinessProfileEntity
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = "${profile.firmName.ifBlank { "Aman Cooling" }}_${slip.billNumber.removePrefix("#")}"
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
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val pdf = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = pdf.startPage(pageInfo)
                try {
                    // Scale 1080x1528 design coordinate space cleanly onto 595x842 A4 points
                    val canvas = page.canvas
                    canvas.save()
                    val scale = 595f / 1080f
                    canvas.scale(scale, scale)
                    drawBillSlipOnCanvas(
                        canvas = canvas,
                        width = 1080f,
                        height = 1528f,
                        slip = slip,
                        profile = profile
                    )
                    canvas.restore()
                    pdf.finishPage(page)

                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                        return
                    }
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    pdf.close()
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

    fun renderBillPngFile(
        context: Context,
        slip: BillSlipData,
        profile: BusinessProfileEntity
    ): File {
        val width = 1080
        val height = 1528
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawBillSlipOnCanvas(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            slip = slip,
            profile = profile
        )

        val dir = File(context.cacheDir, "shared_bills").apply { mkdirs() }
        val safeBill = slip.billNumber.replace("#", "").replace("[^A-Za-z0-9_-]".toRegex(), "_")
        val file = File(dir, "Bill_${safeBill}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        return file
    }

    fun hasQrCardContent(profile: BusinessProfileEntity): Boolean {
        return profile.upiQrBytes != null ||
            profile.upiId1.isNotBlank() ||
            profile.upiId2.isNotBlank()
    }

    fun generateQrCardPng(
        context: Context,
        slip: BillSlipData,
        profile: BusinessProfileEntity
    ): File {
        val width = 640
        val height = 840
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawQrCardOnCanvas(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            slip = slip,
            profile = profile
        )

        val dir = File(context.cacheDir, "shared_bills").apply { mkdirs() }
        val safeBill = slip.billNumber.replace("#", "").replace("[^A-Za-z0-9_-]".toRegex(), "_")
        val file = File(dir, "UPI_QR_${safeBill}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        return file
    }

    fun shareBillPngAndMessage(
        context: Context,
        slip: BillSlipData,
        profile: BusinessProfileEntity
    ) {
        val billPngFile = renderBillPngFile(context, slip, profile)
        val authority = "${context.packageName}.fileprovider"
        val billUri: Uri = FileProvider.getUriForFile(context, authority, billPngFile)
        val message = buildCustomShareMessage(slip, profile.firmName)

        if (hasQrCardContent(profile)) {
            val qrCardFile = generateQrCardPng(context, slip, profile)
            val qrUri: Uri = FileProvider.getUriForFile(context, authority, qrCardFile)
            val uris = arrayListOf(billUri, qrUri)

            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/png"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData = ClipData.newRawUri("Bill Slip", billUri).apply {
                    addItem(ClipData.Item(qrUri))
                }
            }
            context.startActivity(Intent.createChooser(intent, "Share Bill & UPI QR"))
        } else {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, billUri)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData = ClipData.newRawUri("Bill Slip", billUri)
            }
            context.startActivity(Intent.createChooser(intent, "Share Bill Slip"))
        }
    }

    fun openWhatsAppDirect(
        context: Context,
        slip: BillSlipData,
        profile: BusinessProfileEntity
    ): Boolean {
        val digits = slip.customerMobile.filter { it.isDigit() }
        if (digits.length < 10) return false
        val tenDigit = digits.takeLast(10)
        val message = buildCustomShareMessage(slip, profile.firmName)
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/91$tenDigit?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Unified 1080x1528 high-resolution Canvas renderer used by both PDF Print and PNG Share.
     * Guarantees generous vertical padding so the Stamp box NEVER touches the bottom divider line.
     */
    private fun drawBillSlipOnCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        slip: BillSlipData,
        profile: BusinessProfileEntity
    ) {
        // Pure crisp white background
        canvas.drawColor(Color.WHITE)

        val deepAqua = Color.parseColor("#0C4A6E")
        val oceanAqua = Color.parseColor("#0369A1")
        val primaryAqua = Color.parseColor("#0284C7")
        val cyanAqua = Color.parseColor("#06B6D4")
        val lightAquaBg = Color.parseColor("#F0F9FF")
        val borderAqua = Color.parseColor("#BAE6FD")
        val redNameColor = Color.parseColor("#DC2626")
        val blueAddressColor = Color.parseColor("#1D4ED8")
        val blueBoxBg = Color.parseColor("#EFF6FF")
        val blueBoxBorder = Color.parseColor("#BFDBFE")
        val greenColor = Color.parseColor("#16A34A")
        val greenBg = Color.parseColor("#DCFCE7")
        val redBg = Color.parseColor("#FEE2E2")
        val darkText = Color.parseColor("#0F172A")
        val mutedText = Color.parseColor("#475569")

        val margin = 56f
        val contentRight = width - margin
        val contentWidth = contentRight - margin

        // Outer crisp slip card border
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderAqua
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(
            RectF(28f, 28f, width - 28f, height - 28f),
            24f,
            24f,
            outerPaint
        )

        // Top Aqua Header Banner
        val headerRect = RectF(margin, 54f, contentRight, 240f)
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                margin, 54f, contentRight, 240f,
                Color.parseColor("#E0F2FE"),
                Color.parseColor("#ECFEFF"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(headerRect, 20f, 20f, headerBgPaint)
        canvas.drawRoundRect(headerRect, 20f, 20f, outerPaint)

        // Logo box (Left inside header)
        val logoSize = 96f
        val logoLeft = margin + 24f
        val logoTop = 78f
        val logoRect = RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize)
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(logoRect, 18f, 18f, whiteFill)
        canvas.drawRoundRect(logoRect, 18f, 18f, outerPaint)

        val logoBitmap = ImageUtils.decodeBitmap(profile.logoBytes)
        if (logoBitmap != null) {
            val inset = RectF(logoLeft + 6f, logoTop + 6f, logoLeft + logoSize - 6f, logoTop + logoSize - 6f)
            canvas.drawBitmap(logoBitmap, null, inset, Paint(Paint.FILTER_BITMAP_FLAG))
            logoBitmap.recycle()
        } else {
            drawWaterDroplet(canvas, logoRect, primaryAqua, cyanAqua)
        }

        // Firm Name, Address & Phone (Center-Left)
        val textLeft = logoLeft + logoSize + 22f
        val firmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepAqua
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val firmDisplay = profile.firmName.ifBlank { "Aman Cooling" }
        canvas.drawText(firmDisplay, textLeft, 118f, firmPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = oceanAqua
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        var subY = 152f
        if (profile.address.isNotBlank()) {
            canvas.drawText(truncateText(profile.address, 42), textLeft, subY, subPaint)
            subY += 28f
        } else {
            canvas.drawText("Water Plant Attendance & Billing", textLeft, subY, subPaint)
            subY += 28f
        }
        if (profile.phone.isNotBlank()) {
            canvas.drawText("Ph: ${profile.phone}", textLeft, subY, subPaint)
        }

        // Right side of Header: BILL SLIP, Bill Number (#AC-MMM-NN), Date below it
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.RIGHT
        }
        rightPaint.color = primaryAqua
        rightPaint.textSize = 22f
        rightPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("BILL SLIP", contentRight - 22f, 102f, rightPaint)

        rightPaint.color = deepAqua
        rightPaint.textSize = 30f
        canvas.drawText(slip.billNumber, contentRight - 22f, 146f, rightPaint)

        rightPaint.color = mutedText
        rightPaint.textSize = 20f
        rightPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Date: ${slip.billingDateFormatted}", contentRight - 22f, 182f, rightPaint)

        // Customer Section Box
        var y = 268f
        val custRect = RectF(margin, y, contentRight, y + 232f)
        val blueBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blueBoxBg }
        val blueBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = blueBoxBorder
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(custRect, 18f, 18f, blueBoxPaint)
        canvas.drawRoundRect(custRect, 18f, 18f, blueBorderPaint)

        // Sl. No. & Status badge inside customer section
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepAqua
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Sl. No. #${slip.serialNumber}", margin + 22f, y + 40f, badgePaint)

        val statusLabel = if (slip.isClosed) "MONTH CLOSED" else "LIVE ESTIMATE"
        val statusPillW = 210f
        val statusPillRect = RectF(contentRight - statusPillW - 20f, y + 16f, contentRight - 20f, y + 54f)
        val statusBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (slip.isClosed) greenBg else Color.parseColor("#E0F2FE")
        }
        canvas.drawRoundRect(statusPillRect, 20f, 20f, statusBgPaint)
        val statusTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (slip.isClosed) greenColor else deepAqua
            textSize = 19f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(statusLabel, statusPillRect.centerX(), statusPillRect.centerY() + 7f, statusTextPaint)

        // Red Customer Name
        val custNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = redNameColor
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(truncateText(slip.customerName, 34), margin + 22f, y + 88f, custNamePaint)

        // Blue Address
        val addrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = blueAddressColor
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "Address: ${truncateText(slip.customerAddress.ifBlank { "—" }, 54)}",
            margin + 22f,
            y + 126f,
            addrPaint
        )

        // Vendor Name
        val vendorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepAqua
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "Vendor: ${truncateText(slip.vendorName.ifBlank { "Unassigned" }, 46)}",
            margin + 22f,
            y + 164f,
            vendorPaint
        )

        // Mobile & Billing Month
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Mobile: ${slip.customerMobile.ifBlank { "—" }}", margin + 22f, y + 202f, metaPaint)

        val monthRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = oceanAqua
            textSize = 22f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Billing Month: ${slip.month.displayTitle()}", contentRight - 20f, y + 202f, monthRightPaint)

        // Particulars Table
        y = 528f
        val tableHeaderHeight = 54f
        val rowHeight = 54f
        val previousRow = if (slip.previousDue < 0) {
            Triple("Advance Credit Carry Forward", "-₹${kotlin.math.abs(slip.previousDue)}", greenColor)
        } else {
            Triple("Previous Due Carry Forward", "₹${slip.previousDue}", if (slip.previousDue > 0) redNameColor else darkText)
        }
        val balanceRow = when {
            slip.balanceDue > 0 -> Triple("Balance Due", "₹${slip.balanceDue}", redNameColor)
            slip.balanceDue == 0 -> Triple("Balance Due", "₹0 (Settled)", greenColor)
            else -> Triple("Advance Credit (Next Month)", "₹${kotlin.math.abs(slip.balanceDue)}", greenColor)
        }
        val rows = listOf(
            Triple("Present Days", "${slip.presentDays} days", darkText),
            Triple("Absent Days", "${slip.absentDays} days", redNameColor),
            Triple("Total Jars Delivered", "${slip.totalJars} jars", primaryAqua),
            Triple("Rate per Jar", "₹${slip.ratePerJar}", darkText),
            Triple("Current Month Bill", "₹${slip.currentMonthBill}", deepAqua),
            previousRow,
            Triple("Total Payable", "₹${slip.totalPayable}", deepAqua),
            Triple("Amount Paid", "₹${slip.amountPaid}", greenColor),
            balanceRow
        )

        val tableBottom = y + tableHeaderHeight + rows.size * rowHeight
        val tableRect = RectF(margin, y, contentRight, tableBottom)

        // Table Header Fill
        val tblHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepAqua }
        val headerPath = Path().apply {
            addRoundRect(
                RectF(margin, y, contentRight, y + tableHeaderHeight),
                floatArrayOf(16f, 16f, 16f, 16f, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
        }
        canvas.drawPath(headerPath, tblHeaderPaint)

        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("PARTICULARS", margin + 24f, y + 36f, thPaint)
        thPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("DETAILS / AMOUNT", contentRight - 24f, y + 36f, thPaint)

        val rowLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 23f
            color = darkText
        }
        val rowValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 24f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderAqua
            strokeWidth = 1.6f
        }
        val altRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightAquaBg }
        val balanceRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (slip.balanceDue > 0) redBg else greenBg
        }

        rows.forEachIndexed { idx, (label, value, valColor) ->
            val rTop = y + tableHeaderHeight + idx * rowHeight
            val rBot = rTop + rowHeight
            val isLast = idx == rows.lastIndex
            if (isLast) {
                val lastPath = Path().apply {
                    addRoundRect(
                        RectF(margin, rTop, contentRight, rBot),
                        floatArrayOf(0f, 0f, 0f, 0f, 16f, 16f, 16f, 16f),
                        Path.Direction.CW
                    )
                }
                canvas.drawPath(lastPath, balanceRowPaint)
            } else if (idx % 2 == 1) {
                canvas.drawRect(margin, rTop, contentRight, rBot, altRowPaint)
            }

            rowLabelPaint.typeface = if (idx >= 6) {
                Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            } else {
                Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            canvas.drawText(label, margin + 24f, rTop + 37f, rowLabelPaint)

            rowValPaint.color = valColor
            rowValPaint.textSize = if (isLast) 28f else 24f
            canvas.drawText(value, contentRight - 24f, rTop + 38f, rowValPaint)

            if (!isLast) {
                canvas.drawLine(margin, rBot, contentRight, rBot, linePaint)
            }
        }
        canvas.drawRoundRect(tableRect, 16f, 16f, outerPaint)

        // Footer Section (Generous vertical space between table, UPI/Stamp boxes, and bottom divider!)
        val footerTop = tableBottom + 44f
        val dividerY = height - 120f

        // Left: Thank you for choosing Aman Cooling! + optional UPI IDs box
        val thankPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText("Thank you for choosing", margin + 6f, footerTop + 34f, thankPaint)
        val firmHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepAqua
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("$firmDisplay!", margin + 6f, footerTop + 74f, firmHighlightPaint)

        val savedUpis = listOf(profile.upiId1.trim(), profile.upiId2.trim()).filter { it.isNotEmpty() }
        if (savedUpis.isNotEmpty()) {
            val upiBoxLeft = margin + 4f
            val upiBoxTop = footerTop + 94f
            val upiBoxRight = contentRight - 310f
            val upiBoxHeight = if (savedUpis.size == 1) 104f else 138f
            val upiBoxBottom = (upiBoxTop + upiBoxHeight).coerceAtMost(dividerY - 28f)
            val upiRect = RectF(upiBoxLeft, upiBoxTop, upiBoxRight, upiBoxBottom)

            val upiFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightAquaBg }
            val upiBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderAqua
                style = Paint.Style.STROKE
                strokeWidth = 2.2f
            }
            canvas.drawRoundRect(upiRect, 14f, 14f, upiFillPaint)
            canvas.drawRoundRect(upiRect, 14f, 14f, upiBorderPaint)

            val upiTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepAqua
                textSize = 21f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Get payment on this UPI:", upiBoxLeft + 18f, upiBoxTop + 34f, upiTitlePaint)

            val upiIdPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 23f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            var idY = upiBoxTop + 70f
            savedUpis.forEach { upi ->
                canvas.drawText(truncateText(upi, 34), upiBoxLeft + 18f, idY, upiIdPaint)
                idY += 34f
            }
        }

        // Right: ONLY a clean dashed STAMP box (NO "Authorized Signatory", generous clearance above dividerY)
        val stampBoxW = 280f
        val stampBoxH = 156f
        val stampLeft = contentRight - stampBoxW
        val stampTop = footerTop + 8f
        val stampBottom = (stampTop + stampBoxH).coerceAtMost(dividerY - 40f)
        val stampRect = RectF(stampLeft, stampTop, contentRight, stampBottom)

        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            pathEffect = DashPathEffect(floatArrayOf(12f, 9f), 0f)
        }
        canvas.drawRoundRect(stampRect, 14f, 14f, dashPaint)

        val blackStamp = ImageUtils.convertStampToBlackInk(profile.stampBytes)
        if (blackStamp != null) {
            val pad = 14f
            val availW = stampRect.width() - pad * 2
            val availH = stampRect.height() - pad * 2
            val bmpRatio = blackStamp.width.toFloat() / blackStamp.height.toFloat().coerceAtLeast(1f)
            val boxRatio = availW / availH.coerceAtLeast(1f)
            val drawW: Float
            val drawH: Float
            if (bmpRatio > boxRatio) {
                drawW = availW
                drawH = availW / bmpRatio
            } else {
                drawH = availH
                drawW = availH * bmpRatio
            }
            val cx = stampRect.centerX()
            val cy = stampRect.centerY()
            val dst = RectF(cx - drawW / 2f, cy - drawH / 2f, cx + drawW / 2f, cy + drawH / 2f)
            canvas.drawBitmap(blackStamp, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            blackStamp.recycle()
        } else {
            val stampLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 24f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.16f
            }
            canvas.drawText("STAMP", stampRect.centerX(), stampRect.centerY() + 8f, stampLabelPaint)
        }

        // Clean Divider Line + Centered Italic Note
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 2f
        }
        canvas.drawLine(margin, dividerY, contentRight, dividerY, dividerPaint)

        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        canvas.drawText(
            "This bill is computer generated. If you find any error, please let me know.",
            width / 2f,
            dividerY + 48f,
            notePaint
        )
    }

    /**
     * Branded 640x840 UPI QR Payment Card PNG rendered locally offline.
     */
    private fun drawQrCardOnCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        slip: BillSlipData,
        profile: BusinessProfileEntity
    ) {
        canvas.drawColor(Color.WHITE)

        val primaryAqua = Color.parseColor("#0284C7")
        val deepAqua = Color.parseColor("#0C4A6E")
        val oceanAqua = Color.parseColor("#0369A1")
        val borderAqua = Color.parseColor("#BAE6FD")
        val lightAquaBg = Color.parseColor("#F0F9FF")
        val blueBoxBg = Color.parseColor("#EFF6FF")
        val redColor = Color.parseColor("#DC2626")
        val redBg = Color.parseColor("#FEE2E2")
        val greenColor = Color.parseColor("#16A34A")
        val greenBg = Color.parseColor("#DCFCE7")
        val darkText = Color.parseColor("#0F172A")
        val mutedText = Color.parseColor("#475569")

        // Outer #0284C7 aqua border
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryAqua
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(
            RectF(14f, 14f, width - 14f, height - 14f),
            24f,
            24f,
            outerBorderPaint
        )

        val margin = 36f
        val contentRight = width - margin
        val firmDisplay = profile.firmName.ifBlank { "Aman Cooling" }

        // Header Band
        val headerRect = RectF(margin, 34f, contentRight, 210f)
        val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                margin, 34f, contentRight, 210f,
                Color.parseColor("#E0F2FE"),
                Color.parseColor("#ECFEFF"),
                Shader.TileMode.CLAMP
            )
        }
        val thinAquaBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderAqua
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(headerRect, 18f, 18f, headerFill)
        canvas.drawRoundRect(headerRect, 18f, 18f, thinAquaBorder)

        val firmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepAqua
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(firmDisplay, width / 2f, 82f, firmPaint)

        val billMonthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = oceanAqua
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "${slip.billNumber} • ${slip.month.displayTitle()}",
            width / 2f,
            118f,
            billMonthPaint
        )

        // Pending Due / Settled / Advance Credit Badge
        val isDue = slip.balanceDue > 0
        val dueText = when {
            slip.balanceDue > 0 -> "Pending Due: ₹${slip.balanceDue}"
            slip.balanceDue < 0 -> "Advance Credit: ₹${kotlin.math.abs(slip.balanceDue)}"
            else -> "Full Paid (₹0 Due)"
        }
        val badgeW = 350f
        val badgeRect = RectF((width - badgeW) / 2f, 140f, (width + badgeW) / 2f, 186f)
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDue) redBg else greenBg
        }
        val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDue) redColor else greenColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(badgeRect, 24f, 24f, badgeFill)
        canvas.drawRoundRect(badgeRect, 24f, 24f, badgeBorder)

        val dueTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDue) redColor else greenColor
            textSize = 22f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(dueText, badgeRect.centerX(), badgeRect.centerY() + 8f, dueTextPaint)

        // Center Framed UPI QR Code Box
        val qrFrameSize = 310f
        val qrFrameLeft = (width - qrFrameSize) / 2f
        val qrFrameTop = 236f
        val qrFrameRect = RectF(qrFrameLeft, qrFrameTop, qrFrameLeft + qrFrameSize, qrFrameTop + qrFrameSize)

        val qrBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightAquaBg }
        val qrFrameBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryAqua
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(qrFrameRect, 22f, 22f, qrBgPaint)
        canvas.drawRoundRect(qrFrameRect, 22f, 22f, qrFrameBorder)

        val innerRect = RectF(
            qrFrameLeft + 16f,
            qrFrameTop + 16f,
            qrFrameLeft + qrFrameSize - 16f,
            qrFrameTop + qrFrameSize - 16f
        )
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(innerRect, 14f, 14f, whiteFill)

        val qrBitmap = ImageUtils.decodeBitmap(profile.upiQrBytes)
        if (qrBitmap != null) {
            val pad = 10f
            val availW = innerRect.width() - pad * 2
            val availH = innerRect.height() - pad * 2
            val bmpRatio = qrBitmap.width.toFloat() / qrBitmap.height.toFloat().coerceAtLeast(1f)
            val drawW: Float
            val drawH: Float
            if (bmpRatio > 1f) {
                drawW = availW
                drawH = availW / bmpRatio
            } else {
                drawH = availH
                drawW = availH * bmpRatio
            }
            val cx = innerRect.centerX()
            val cy = innerRect.centerY()
            val dst = RectF(cx - drawW / 2f, cy - drawH / 2f, cx + drawW / 2f, cy + drawH / 2f)
            canvas.drawBitmap(qrBitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            qrBitmap.recycle()
        } else {
            val noQrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = deepAqua
                textSize = 24f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("UPI PAYMENT", innerRect.centerX(), innerRect.centerY() + 8f, noQrPaint)
        }

        // Bold Caption below QR
        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepAqua
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Get payment done on this UPI", width / 2f, 590f, captionPaint)

        // Boxed UPI ID rows
        val upiRows = buildList {
            if (profile.upiId1.isNotBlank()) add("UPI ID 1" to profile.upiId1.trim())
            if (profile.upiId2.isNotBlank()) add("UPI ID 2" to profile.upiId2.trim())
        }
        var rowY = 616f
        val rowH = 54f
        val rowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blueBoxBg }
        val rowLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = oceanAqua
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 21f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        upiRows.forEach { (lbl, upiVal) ->
            val rRect = RectF(margin, rowY, contentRight, rowY + rowH)
            canvas.drawRoundRect(rRect, 14f, 14f, rowFill)
            canvas.drawRoundRect(rRect, 14f, 14f, thinAquaBorder)
            canvas.drawText(lbl, margin + 18f, rRect.centerY() + 6f, rowLabelPaint)
            canvas.drawText(truncateText(upiVal, 30), contentRight - 18f, rRect.centerY() + 7f, rowValuePaint)
            rowY += rowH + 14f
        }

        // Bottom Italic Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 21f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        canvas.drawText("Thank you for choosing $firmDisplay!", width / 2f, height - 38f, footerPaint)
    }

    private fun drawWaterDroplet(
        canvas: Canvas,
        bounds: RectF,
        primaryColor: Int,
        cyanColor: Int
    ) {
        val w = bounds.width()
        val h = bounds.height()
        val cx = bounds.centerX()
        val top = bounds.top + h * 0.14f
        val bottom = bounds.bottom - h * 0.14f
        val path = Path().apply {
            moveTo(cx, top)
            cubicTo(
                cx - w * 0.34f, top + h * 0.34f,
                cx - w * 0.34f, bottom,
                cx, bottom
            )
            cubicTo(
                cx + w * 0.34f, bottom,
                cx + w * 0.34f, top + h * 0.34f,
                cx, top
            )
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx, top, cx, bottom,
                cyanColor, primaryColor,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(path, paint)
    }

    private fun truncateText(text: String, maxChars: Int): String {
        return if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
    }
}
