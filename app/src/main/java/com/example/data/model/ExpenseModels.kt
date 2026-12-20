package com.example.data.model

import com.example.data.local.CustomerEntity
import com.example.data.local.DailyCollectionEntity
import com.example.data.local.ExpenseEntryEntity
import com.example.util.AppMonth
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

enum class BillsSection(val label: String) {
    CUSTOMER_BILLS("Customer Bills"),
    EXPENSES("Expenses"),
    EARNING_REPORT("Earning Report")
}

enum class ExpenseCategory(val key: String, val displayName: String) {
    RENT("RENT", "Rent"),
    ELECTRICITY("ELECTRICITY", "Electricity"),
    STAFF("STAFF", "Staff"),
    FUEL("FUEL", "Fuel"),
    EXTRA("EXTRA", "Extra");

    companion object {
        fun fromKey(key: String): ExpenseCategory {
            return entries.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) } ?: EXTRA
        }
    }
}

fun formatRupeeAmount(amount: Double): String {
    val clean = if (abs(amount) < 0.005) 0.0 else amount
    val rounded = clean.roundToLong()
    return if (abs(clean - rounded.toDouble()) < 0.005) {
        rounded.toString()
    } else {
        String.format(Locale.US, "%.2f", clean)
    }
}

fun formatReminderTime(hour: Int, minute: Int): String {
    val safeH = hour.coerceIn(0, 23)
    val safeM = minute.coerceIn(0, 59)
    val amPm = if (safeH >= 12) "PM" else "AM"
    val h12 = when {
        safeH == 0 -> 12
        safeH > 12 -> safeH - 12
        else -> safeH
    }
    return String.format(Locale.US, "%d:%02d %s", h12, safeM, amPm)
}

data class ExpenseCategorySummary(
    val category: ExpenseCategory,
    val entries: List<ExpenseEntryEntity>,
    val totalAmount: Double,
    val cashAmount: Double,
    val upiAmount: Double
) {
    val isLogged: Boolean
        get() = entries.isNotEmpty()
}

data class VendorEarningSummary(
    val vendorName: String,
    val totalJars: Int,
    val totalCollection: Double,
    val cashCollection: Double,
    val upiCollection: Double,
    val staffPayoutTotal: Double,
    val staffPayoutEntries: List<ExpenseEntryEntity>
)

data class MonthlyEarningReport(
    val month: AppMonth,
    val totalJars: Int,
    val totalBilled: Double,
    val actualCollected: Double,
    val cashCollected: Double,
    val upiCollected: Double,
    val totalPendingDues: Double,
    val totalAdvanceCredits: Double,
    val categorySummaries: List<ExpenseCategorySummary>,
    val missingCategories: List<ExpenseCategory>,
    val totalExpenses: Double,
    val cashExpenses: Double,
    val upiExpenses: Double,
    val netCashProfit: Double,
    val netBilledProfit: Double,
    val cashBalance: Double,
    val upiBalance: Double,
    val vendorSummaries: List<VendorEarningSummary>
) {
    val isExpenseComplete: Boolean
        get() = missingCategories.isEmpty()
}

fun buildExpenseCategorySummaries(monthExpenses: List<ExpenseEntryEntity>): List<ExpenseCategorySummary> {
    val byCat = monthExpenses.groupBy { ExpenseCategory.fromKey(it.category) }
    return ExpenseCategory.entries.map { cat ->
        val items = byCat[cat].orEmpty().sortedWith(
            compareByDescending<ExpenseEntryEntity> { it.date }
                .thenByDescending { it.createdAt }
                .thenByDescending { it.id }
        )
        val total = items.sumOf { it.amount.coerceAtLeast(0.0) }
        val cash = items.filter { !it.paymentMode.equals("UPI", ignoreCase = true) }
            .sumOf { it.amount.coerceAtLeast(0.0) }
        val upi = items.filter { it.paymentMode.equals("UPI", ignoreCase = true) }
            .sumOf { it.amount.coerceAtLeast(0.0) }
        ExpenseCategorySummary(
            category = cat,
            entries = items,
            totalAmount = total,
            cashAmount = cash,
            upiAmount = upi
        )
    }
}

fun getMissingExpenseCategories(monthExpenses: List<ExpenseEntryEntity>): List<ExpenseCategory> {
    val present = monthExpenses.map { ExpenseCategory.fromKey(it.category) }.toSet()
    return ExpenseCategory.entries.filter { it !in present }
}

fun buildExpenseGateMessage(month: AppMonth, missing: List<ExpenseCategory>): String {
    val names = missing.joinToString(", ") { it.displayName }
    return "Cannot complete yet. Missing expenses for ${month.displayTitle()}: $names. Enter at least ₹0 for each category to continue."
}

