package com.example.data.model

import com.example.data.local.ClosedBillSnapshotEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.DailyCollectionEntity
import com.example.util.AppDate
import com.example.util.AppMonth
import java.util.Locale

data class CustomerMonthlyBill(
    val customer: CustomerEntity,
    val month: AppMonth,
    val presentDays: Int,
    val absentDays: Int,
    val totalJars: Int,
    val ratePerJar: Int,
    val currentMonthBill: Int,
    val previousDue: Int, // > 0 = due carried forward, < 0 = advance credit carried forward
    val totalPayable: Int,
    val amountPaid: Int, // dailyCollectionsTotal + manualPaid
    val balanceDue: Int, // signed: > 0 Pending Due, 0 Settled, < 0 Advance Credit
    val isClosed: Boolean,
    val closedSnapshot: ClosedBillSnapshotEntity?,
    val dailyCollectionsTotal: Int = 0,
    val manualPaid: Int = 0
) {
    val billNumber: String
        get() = closedSnapshot?.billNumber ?: formatBillNumber(month, customer.serialNumber)

    val isAdvanceCredit: Boolean
        get() = balanceDue < 0

    val advanceCreditAmount: Int
        get() = if (balanceDue < 0) kotlin.math.abs(balanceDue) else 0
}

fun formatBillNumber(month: AppMonth, serialNumber: Int): String {
    return "#AC-${month.monthShortUpper()}-${String.format(Locale.US, "%02d", serialNumber)}"
}

data class BillSlipData(
    val customerId: Long,
    val month: AppMonth,
    val billNumber: String,
    val billingDateFormatted: String,
    val serialNumber: Int,
    val customerName: String,
    val customerAddress: String,
    val customerMobile: String,
    val vendorName: String = "Unassigned",
    val presentDays: Int,
    val absentDays: Int,
    val totalJars: Int,
    val ratePerJar: Int,
    val currentMonthBill: Int,
    val previousDue: Int,
    val totalPayable: Int,
    val amountPaid: Int,
    val balanceDue: Int,
    val isClosed: Boolean
)

data class MonthFolderGroup(
    val month: AppMonth,
    val folderTitle: String,
    val snapshots: List<ClosedBillSnapshotEntity>
)

data class VendorDailySummary(
    val vendorName: String,
    val totalCustomers: Int,
    val totalJars: Int,
    val presentCount: Int,
    val absentCount: Int,
    val pendingCount: Int,
    val todayCollectionTotal: Int = 0,
    val todayCashTotal: Int = 0,
    val todayUpiTotal: Int = 0
)

data class VendorCollectionItem(
    val customer: CustomerEntity,
    val amount: Int,
    val paymentMode: String
)

data class VendorOverviewSummary(
    val vendorName: String,
    val customers: List<CustomerEntity>,
    val totalJarsOnDate: Int,
    val presentCountOnDate: Int,
    val absentCountOnDate: Int,
    val pendingCountOnDate: Int,
    val todayCollectionTotal: Int,
    val todayCashTotal: Int,
    val todayUpiTotal: Int,
    val todayPaidItems: List<VendorCollectionItem>,
    val totalMonthPaid: Int,
    val netBalance: Int, // signed sum of customer ledger balances for selected month
    val totalPendingDue: Int, // sum of positive balances only (for Pending Dues Share & strip)
    val pendingCustomersCount: Int,
    val totalAdvanceCredit: Int
)

fun normalizeVendorName(raw: String): String {
    return raw.trim().replace(Regex("\\s+"), " ")
}

