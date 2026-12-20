package com.example

import com.example.data.local.AttendanceEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.DailyCollectionEntity
import com.example.data.local.ExpenseEntryEntity
import com.example.data.local.MonthlyPaymentEntity
import com.example.data.model.BillSlipData
import com.example.data.model.ExpenseCategory
import com.example.data.model.buildExpenseGateMessage
import com.example.data.model.buildMonthlyEarningReport
import com.example.data.model.buildVendorDailySummaries
import com.example.data.model.buildVendorOverviewSummaries
import com.example.data.model.buildVendorPendingDuesShareMessage
import com.example.data.model.formatBillNumber
import com.example.data.model.formatReminderTime
import com.example.data.model.formatRupeeAmount
import com.example.data.model.getMissingExpenseCategories
import com.example.data.model.normalizeVendorName
import com.example.data.model.validateCustomerInput
import com.example.data.repository.AmanCoolingRepository
import com.example.util.AppDate
import com.example.util.AppMonth
import com.example.util.BillDocumentHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmanCoolingBillingTest {

    @Test
    fun monthDaysCountHandles28_29_30_31() {
        assertEquals(29, AppMonth(2024, 2).daysInMonth())
        assertEquals(28, AppMonth(2025, 2).daysInMonth())
        assertEquals(30, AppMonth(2026, 11).daysInMonth())
        assertEquals(31, AppMonth(2026, 12).daysInMonth())
    }

    @Test
    fun billNumberFormatHasNoYearOrDate() {
        assertEquals("#AC-DEC-01", formatBillNumber(AppMonth(2026, 12), 1))
        assertEquals("#AC-JAN-12", formatBillNumber(AppMonth(2027, 1), 12))
    }

    @Test
    fun carryForwardAndFullPaidCalculationWorks() {
        val nov = AppMonth(2026, 11)
        val dec = AppMonth(2026, 12)
        val customer = CustomerEntity(
            id = 1L,
            serialNumber = 1,
            name = "Ramesh Kumar",
            address = "Main Market",
            mobile = "9876543210",
            ratePerJar = 25,
            openingDue = 100,
            createdAt = AppDate(2026, 11, 1).toEpochMillis(),
            vendorName = "Rahul"
        )
        val attendance = listOf(
            AttendanceEntity("2026-11-01", 1L, 2), // 50
            AttendanceEntity("2026-11-02", 1L, 0), // Absent
            AttendanceEntity("2026-12-05", 1L, 3)  // 75
        )
        val payments = listOf(
            MonthlyPaymentEntity("2026-11", 1L, 80) // Nov payable = 100 + 50 = 150, paid 80 -> due 70
        )

        val novBill = AmanCoolingRepository.calculateMonthlyBills(
            month = nov,
            customers = listOf(customer),
            allAttendance = attendance,
            allPayments = payments,
            allSnapshots = emptyList()
        ).first()

        assertEquals(1, novBill.presentDays)
        assertEquals(1, novBill.absentDays)
        assertEquals(2, novBill.totalJars)
        assertEquals(50, novBill.currentMonthBill)
        assertEquals(100, novBill.previousDue)
        assertEquals(150, novBill.totalPayable)
        assertEquals(80, novBill.amountPaid)
        assertEquals(70, novBill.balanceDue)

        val decBill = AmanCoolingRepository.calculateMonthlyBills(
            month = dec,
            customers = listOf(customer),
            allAttendance = attendance,
            allPayments = payments,
            allSnapshots = emptyList()
        ).first()

        assertEquals(70, decBill.previousDue)
        assertEquals(75, decBill.currentMonthBill)
        assertEquals(145, decBill.totalPayable)
        assertEquals(145, decBill.balanceDue)

        // Mark Nov full paid -> Dec previous due becomes 0
        val fullPaidPayments = listOf(MonthlyPaymentEntity("2026-11", 1L, 150))
        val decAfterFullPaid = AmanCoolingRepository.calculateMonthlyBills(
            month = dec,
            customers = listOf(customer),
            allAttendance = attendance,
            allPayments = fullPaidPayments,
            allSnapshots = emptyList()
        ).first()
        assertEquals(0, decAfterFullPaid.previousDue)
        assertEquals(75, decAfterFullPaid.balanceDue)

        val csv = AmanCoolingRepository.generateMonthCsv(dec, listOf(decAfterFullPaid))
        assertTrue(csv.lines().first().contains(",Vendor,"))
        assertTrue(csv.contains("\"Rahul\""))
    }

    @Test
    fun vendorNormalizationAndSummariesGroupProperly() {
        assertEquals("Rahul Kumar", normalizeVendorName("  Rahul   Kumar  "))

        val c1 = CustomerEntity(1L, 1, "A", "Addr 1", "9876543210", 25, vendorName = "  Rahul   ")
        val c2 = CustomerEntity(2L, 2, "B", "Addr 2", "9876543211", 25, vendorName = "rahul")
        val c3 = CustomerEntity(3L, 3, "C", "Addr 3", "9876543212", 25, vendorName = "Rahul")
        val c4 = CustomerEntity(4L, 4, "D", "Addr 4", "9876543213", 25, vendorName = "Unassigned")

        val attendance = mapOf(
            1L to AttendanceEntity("2026-12-19", 1L, 3),
            2L to AttendanceEntity("2026-12-19", 2L, 0)
            // c3 and c4 unmarked (pending)
        )

        val summaries = buildVendorDailySummaries(listOf(c4, c1, c2, c3), attendance)
        assertEquals(2, summaries.size)

        val rahul = summaries[0]
        assertEquals("Rahul", rahul.vendorName)
        assertEquals(3, rahul.totalCustomers)
        assertEquals(3, rahul.totalJars)
        assertEquals(1, rahul.presentCount)
        assertEquals(1, rahul.absentCount)
        assertEquals(1, rahul.pendingCount)

        val unassigned = summaries[1]
        assertEquals("Unassigned", unassigned.vendorName)
        assertEquals(1, unassigned.totalCustomers)
        assertEquals(0, unassigned.totalJars)
        assertEquals(1, unassigned.pendingCount)
    }

    @Test
    fun strictCustomerValidationEnforcesAllFieldsAndTenDigitMobile() {
        val valid = validateCustomerInput("Ramesh", "Sector 4", "9876543210", "Rahul")
        assertTrue(valid.isValid)

        val emptyAll = validateCustomerInput("  ", "", "", "  ")
        assertFalse(emptyAll.isValid)
        assertEquals("Customer Name is required.", emptyAll.nameError)
        assertEquals("Address is required.", emptyAll.addressError)
        assertEquals("Mobile number is required.", emptyAll.mobileError)
        assertEquals("Vendor Name is required.", emptyAll.vendorError)

        val nineDigits = validateCustomerInput("Ramesh", "Sector 4", "987654321", "Rahul")
        assertEquals("Mobile number must be exactly 10 digits (currently 9 digits).", nineDigits.mobileError)

        val elevenDigits = validateCustomerInput("Ramesh", "Sector 4", "98765432101", "Rahul")
        assertEquals("Mobile number must be exactly 10 digits (currently 11 digits).", elevenDigits.mobileError)

        val nonDigits = validateCustomerInput("Ramesh", "Sector 4", "98765abc10", "Rahul")
        assertEquals("Mobile number must contain digits (0–9) only.", nonDigits.mobileError)

        val symbol = validateCustomerInput("Ramesh", "Sector 4", "+919876543210", "Rahul")
        assertEquals("Mobile number must contain digits (0–9) only.", symbol.mobileError)
    }

    @Test
    fun customShareMessagesMatchDueAndPaidFormats() {
        val baseSlip = BillSlipData(
            customerId = 1L,
            month = AppMonth(2026, 12),
            billNumber = "#AC-DEC-01",
            billingDateFormatted = "19 Dec 2026",
            serialNumber = 1,
            customerName = "Ramesh",
            customerAddress = "Sector 2",
            customerMobile = "9876543210",
            vendorName = "Rahul",
            presentDays = 10,
            absentDays = 1,
            totalJars = 20,
            ratePerJar = 25,
            currentMonthBill = 500,
            previousDue = 0,
            totalPayable = 500,
            amountPaid = 200,
            balanceDue = 300,
            isClosed = true
        )

        val dueMsg = BillDocumentHelper.buildCustomShareMessage(baseSlip, "Aman Cooling")
        assertEquals(
            "Hello Ramesh, your December month due for Aman Cooling (#AC-DEC-01) is ₹300. Please pay before the 10th of January to continue your service. Thank you!",
            dueMsg
        )

        val paidMsg = BillDocumentHelper.buildCustomShareMessage(baseSlip.copy(balanceDue = 0), "Aman Cooling")
        assertEquals(
            "Hello Ramesh, your December water bill from Aman Cooling (#AC-DEC-01) is fully paid (₹0 due). Thank you!",
            paidMsg
        )

        val advanceMsg = BillDocumentHelper.buildCustomShareMessage(baseSlip.copy(balanceDue = -150), "Aman Cooling")
        assertEquals(
            "Hello Ramesh, your December water bill from Aman Cooling (#AC-DEC-01) is fully paid with an advance credit of ₹150 for next month. Thank you!",
            advanceMsg
        )
    }

    @Test
    fun dailyCollectionsAndAdvanceCreditCarryForwardCorrectly() {
        val nov = AppMonth(2026, 11)
        val dec = AppMonth(2026, 12)
        val c1 = CustomerEntity(
            id = 1L,
            serialNumber = 1,
            name = "Ramesh",
            address = "Sector 1",
            mobile = "9876543210",
            ratePerJar = 25,
            openingDue = 0,
            createdAt = AppDate(2026, 11, 1).toEpochMillis(),
            vendorName = "Rahul"
        )
        val attendance = listOf(
            AttendanceEntity("2026-11-01", 1L, 4), // 100
            AttendanceEntity("2026-12-01", 1L, 10) // 250
        )
        val collections = listOf(
            DailyCollectionEntity(id = 1L, customerId = 1L, vendorName = "Rahul", date = "2026-11-01", amount = 120, paymentMode = "CASH"),
            DailyCollectionEntity(id = 2L, customerId = 1L, vendorName = "Rahul", date = "2026-11-02", amount = 80, paymentMode = "UPI")
        )
        val payments = listOf(
            MonthlyPaymentEntity("2026-11", 1L, 50) // manual paid on Bills tab
        )
        // Nov payable = 100, daily = 200, manual = 50 -> total paid = 250 -> balance = -150 (Advance Credit ₹150)
        val novBill = AmanCoolingRepository.calculateMonthlyBills(
            month = nov,
            customers = listOf(c1),
            allAttendance = attendance,
            allPayments = payments,
            allSnapshots = emptyList(),
            allCollections = collections
        ).first()
        assertEquals(200, novBill.dailyCollectionsTotal)
        assertEquals(50, novBill.manualPaid)
        assertEquals(250, novBill.amountPaid)
        assertEquals(-150, novBill.balanceDue)
        assertTrue(novBill.isAdvanceCredit)
        assertEquals(150, novBill.advanceCreditAmount)

        // Dec bill automatically reduces by ₹150 advance credit: 250 - 150 = 100 payable
        val decBill = AmanCoolingRepository.calculateMonthlyBills(
            month = dec,
            customers = listOf(c1),
            allAttendance = attendance,
            allPayments = payments,
            allSnapshots = emptyList(),
            allCollections = collections
        ).first()
        assertEquals(-150, decBill.previousDue)
        assertEquals(250, decBill.currentMonthBill)
        assertEquals(100, decBill.totalPayable)
        assertEquals(100, decBill.balanceDue)
    }

    @Test
    fun vendorOverviewAndPendingDuesShareMessageExcludeZeroAndAdvance() {
        val date = AppDate(2026, 12, 19)
        val c1 = CustomerEntity(1L, 1, "Ramesh", "Addr 1", "9876543210", 25, vendorName = "Rahul")
        val c2 = CustomerEntity(2L, 2, "Suresh", "Addr 2", "9876543211", 25, vendorName = "Rahul")
        val c3 = CustomerEntity(3L, 3, "Mahesh", "Addr 3", "9876543212", 25, vendorName = "Rahul")

        val attendance = listOf(
            AttendanceEntity("2026-12-19", 1L, 4), // 100
            AttendanceEntity("2026-12-19", 2L, 2), // 50
            AttendanceEntity("2026-12-19", 3L, 2)  // 50
        )
        val collections = listOf(
            DailyCollectionEntity(1L, 1L, "Rahul", "2026-12-19", 40, "CASH"),  // c1 due = 60
            DailyCollectionEntity(2L, 2L, "Rahul", "2026-12-19", 0, "CASH"),   // c2 due = 50, NOT in todayPaidItems
            DailyCollectionEntity(3L, 3L, "Rahul", "2026-12-19", 150, "UPI")   // c3 advance = 100
        )
        val bills = AmanCoolingRepository.calculateMonthlyBills(
            month = date.toMonth(),
            customers = listOf(c1, c2, c3),
            allAttendance = attendance,
            allPayments = emptyList(),
            allSnapshots = emptyList(),
            allCollections = collections
        )
        val billsMap = bills.associateBy { it.customer.id }

        val overview = buildVendorOverviewSummaries(
            customers = listOf(c1, c2, c3),
            attendanceByCustomerId = attendance.associateBy { it.customerId },
            collectionsByCustomerId = collections.associateBy { it.customerId },
            billsByCustomerId = billsMap
        ).single()

        assertEquals(8, overview.totalJarsOnDate)
        assertEquals(190, overview.todayCollectionTotal)
        assertEquals(40, overview.todayCashTotal)
        assertEquals(150, overview.todayUpiTotal)
        assertEquals(2, overview.todayPaidItems.size) // excludes c2 with amount 0
        assertEquals(110, overview.totalPendingDue) // 60 + 50 (excludes c3 advance)
        assertEquals(2, overview.pendingCustomersCount)
        assertEquals(100, overview.totalAdvanceCredit)
        assertEquals(10, overview.netBalance) // 60 + 50 - 100

        val shareMsg = buildVendorPendingDuesShareMessage(
            firmName = "Aman Cooling",
            vendorName = "Rahul",
            date = date,
            customers = listOf(c1, c2, c3),
            billsByCustomerId = billsMap
        )
        val expected = """
            Aman Cooling — Pending Dues List
            Vendor: Rahul
            Date: 19 Dec 2026

            1. Sl. 1 - Ramesh (9876543210) — Due: ₹60
            2. Sl. 2 - Suresh (9876543211) — Due: ₹50

            Total Pending Customers: 2
            Total Pending Amount: ₹110
        """.trimIndent()
        assertEquals(expected, shareMsg)

        // When only settled/advance customers remain, return null
        val noPendingMsg = buildVendorPendingDuesShareMessage(
            firmName = "Aman Cooling",
            vendorName = "Rahul",
            date = date,
            customers = listOf(c3),
            billsByCustomerId = billsMap
        )
        assertNull(noPendingMsg)
    }

    @Test
    fun expenseGateTreatsZeroAsLoggedAndComputesEarningReportProfit() {
        val dec = AppMonth(2026, 12)
        val c1 = CustomerEntity(1L, 1, "Ramesh", "Addr 1", "9876543210", 25, vendorName = "Rahul")
        val attendance = listOf(
            AttendanceEntity("2026-12-01", 1L, 10) // 250 billed
        )
        val collections = listOf(
            DailyCollectionEntity(1L, 1L, "Rahul", "2026-12-01", 150, "CASH"),
            DailyCollectionEntity(2L, 1L, "Rahul", "2026-12-02", 80, "UPI")
        )
        val bills = AmanCoolingRepository.calculateMonthlyBills(
            month = dec,
            customers = listOf(c1),
            allAttendance = attendance,
            allPayments = emptyList(),
            allSnapshots = emptyList(),
            allCollections = collections
        )

        val partialExpenses = listOf(
            ExpenseEntryEntity(1L, "2026-12", "2026-12-01", "STAFF", 50.0, "CASH", "Paid to Rahul", "Rahul"),
            ExpenseEntryEntity(2L, "2026-12", "2026-12-02", "FUEL", 30.0, "UPI", "Bike fuel"),
            ExpenseEntryEntity(3L, "2026-12", "2026-12-03", "EXTRA", 0.0, "CASH", "No extra") // explicit ₹0 counts as logged!
        )
        val missing = getMissingExpenseCategories(partialExpenses)
        assertEquals(listOf(ExpenseCategory.RENT, ExpenseCategory.ELECTRICITY), missing)
        assertEquals(
            "Cannot complete yet. Missing expenses for December 2026: Rent, Electricity. Enter at least ₹0 for each category to continue.",
            buildExpenseGateMessage(dec, missing)
        )

        val fullExpenses = partialExpenses + listOf(
            ExpenseEntryEntity(4L, "2026-12", "2026-12-01", "RENT", 100.0, "CASH", "Shop rent"),
            ExpenseEntryEntity(5L, "2026-12", "2026-12-05", "ELECTRICITY", 0.0, "UPI", "Meter bill zero")
        )
        val report = buildMonthlyEarningReport(
            month = dec,
            customers = listOf(c1),
            bills = bills,
            allCollections = collections,
            allExpenses = fullExpenses
        )

        assertTrue(report.isExpenseComplete)
        assertEquals(10, report.totalJars)
        assertEquals(250.0, report.totalBilled, 0.01)
        assertEquals(230.0, report.actualCollected, 0.01)
        assertEquals(150.0, report.cashCollected, 0.01)
        assertEquals(80.0, report.upiCollected, 0.01)
        assertEquals(20.0, report.totalPendingDues, 0.01)
        assertEquals(180.0, report.totalExpenses, 0.01)
        assertEquals(150.0, report.cashExpenses, 0.01)
        assertEquals(30.0, report.upiExpenses, 0.01)
        assertEquals(50.0, report.netCashProfit, 0.01)
        assertEquals(70.0, report.netBilledProfit, 0.01)
        assertEquals(0.0, report.cashBalance, 0.01)
        assertEquals(50.0, report.upiBalance, 0.01)

        val rahul = report.vendorSummaries.single()
        assertEquals("Rahul", rahul.vendorName)
        assertEquals(50.0, rahul.staffPayoutTotal, 0.01)
        assertEquals(1, rahul.staffPayoutEntries.size)
    }

    @Test
    fun reminderTimeAndRupeeFormattingAreClean() {
        assertEquals("7:00 PM", formatReminderTime(19, 0))
        assertEquals("12:05 AM", formatReminderTime(0, 5))
        assertEquals("12:30 PM", formatReminderTime(12, 30))
        assertEquals("9:15 AM", formatReminderTime(9, 15))
        assertEquals("500", formatRupeeAmount(500.0))
        assertEquals("500.50", formatRupeeAmount(500.5))
        assertEquals("0", formatRupeeAmount(0.0))
    }
}
