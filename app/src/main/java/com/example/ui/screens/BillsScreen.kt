package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.local.ClosedBillSnapshotEntity
import com.example.data.local.CustomerEntity
import com.example.data.model.CustomerMonthlyBill
import com.example.ui.AmanCoolingUiState
import com.example.ui.components.CustomerAddressMobileBox
import com.example.ui.components.GlassCard
import com.example.ui.components.StatPillCard
import com.example.ui.theme.AquaDeep
import com.example.ui.theme.AquaOcean
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CustomerRed
import com.example.ui.theme.GlassAquaBorder
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusGreenBorder
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.StatusRedBorder
import com.example.ui.theme.StatusRedSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.data.local.ExpenseEntryEntity
import com.example.data.model.BillsSection
import com.example.data.model.ExpenseCategory
import com.example.util.AppDate
import com.example.util.AppMonth

@Composable
fun BillsScreen(
    uiState: AmanCoolingUiState,
    onShiftMonth: (Int) -> Unit,
    onJumpCurrentMonth: () -> Unit,
    onSelectSection: (BillsSection) -> Unit,
    onCloseMonth: (CustomerMonthlyBill) -> Unit,
    onReopenMonth: (CustomerMonthlyBill) -> Unit,
    onCloseAllMonths: () -> Unit,
    onOpenPayModal: (CustomerMonthlyBill) -> Unit,
    onOpenDaysGrid: (CustomerEntity, AppMonth) -> Unit,
    onOpenPdfBill: (CustomerMonthlyBill) -> Unit,
    onOpenSavedSnapshotPdf: (ClosedBillSnapshotEntity) -> Unit,
    onSaveExpenseEntry: (
        id: Long,
        date: AppDate,
        category: ExpenseCategory,
        amount: Double,
        paymentMode: String,
        note: String,
        staffVendorName: String?
    ) -> Unit,
    onDeleteExpenseEntry: (ExpenseEntryEntity) -> Unit,
    onCopyLastMonthFixedExpenses: () -> Unit,
    onToggleNoExpenseToday: () -> Unit,
    onCheckExpenseGateOrBlock: (AppMonth) -> Boolean,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentMonth = remember { AppMonth.current() }
    val expandedFolders = remember { mutableStateMapOf<String, Boolean>() }
    var activeExpenseModalCategory by remember { mutableStateOf<ExpenseCategory?>(null) }
    var editingExpenseEntry by remember { mutableStateOf<ExpenseEntryEntity?>(null) }

    activeExpenseModalCategory?.let { cat ->
        AddEditExpenseDialog(
            category = cat,
            selectedMonth = uiState.selectedBillingMonth,
            editingEntry = editingExpenseEntry,
            existingVendors = uiState.vendorNamesForStaffLink,
            onDismiss = {
                activeExpenseModalCategory = null
                editingExpenseEntry = null
            },
            onSave = { id, date, category, amount, paymentMode, note, staffVendorName ->
                onSaveExpenseEntry(id, date, category, amount, paymentMode, note, staffVendorName)
                activeExpenseModalCategory = null
                editingExpenseEntry = null
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onShiftMonth(-1) },
                            modifier = Modifier.testTag("bills_prev_month_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous Month",
                                tint = AquaDeep,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = uiState.selectedBillingMonth.displayTitle(),
                                style = MaterialTheme.typography.titleLarge,
                                color = AquaDeep
                            )
                            Text(
                                text = "${uiState.selectedBillingMonth.daysInMonth()} Days Billing Cycle",
                                style = MaterialTheme.typography.bodySmall,
                                color = AquaOcean
                            )
                        }

                        IconButton(
                            onClick = { onShiftMonth(1) },
                            modifier = Modifier.testTag("bills_next_month_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next Month",
                                tint = AquaDeep,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    if (uiState.selectedBillingMonth != currentMonth) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            TextButton(onClick = onJumpCurrentMonth) {
                                Text(
                                    text = "Jump to ${currentMonth.displayTitle()}",
                                    fontWeight = FontWeight.Bold,
                                    color = AquaPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Crisp 3-option segmented switch right beneath Month Navigator
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bills_section_switch"),
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.85f),
                border = BorderStroke(1.2.dp, GlassAquaBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BillsSection.entries.forEach { section ->
                        val isSelected = uiState.selectedBillsSection == section
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectSection(section) }
                                .testTag("bills_switch_${section.name.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) AquaDeep else Color.Transparent
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = section.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp
                                    ),
                                    color = if (isSelected) Color.White else AquaDeep,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.selectedBillsSection == BillsSection.EXPENSES) {
            item {
                ExpensesHeaderAndActions(
                    uiState = uiState,
                    onCopyLastMonthFixed = onCopyLastMonthFixedExpenses,
                    onToggleNoExpenseToday = onToggleNoExpenseToday
                )
            }
            items(
                items = uiState.expenseCategorySummaries,
                key = { "exp_cat_${it.category.key}" }
            ) { summary ->
                ExpenseCategoryBlockCard(
                    summary = summary,
                    onAddEntry = { cat ->
                        editingExpenseEntry = null
                        activeExpenseModalCategory = cat
                    },
                    onEditEntry = { entry ->
                        editingExpenseEntry = entry
                        activeExpenseModalCategory = ExpenseCategory.fromKey(entry.category)
                    },
                    onDeleteEntry = onDeleteExpenseEntry
                )
            }
        } else if (uiState.selectedBillsSection == BillsSection.EARNING_REPORT) {
            item {
                EarningReportContent(
                    report = uiState.monthlyEarningReport,
                    profile = uiState.businessProfile,
                    onGoToExpenses = { onSelectSection(BillsSection.EXPENSES) },
                    onCheckGateOrBlock = { onCheckExpenseGateOrBlock(uiState.selectedBillingMonth) },
                    onNotify = onNotify
                )
            }
        } else {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPillCard(
                    label = "Month Jars",
                    value = uiState.monthTotalJars.toString(),
                    accentColor = AquaPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "Total Billed",
                    value = "₹${uiState.monthTotalBilled}",
                    accentColor = AquaDeep,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "Pending Due",
                    value = "₹${uiState.monthTotalPendingDue}",
                    accentColor = if (uiState.monthTotalPendingDue > 0) StatusRed else StatusGreen,
                    bgColor = if (uiState.monthTotalPendingDue > 0) StatusRedSoft else StatusGreenSoft,
                    modifier = Modifier.weight(1f)
                )
            }
            if (uiState.monthTotalAdvanceCredit > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bills_advance_credit_pill"),
                    shape = RoundedCornerShape(14.dp),
                    color = StatusGreenBg,
                    border = BorderStroke(1.dp, StatusGreenBorder)
                ) {
                    Text(
                        text = "Advance Credit (Carries to Next Month): ₹${uiState.monthTotalAdvanceCredit}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = StatusGreen,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (uiState.monthlyBills.isNotEmpty() && uiState.monthlyBills.any { !it.isClosed }) {
            item {
                Button(
                    onClick = onCloseAllMonths,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("close_month_all_btn"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AquaDeep)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_close_all_months),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (uiState.monthlyBills.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No customers yet. Add customers in the Customers tab to generate monthly bills.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(
                items = uiState.monthlyBills,
                key = { "${it.month.toKey()}_${it.customer.id}" }
            ) { bill ->
                MonthlyBillCard(
                    bill = bill,
                    onCloseMonth = { onCloseMonth(bill) },
                    onReopenMonth = { onReopenMonth(bill) },
                    onPayClick = { onOpenPayModal(bill) },
                    onDaysClick = { onOpenDaysGrid(bill.customer, bill.month) },
                    onPdfBillClick = { onOpenPdfBill(bill) }
                )
            }
        }

        // Silent Month-Wise Saved Folders section at bottom of Bills tab
        item {
            Spacer(modifier = Modifier.height(4.dp))
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("saved_month_folders_section"),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Folder,
                            contentDescription = "Saved Folders",
                            tint = AquaPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Saved Bill Folders",
                                style = MaterialTheme.typography.titleMedium,
                                color = AquaDeep
                            )
                            Text(
                                text = "Month-wise closed bill snapshots stored offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    if (uiState.savedMonthFolders.isEmpty()) {
                        Text(
                            text = "No closed bills saved yet. Tap \"Close Month\" or \"PDF Bill\" -> \"Print / Save as PDF\" to save bills here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    } else {
                        uiState.savedMonthFolders.forEachIndexed { idx, folder ->
                            val isExpanded = expandedFolders[folder.month.toKey()] ?: (idx == 0)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFFF0F9FF),
                                border = BorderStroke(1.dp, GlassAquaBorder)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedFolders[folder.month.toKey()] = !isExpanded
                                            }
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Folder,
                                                contentDescription = null,
                                                tint = AquaOcean,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = "${folder.folderTitle} (${folder.snapshots.size})",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = AquaDeep
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                                            tint = AquaDeep
                                        )
                                    }

                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            folder.snapshots.forEach { snap ->
                                                Surface(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = Color.White,
                                                    border = BorderStroke(1.dp, GlassAquaBorder)
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = "#${snap.serialNumberSnapshot} • ${snap.customerName}",
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = CustomerRed,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            val snapBalanceLabel = when {
                                                                snap.balanceDue < 0 -> "Advance: ₹${kotlin.math.abs(snap.balanceDue)}"
                                                                snap.balanceDue == 0 -> "Settled"
                                                                else -> "Due: ₹${snap.balanceDue}"
                                                            }
                                                            Text(
                                                                text = "${snap.billNumber} • ${snap.totalJars} Jars • $snapBalanceLabel",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = if (snap.balanceDue < 0) StatusGreen else TextSecondary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Button(
                                                            onClick = { onOpenSavedSnapshotPdf(snap) },
                                                            modifier = Modifier.height(40.dp),
                                                            shape = RoundedCornerShape(10.dp),
                                                            colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary),
                                                            contentPadding = PaddingValues(horizontal = 10.dp)
                                                        ) {
                                                            Text(
                                                                text = "Open PDF",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        } // end Customer Bills section
    }
}

@Composable
private fun MonthlyBillCard(
    bill: CustomerMonthlyBill,
    onCloseMonth: () -> Unit,
    onReopenMonth: () -> Unit,
    onPayClick: () -> Unit,
    onDaysClick: () -> Unit,
    onPdfBillClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bill_card_${bill.customer.serialNumber}"),
        cornerRadius = 22.dp,
        borderColor = if (bill.isClosed) StatusGreenBorder else GlassAquaBorder,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFE0F2FE)
                    ) {
                        Text(
                            text = "#${bill.customer.serialNumber}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = AquaDeep,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = bill.customer.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = CustomerRed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (bill.isClosed) StatusGreenBg else Color(0xFFE0F2FE),
                    border = BorderStroke(1.dp, if (bill.isClosed) StatusGreenBorder else GlassAquaBorder)
                ) {
                    Text(
                        text = if (bill.isClosed) "MONTH CLOSED" else "LIVE ESTIMATE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (bill.isClosed) StatusGreen else AquaDeep,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            CustomerAddressMobileBox(
                address = bill.customer.address,
                mobile = bill.customer.mobile,
                trailingContent = {
                    Text(
                        text = bill.billNumber,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = AquaOcean
                    )
                }
            )

            // Summary metrics box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(1.dp, GlassAquaBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniMetric("Total Jars", "${bill.totalJars}", AquaPrimary)
                        MiniMetric("Present", "${bill.presentDays} d", StatusGreen)
                        MiniMetric("Absent", "${bill.absentDays} d", StatusRed)
                        MiniMetric("Rate", "₹${bill.ratePerJar}", AquaDeep)
                    }

                    HorizontalDivider(color = GlassAquaBorder.copy(alpha = 0.7f))

                    BillLineRow("Current Month Bill (${bill.totalJars} × ₹${bill.ratePerJar})", "₹${bill.currentMonthBill}")
                    if (bill.previousDue < 0) {
                        BillLineRow(
                            label = "Advance Credit (Carry Forward)",
                            value = "-₹${kotlin.math.abs(bill.previousDue)}",
                            valueColor = StatusGreen
                        )
                    } else {
                        BillLineRow("Previous Due Carry Forward", "₹${bill.previousDue}")
                    }
                    BillLineRow("Total Payable", "₹${bill.totalPayable}", bold = true, valueColor = AquaDeep)
                    if (bill.dailyCollectionsTotal > 0) {
                        BillLineRow(
                            label = "Amount Paid (Daily ₹${bill.dailyCollectionsTotal} + Bills ₹${bill.manualPaid})",
                            value = "₹${bill.amountPaid}",
                            valueColor = StatusGreen
                        )
                    } else {
                        BillLineRow("Amount Paid", "₹${bill.amountPaid}", valueColor = StatusGreen)
                    }
                    when {
                        bill.balanceDue > 0 -> BillLineRow(
                            label = "Pending Due",
                            value = "₹${bill.balanceDue}",
                            bold = true,
                            valueColor = StatusRed
                        )
                        bill.balanceDue == 0 -> BillLineRow(
                            label = "Balance Due",
                            value = "Settled (₹0 Due)",
                            bold = true,
                            valueColor = StatusGreen
                        )
                        else -> BillLineRow(
                            label = "Advance Credit (Next Month)",
                            value = "₹${kotlin.math.abs(bill.balanceDue)}",
                            bold = true,
                            valueColor = StatusGreen
                        )
                    }
                }
            }

            // Action Buttons (2 clean rows so nothing overlaps on narrow phones)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (bill.isClosed) {
                    OutlinedButton(
                        onClick = onReopenMonth,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bill_reopen_${bill.customer.serialNumber}"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, AquaOcean),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = AquaDeep)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(stringResource(R.string.btn_reopen_month), color = AquaDeep, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                } else {
                    Button(
                        onClick = onCloseMonth,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bill_close_${bill.customer.serialNumber}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AquaDeep),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(stringResource(R.string.btn_close_month), fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                Button(
                    onClick = onPayClick,
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .testTag("bill_pay_${bill.customer.serialNumber}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.btn_pay_full),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDaysClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("bill_days_${bill.customer.serialNumber}"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, AquaPrimary),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(17.dp), tint = AquaDeep)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_days), color = AquaDeep, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onPdfBillClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("bill_pdf_${bill.customer.serialNumber}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_pdf_bill), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }
}

@Composable
private fun BillLineRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = AquaDeep
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold) else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
    }
}

@Composable
fun PayBillDialog(
    bill: CustomerMonthlyBill,
    onDismiss: () -> Unit,
    onSavePayment: (Int) -> Unit,
    onMarkFullPaid: () -> Unit
) {
    var paidText by remember(bill) { mutableStateOf(bill.amountPaid.toString()) }

    val enteredTotal = paidText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val projectedBalance = bill.totalPayable - enteredTotal

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(1.2.dp, GlassAquaBorder),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Payment • ${bill.month.displayTitle()}",
                    style = MaterialTheme.typography.titleLarge,
                    color = AquaDeep
                )
                Text(
                    text = "#${bill.customer.serialNumber} • ${bill.customer.name}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = CustomerRed
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF0F9FF),
                    border = BorderStroke(1.dp, GlassAquaBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BillLineRow("Total Payable", "₹${bill.totalPayable}", bold = true)
                        BillLineRow("Daily Collections (Month)", "₹${bill.dailyCollectionsTotal}", valueColor = AquaPrimary)
                        BillLineRow("Direct Payment (Bills Tab)", "₹${bill.manualPaid}", valueColor = AquaOcean)
                        HorizontalDivider(color = GlassAquaBorder.copy(alpha = 0.7f))
                        BillLineRow("Total Paid", "₹${bill.amountPaid}", bold = true, valueColor = StatusGreen)
                        when {
                            bill.balanceDue > 0 -> BillLineRow("Current Balance", "Pending Due ₹${bill.balanceDue}", bold = true, valueColor = StatusRed)
                            bill.balanceDue == 0 -> BillLineRow("Current Balance", "Settled (₹0 Due)", bold = true, valueColor = StatusGreen)
                            else -> BillLineRow("Current Balance", "Advance Credit ₹${kotlin.math.abs(bill.balanceDue)}", bold = true, valueColor = StatusGreen)
                        }
                    }
                }

                OutlinedTextField(
                    value = paidText,
                    onValueChange = { paidText = it.filter { ch -> ch.isDigit() }.take(7) },
                    label = { Text("Total Amount Paid (₹)") },
                    supportingText = {
                        if (enteredTotal < bill.dailyCollectionsTotal) {
                            Text(
                                text = "Includes ₹${bill.dailyCollectionsTotal} from Quick Card daily collections.",
                                color = AquaOcean
                            )
                        } else {
                            val previewText = when {
                                projectedBalance > 0 -> "New Balance: Pending Due ₹$projectedBalance"
                                projectedBalance == 0 -> "New Balance: Settled (₹0 Due)"
                                else -> "New Balance: Advance Credit ₹${kotlin.math.abs(projectedBalance)} (reduces next month)"
                            }
                            Text(
                                text = previewText,
                                color = if (projectedBalance > 0) StatusRed else StatusGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pay_amount_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                Button(
                    onClick = onMarkFullPaid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mark_full_paid_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mark Full Paid (₹0 Due)", fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Button(
                        onClick = {
                            val amt = paidText.toIntOrNull()?.coerceAtLeast(0) ?: 0
                            onSavePayment(amt)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_payment_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary)
                    ) {
                        Text("Save Payment", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