fun buildVendorDailySummaries(
    customers: List<CustomerEntity>,
    attendanceByCustomerId: Map<Long, com.example.data.local.AttendanceEntity>,
    collectionsByCustomerId: Map<Long, DailyCollectionEntity> = emptyMap()
): List<VendorDailySummary> {
    if (customers.isEmpty()) return emptyList()
    return customers
        .groupBy { normalizeVendorName(it.vendorName).ifEmpty { "Unassigned" }.lowercase(Locale.US) }
        .values
        .map { group ->
            val displayVendor = normalizeVendorName(group.first().vendorName).ifEmpty { "Unassigned" }
            var totalJars = 0
            var present = 0
            var absent = 0
            var pending = 0
            var collTotal = 0
            var cashTotal = 0
            var upiTotal = 0
            group.forEach { customer ->
                val entry = attendanceByCustomerId[customer.id]
                when {
                    entry == null -> pending += 1
                    entry.jars == 0 -> absent += 1
                    else -> {
                        present += 1
                        totalJars += entry.jars
                    }
                }
                val coll = collectionsByCustomerId[customer.id]
                if (coll != null && coll.amount > 0) {
                    collTotal += coll.amount
                    if (coll.paymentMode.equals("UPI", ignoreCase = true)) {
                        upiTotal += coll.amount
                    } else {
                        cashTotal += coll.amount
                    }
                }
            }
            VendorDailySummary(
                vendorName = displayVendor,
                totalCustomers = group.size,
                totalJars = totalJars,
                presentCount = present,
                absentCount = absent,
                pendingCount = pending,
                todayCollectionTotal = collTotal,
                todayCashTotal = cashTotal,
                todayUpiTotal = upiTotal
            )
        }
        .sortedWith(
            compareBy<VendorDailySummary> { it.vendorName.equals("Unassigned", ignoreCase = true) }
                .thenBy { it.vendorName.lowercase(Locale.US) }
        )
}

fun buildVendorOverviewSummaries(
    customers: List<CustomerEntity>,
    attendanceByCustomerId: Map<Long, com.example.data.local.AttendanceEntity>,
    collectionsByCustomerId: Map<Long, DailyCollectionEntity>,
    billsByCustomerId: Map<Long, CustomerMonthlyBill>
): List<VendorOverviewSummary> {
    if (customers.isEmpty()) return emptyList()
    return customers
        .groupBy { normalizeVendorName(it.vendorName).ifEmpty { "Unassigned" }.lowercase(Locale.US) }
        .values
        .map { group ->
            val sortedCustomers = group.sortedBy { it.serialNumber }
            val displayVendor = normalizeVendorName(sortedCustomers.first().vendorName).ifEmpty { "Unassigned" }
            var totalJars = 0
            var present = 0
            var absent = 0
            var pending = 0
            var collTotal = 0
            var cashTotal = 0
            var upiTotal = 0
            val paidItems = mutableListOf<VendorCollectionItem>()
            var monthPaid = 0
            var netBal = 0
            var pendingSum = 0
            var pendingCustCount = 0
            var advanceSum = 0

            sortedCustomers.forEach { customer ->
                val entry = attendanceByCustomerId[customer.id]
                when {
                    entry == null -> pending += 1
                    entry.jars == 0 -> absent += 1
                    else -> {
                        present += 1
                        totalJars += entry.jars
                    }
                }
                val coll = collectionsByCustomerId[customer.id]
                if (coll != null && coll.amount > 0) {
                    collTotal += coll.amount
                    if (coll.paymentMode.equals("UPI", ignoreCase = true)) {
                        upiTotal += coll.amount
                    } else {
                        cashTotal += coll.amount
                    }
                    paidItems.add(
                        VendorCollectionItem(
                            customer = customer,
                            amount = coll.amount,
                            paymentMode = if (coll.paymentMode.equals("UPI", ignoreCase = true)) "UPI" else "CASH"
                        )
                    )
                }
                val bill = billsByCustomerId[customer.id]
                if (bill != null) {
                    monthPaid += bill.amountPaid
                    netBal += bill.balanceDue
                    if (bill.balanceDue > 0) {
                        pendingSum += bill.balanceDue
                        pendingCustCount += 1
                    } else if (bill.balanceDue < 0) {
                        advanceSum += kotlin.math.abs(bill.balanceDue)
                    }
                }
            }

            VendorOverviewSummary(
                vendorName = displayVendor,
                customers = sortedCustomers,
                totalJarsOnDate = totalJars,
                presentCountOnDate = present,
                absentCountOnDate = absent,
                pendingCountOnDate = pending,
                todayCollectionTotal = collTotal,
                todayCashTotal = cashTotal,
                todayUpiTotal = upiTotal,
                todayPaidItems = paidItems,
                totalMonthPaid = monthPaid,
                netBalance = netBal,
                totalPendingDue = pendingSum,
                pendingCustomersCount = pendingCustCount,
                totalAdvanceCredit = advanceSum
            )
        }
        .sortedWith(
            compareBy<VendorOverviewSummary> { it.vendorName.equals("Unassigned", ignoreCase = true) }
                .thenBy { it.vendorName.lowercase(Locale.US) }
        )
}

