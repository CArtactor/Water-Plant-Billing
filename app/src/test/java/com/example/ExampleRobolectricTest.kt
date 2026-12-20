package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BusinessProfileEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.DailyCollectionEntity
import com.example.data.local.ExpenseEntryEntity
import com.example.data.model.BillSlipData
import com.example.data.model.buildMonthlyEarningReport
import com.example.util.AppMonth
import com.example.util.BillDocumentHelper
import com.example.util.EarningReportPdfHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    @Test
    fun `bill slip and branded 640x840 upi qr card pngs render cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val profile = BusinessProfileEntity(
            firmName = "Aman Cooling",
            address = "Sector 4 Water Plant",
            phone = "9876543210",
            defaultRate = 25,
            upiId1 = "amancooling@ybl",
            upiId2 = "9876543210@paytm"
        )
        val slip = BillSlipData(
            customerId = 1L,
            month = AppMonth(2026, 12),
            billNumber = "#AC-DEC-01",
            billingDateFormatted = "19 Dec 2026",
            serialNumber = 1,
            customerName = "Ramesh Kumar",
            customerAddress = "Sector 2",
            customerMobile = "9876543210",
            vendorName = "Rahul",
            presentDays = 20,
            absentDays = 2,
            totalJars = 40,
            ratePerJar = 25,
            currentMonthBill = 1000,
            previousDue = 100,
            totalPayable = 1100,
            amountPaid = 500,
            balanceDue = 600,
            isClosed = true
        )

        val billPng = BillDocumentHelper.renderBillPngFile(context, slip, profile)
        assertTrue(billPng.exists() && billPng.length() > 0L)

        val qrPng = BillDocumentHelper.generateQrCardPng(context, slip, profile)
        assertTrue(qrPng.exists() && qrPng.length() > 0L)

        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(qrPng.absolutePath, opts)
        assertEquals(640, opts.outWidth)
        assertEquals(840, opts.outHeight)
    }

    @Test
    fun `bill slip and qr card render cleanly with advance credit balance`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val profile = BusinessProfileEntity(
            firmName = "Aman Cooling",
            address = "Sector 4 Water Plant",
            phone = "9876543210",
            defaultRate = 25,
            upiId1 = "amancooling@ybl"
        )
        val advanceSlip = BillSlipData(
            customerId = 2L,
            month = AppMonth(2026, 12),
            billNumber = "#AC-DEC-02",
            billingDateFormatted = "19 Dec 2026",
            serialNumber = 2,
            customerName = "Mahesh",
            customerAddress = "Sector 5",
            customerMobile = "9876543212",
            vendorName = "Rahul",
            presentDays = 10,
            absentDays = 0,
            totalJars = 20,
            ratePerJar = 25,
            currentMonthBill = 500,
            previousDue = -100,
            totalPayable = 400,
            amountPaid = 650,
            balanceDue = -250,
            isClosed = false
        )

        val billPng = BillDocumentHelper.renderBillPngFile(context, advanceSlip, profile)
        assertTrue(billPng.exists() && billPng.length() > 0L)

        val qrPng = BillDocumentHelper.generateQrCardPng(context, advanceSlip, profile)
        assertTrue(qrPng.exists() && qrPng.length() > 0L)
    }

    @Test
    fun `earning report generates valid pdf only file with multiple entries`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val month = AppMonth(2026, 12)
        val profile = BusinessProfileEntity(
            firmName = "Aman Cooling",
            address = "Sector 4 Water Plant",
            phone = "9876543210",
            defaultRate = 25
        )
        val c1 = CustomerEntity(1L, 1, "Ramesh", "Sector 2", "9876543210", 25, vendorName = "Rahul")
        val expenses = buildList {
            add(ExpenseEntryEntity(1L, "2026-12", "2026-12-01", "RENT", 5000.0, "CASH", "Plant Rent"))
            add(ExpenseEntryEntity(2L, "2026-12", "2026-12-02", "ELECTRICITY", 1200.0, "UPI", "Power Bill"))
            add(ExpenseEntryEntity(3L, "2026-12", "2026-12-03", "STAFF", 3000.0, "CASH", "Paid to Rahul", "Rahul"))
            add(ExpenseEntryEntity(4L, "2026-12", "2026-12-04", "FUEL", 650.5, "CASH", "Van diesel"))
            for (i in 1..25) {
                add(ExpenseEntryEntity(10L + i, "2026-12", "2026-12-${"%02d".format(i)}", "EXTRA", 50.0, "CASH", "Daily extra item #$i"))
            }
        }
        val collections = listOf(
            DailyCollectionEntity(1L, 1L, "Rahul", "2026-12-05", 8000, "CASH"),
            DailyCollectionEntity(2L, 1L, "Rahul", "2026-12-10", 4000, "UPI")
        )
        val report = buildMonthlyEarningReport(
            month = month,
            customers = listOf(c1),
            bills = emptyList(),
            allCollections = collections,
            allExpenses = expenses
        )
        val renderedPages = mutableListOf<android.graphics.Bitmap>()
        val testSink = object : EarningReportPdfHelper.PdfPageSink {
            override fun startPage(width: Int, height: Int, pageNumber: Int): android.graphics.Canvas {
                val bmp = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
                renderedPages.add(bmp)
                return android.graphics.Canvas(bmp)
            }

            override fun finishPage() = Unit
        }
        val pageCount = EarningReportPdfHelper.renderReportToSink(testSink, report, profile)
        assertTrue("Expected multi-page report for 29 entries, got $pageCount", pageCount >= 2)
        assertEquals(pageCount, renderedPages.size)
        renderedPages.forEach { bmp ->
            assertEquals(595, bmp.width)
            assertEquals(842, bmp.height)
            bmp.recycle()
        }
    }

    @Test
    fun `bundled splash video raw resource exists and is non-empty`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bytesRead = context.resources.openRawResource(R.raw.splash_video).use { input ->
            val buffer = ByteArray(4096)
            var total = 0
            while (true) {
                val n = input.read(buffer)
                if (n <= 0) break
                total += n
            }
            total
        }
        assertTrue("Expected bundled splash_video.mp4 to be non-empty, got $bytesRead bytes", bytesRead > 1024)
        val aquaColor = context.getColor(R.color.splash_aqua)
        assertEquals(0xFF0284C7.toInt(), aquaColor)
    }
}