fun buildMonthlyEarningReport(
    month: AppMonth,
    customers: List<CustomerEntity>,
    bills: List<CustomerMonthlyBill>,
    allCollections: List<DailyCollectionEntity>,
    allExpenses: List<ExpenseEntryEntity>
): MonthlyEarningReport {
    val monthKey = month.toKey()
    val monthCollections = allCollections.filter { it.date.startsWith(monthKey) }
    val monthExpenses = allExpenses.filter { it.month == monthKey }

    val totalJars = bills.sumOf { it.totalJars }
    val totalBilled = bills.sumOf { it.currentMonthBill.toDouble() }

    val dailyCash = monthCollections
        .filter { !it.paymentMode.equals("UPI", ignoreCase = true) }
        .sumOf { it.amount.coerceAtLeast(0).toDouble() }
    val dailyUpi = monthCollections
        .filter { it.paymentMode.equals("UPI", ignoreCase = true) }
        .sumOf { it.amount.coerceAtLeast(0).toDouble() }
    // Include any direct manual payments recorded on the Bills tab (attributed to Cash unless split separately)
    val manualBillsPaid = bills.sumOf { it.manualPaid.coerceAtLeast(0).toDouble() }

    val cashCollected = dailyCash + manualBillsPaid
    val upiCollected = dailyUpi
    val actualCollected = cashCollected + upiCollected

    val totalPendingDues = bills.sumOf { if (it.balanceDue > 0) it.balanceDue.toDouble() else 0.0 }
    val totalAdvanceCredits = bills.sumOf { if (it.balanceDue < 0) abs(it.balanceDue).toDouble() else 0.0 }

    val categorySummaries = buildExpenseCategorySummaries(monthExpenses)
    val missingCategories = categorySummaries.filter { !it.isLogged }.map { it.category }

    val totalExpenses = categorySummaries.sumOf { it.totalAmount }
    val cashExpenses = categorySummaries.sumOf { it.cashAmount }
    val upiExpenses = categorySummaries.sumOf { it.upiAmount }

    val netCashProfit = actualCollected - totalExpenses
    val netBilledProfit = totalBilled - totalExpenses
    val cashBalance = cashCollected - cashExpenses
    val upiBalance = upiCollected - upiExpenses

    // Vendor Summary (includes jars from bills, daily collections, and linked STAFF payouts)
    val customersById = customers.associateBy { it.id }
    val vendorNamesMap = linkedMapOf<String, String>()
    customers.forEach { c ->
        val norm = normalizeVendorName(c.vendorName).ifEmpty { "Unassigned" }
        vendorNamesMap.putIfAbsent(norm.lowercase(Locale.US), norm)
    }
    monthCollections.forEach { col ->
        val norm = normalizeVendorName(col.vendorName).ifEmpty { "Unassigned" }
        vendorNamesMap.putIfAbsent(norm.lowercase(Locale.US), norm)
    }
    val staffEntries = monthExpenses.filter { ExpenseCategory.fromKey(it.category) == ExpenseCategory.STAFF }
    staffEntries.forEach { exp ->
        val staffName = exp.staffVendorName?.let { normalizeVendorName(it) }.orEmpty()
        if (staffName.isNotEmpty() && !staffName.equals("Other Staff", ignoreCase = true)) {
            vendorNamesMap.putIfAbsent(staffName.lowercase(Locale.US), staffName)
        }
    }

    val vendorSummaries = vendorNamesMap.entries
        .map { (keyLower, displayName) ->
            val vJars = bills
                .filter { normalizeVendorName(it.customer.vendorName).ifEmpty { "Unassigned" }.equals(keyLower, ignoreCase = true) }
                .sumOf { it.totalJars }

            val vColls = monthCollections.filter { col ->
                val resolved = customersById[col.customerId]?.vendorName ?: col.vendorName
                normalizeVendorName(resolved).ifEmpty { "Unassigned" }.equals(keyLower, ignoreCase = true)
            }
            val vDailyCash = vColls.filter { !it.paymentMode.equals("UPI", ignoreCase = true) }
                .sumOf { it.amount.coerceAtLeast(0).toDouble() }
            val vDailyUpi = vColls.filter { it.paymentMode.equals("UPI", ignoreCase = true) }
                .sumOf { it.amount.coerceAtLeast(0).toDouble() }
            val vManual = bills
                .filter { normalizeVendorName(it.customer.vendorName).ifEmpty { "Unassigned" }.equals(keyLower, ignoreCase = true) }
                .sumOf { it.manualPaid.coerceAtLeast(0).toDouble() }

            val vStaffEntries = staffEntries.filter { exp ->
                val sName = exp.staffVendorName?.let { normalizeVendorName(it) }.orEmpty()
                sName.equals(keyLower, ignoreCase = true)
            }
            val vStaffTotal = vStaffEntries.sumOf { it.amount.coerceAtLeast(0.0) }

            VendorEarningSummary(
                vendorName = displayName,
                totalJars = vJars,
                totalCollection = vDailyCash + vDailyUpi + vManual,
                cashCollection = vDailyCash + vManual,
                upiCollection = vDailyUpi,
                staffPayoutTotal = vStaffTotal,
                staffPayoutEntries = vStaffEntries
            )
        }
        .sortedWith(
            compareBy<VendorEarningSummary> { it.vendorName.equals("Unassigned", ignoreCase = true) }
                .thenBy { it.vendorName.lowercase(Locale.US) }
        )

    return MonthlyEarningReport(
        month = month,
        totalJars = totalJars,
        totalBilled = totalBilled,
        actualCollected = actualCollected,
        cashCollected = cashCollected,
        upiCollected = upiCollected,
        totalPendingDues = totalPendingDues,
        totalAdvanceCredits = totalAdvanceCredits,
        categorySummaries = categorySummaries,
        missingCategories = missingCategories,
        totalExpenses = totalExpenses,
        cashExpenses = cashExpenses,
        upiExpenses = upiExpenses,
        netCashProfit = netCashProfit,
        netBilledProfit = netBilledProfit,
        cashBalance = cashBalance,
        upiBalance = upiBalance,
        vendorSummaries = vendorSummaries
    )
}