fun buildVendorPendingDuesShareMessage(
    firmName: String,
    vendorName: String,
    date: AppDate,
    customers: List<CustomerEntity>,
    billsByCustomerId: Map<Long, CustomerMonthlyBill>
): String? {
    val pendingRows = customers
        .sortedBy { it.serialNumber }
        .mapNotNull { cust ->
            val due = billsByCustomerId[cust.id]?.balanceDue ?: 0
            if (due > 0) cust to due else null
        }
    if (pendingRows.isEmpty()) return null

    val cleanFirm = firmName.ifBlank { "Aman Cooling" }
    val sumDue = pendingRows.sumOf { it.second }
    val sb = StringBuilder()
    sb.appendLine("$cleanFirm — Pending Dues List")
    sb.appendLine("Vendor: $vendorName")
    sb.appendLine("Date: ${date.ddMmmYyyy()}")
    sb.appendLine()
    pendingRows.forEachIndexed { idx, (cust, due) ->
        sb.appendLine("${idx + 1}. Sl. ${cust.serialNumber} - ${cust.name} (${cust.mobile.ifBlank { "N/A" }}) — Due: ₹$due")
    }
    sb.appendLine()
    sb.appendLine("Total Pending Customers: ${pendingRows.size}")
    sb.append("Total Pending Amount: ₹$sumDue")
    return sb.toString()
}

data class CustomerValidationResult(
    val nameError: String? = null,
    val addressError: String? = null,
    val mobileError: String? = null,
    val vendorError: String? = null
) {
    val isValid: Boolean
        get() = nameError == null && addressError == null && mobileError == null && vendorError == null

    val firstErrorMessage: String?
        get() = nameError ?: addressError ?: mobileError ?: vendorError
}

fun validateCustomerInput(
    name: String,
    address: String,
    mobile: String,
    vendorName: String
): CustomerValidationResult {
    val trimmedName = name.trim()
    val trimmedAddress = address.trim()
    val trimmedMobile = mobile.trim()
    val normalizedVendor = normalizeVendorName(vendorName)

    val nameErr = if (trimmedName.isEmpty()) "Customer Name is required." else null
    val addressErr = if (trimmedAddress.isEmpty()) "Address is required." else null
    val mobileErr = when {
        trimmedMobile.isEmpty() -> "Mobile number is required."
        !trimmedMobile.all { it in '0'..'9' } -> "Mobile number must contain digits (0–9) only."
        trimmedMobile.length != 10 -> {
            val count = trimmedMobile.length
            "Mobile number must be exactly 10 digits (currently $count digit${if (count == 1) "" else "s"})."
        }
        else -> null
    }
    val vendorErr = if (normalizedVendor.isEmpty()) "Vendor Name is required." else null

    return CustomerValidationResult(
        nameError = nameErr,
        addressError = addressErr,
        mobileError = mobileErr,
        vendorError = vendorErr
    )
}
