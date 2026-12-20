package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.ExpenseEntryEntity
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseCategorySummary
import com.example.data.model.formatRupeeAmount
import com.example.ui.AmanCoolingUiState
import com.example.ui.components.AppDatePickerDialog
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AppDate
import com.example.util.AppMonth

fun expenseCategoryIcon(category: ExpenseCategory): ImageVector = when (category) {
    ExpenseCategory.RENT -> Icons.Filled.Home
    ExpenseCategory.ELECTRICITY -> Icons.Filled.Bolt
    ExpenseCategory.STAFF -> Icons.Filled.Badge
    ExpenseCategory.FUEL -> Icons.Filled.LocalGasStation
    ExpenseCategory.EXTRA -> Icons.Filled.ReceiptLong
}

@Composable
fun ExpensesHeaderAndActions(
    uiState: AmanCoolingUiState,
    onCopyLastMonthFixed: () -> Unit,
    onToggleNoExpenseToday: () -> Unit
) {
    val loggedCount = uiState.expenseCategorySummaries.count { it.isLogged }
    val pendingCount = uiState.missingExpenseCategories.size
    val isNoExpenseToday = uiState.isNoExpenseMarkedToday

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatPillCard(
                label = "Total Expenses",
                value = "₹${formatRupeeAmount(uiState.selectedMonthTotalExpenses)}",
                accentColor = AquaDeep,
                modifier = Modifier.weight(1.15f)
            )
            StatPillCard(
                label = "Logged",
                value = "$loggedCount / 5",
                accentColor = StatusGreen,
                bgColor = StatusGreenSoft,
                modifier = Modifier.weight(0.95f)
            )
            StatPillCard(
                label = "Pending",
                value = pendingCount.toString(),
                accentColor = if (pendingCount > 0) StatusRed else StatusGreen,
                bgColor = if (pendingCount > 0) StatusRedSoft else StatusGreenSoft,
                modifier = Modifier.weight(0.9f)
            )
        }

        // Quick helper buttons
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onCopyLastMonthFixed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("copy_last_month_expenses_btn"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, AquaPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = null,
                    tint = AquaDeep,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Copy Last Month Fixed Expenses",
                    color = AquaDeep,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isNoExpenseToday) {
                Button(
                    onClick = onToggleNoExpenseToday,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("no_expense_today_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "No Expense Today ✓ (Tap to Undo)",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onToggleNoExpenseToday,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("no_expense_today_btn"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, StatusGreen),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = StatusGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "No Expense Today",
                        color = StatusGreen,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ExpenseCategoryBlockCard(
    summary: ExpenseCategorySummary,
    onAddEntry: (ExpenseCategory) -> Unit,
    onEditEntry: (ExpenseEntryEntity) -> Unit,
    onDeleteEntry: (ExpenseEntryEntity) -> Unit
) {
    val category = summary.category
    val isLogged = summary.isLogged
    val statusBg = if (isLogged) StatusGreenBg else StatusRedBg
    val statusBorder = if (isLogged) StatusGreenBorder else StatusRedBorder
    val statusColor = if (isLogged) StatusGreen else StatusRed
    val statusLabel = if (isLogged) "Logged" else "Pending"

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expense_block_${category.key.lowercase()}"),
        cornerRadius = 22.dp,
        borderColor = if (isLogged) StatusGreenBorder else StatusRedBorder.copy(alpha = 0.7f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFE0F2FE),
                    border = BorderStroke(1.dp, GlassAquaBorder)
                ) {
                    Box(modifier = Modifier.padding(9.dp)) {
                        Icon(
                            imageVector = expenseCategoryIcon(category),
                            contentDescription = category.displayName,
                            tint = AquaDeep,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = category.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = AquaDeep,
                            maxLines = 1
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = statusBg,
                            border = BorderStroke(1.dp, statusBorder)
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                ),
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isLogged) {
                            "${summary.entries.size} entr${if (summary.entries.size == 1) "y" else "ies"} • Cash ₹${formatRupeeAmount(summary.cashAmount)} • UPI ₹${formatRupeeAmount(summary.upiAmount)}"
                        } else {
                            "Add at least ₹0 to complete month"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLogged) TextSecondary else StatusRed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "₹${formatRupeeAmount(summary.totalAmount)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (isLogged) AquaDeep else TextMuted
                )
            }

            if (summary.entries.isNotEmpty()) {
                HorizontalDivider(color = GlassAquaBorder.copy(alpha = 0.7f))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    summary.entries.forEach { entry ->
                        ExpenseEntryRow(
                            entry = entry,
                            onEdit = { onEditEntry(entry) },
                            onDelete = { onDeleteEntry(entry) }
                        )
                    }
                }
            }

            Button(
                onClick = { onAddEntry(category) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_expense_${category.key.lowercase()}_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "+ Add Entry (${category.displayName})",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ExpenseEntryRow(
    entry: ExpenseEntryEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isUpi = entry.paymentMode.equals("UPI", ignoreCase = true)
    val dateLabel = AppDate.fromKey(entry.date)?.ddMmm() ?: entry.date
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Expense?", fontWeight = FontWeight.Bold, color = CustomerRed) },
            text = {
                Text("Remove ₹${formatRupeeAmount(entry.amount)} entry on $dateLabel?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CustomerRed)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, GlassAquaBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = AquaOcean
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isUpi) Color(0xFFE0F2FE) else StatusGreenBg,
                        border = BorderStroke(
                            1.dp,
                            if (isUpi) AquaPrimary.copy(alpha = 0.4f) else StatusGreenBorder
                        )
                    ) {
                        Text(
                            text = if (isUpi) "UPI" else "CASH",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.5.sp
                            ),
                            color = if (isUpi) AquaDeep else StatusGreen,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                    if (!entry.staffVendorName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFE0F2FE),
                            border = BorderStroke(1.dp, GlassAquaBorder)
                        ) {
                            Text(
                                text = entry.staffVendorName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                ),
                                color = AquaDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = entry.note.ifBlank { if (entry.amount == 0.0) "No Expense Confirmed" else "No note added" },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (entry.note.isNotBlank()) TextPrimary else TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "₹${formatRupeeAmount(entry.amount)}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = AquaDeep
            )

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_expense_${entry.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit Entry",
                    tint = AquaPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.testTag("delete_expense_${entry.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete Entry",
                    tint = CustomerRed,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun AddEditExpenseDialog(
    category: ExpenseCategory,
    selectedMonth: AppMonth,
    editingEntry: ExpenseEntryEntity?,
    existingVendors: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        date: AppDate,
        category: ExpenseCategory,
        amount: Double,
        paymentMode: String,
        note: String,
        staffVendorName: String?
    ) -> Unit
) {
    val defaultDate = remember(editingEntry, selectedMonth) {
        editingEntry?.let { AppDate.fromKey(it.date) } ?: run {
            val today = AppDate.today()
            if (today.toMonth() == selectedMonth) today else selectedMonth.atDay(1)
        }
    }

    var entryDate by remember(editingEntry, selectedMonth) { mutableStateOf(defaultDate) }
    var amountText by remember(editingEntry) {
        mutableStateOf(
            if (editingEntry != null) formatRupeeAmount(editingEntry.amount) else "0"
        )
    }
    var paymentMode by remember(editingEntry) {
        mutableStateOf(if (editingEntry?.paymentMode.equals("UPI", ignoreCase = true)) "UPI" else "CASH")
    }
    var note by remember(editingEntry) { mutableStateOf(editingEntry?.note ?: "") }
    val staffOptions = remember(existingVendors) {
        (existingVendors + "Other Staff").distinctBy { it.lowercase() }
    }
    var selectedStaff by remember(editingEntry, staffOptions) {
        val initial = editingEntry?.staffVendorName?.takeIf { it.isNotBlank() }
        mutableStateOf(initial ?: staffOptions.firstOrNull() ?: "Other Staff")
    }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialDate = entryDate,
            onSelectDate = { entryDate = it },
            onDismiss = { showDatePicker = false }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(1.2.dp, GlassAquaBorder),
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = expenseCategoryIcon(category),
                        contentDescription = null,
                        tint = AquaPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (editingEntry != null) "Edit ${category.displayName} Expense" else "Add ${category.displayName} Expense",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = AquaDeep
                    )
                }

                // Date Selector row
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF0F9FF),
                    border = BorderStroke(1.dp, GlassAquaBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { entryDate = entryDate.plusDays(-1) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous Day",
                                tint = AquaDeep
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showDatePicker = true }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = "Pick Date",
                                tint = AquaPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = entryDate.ddMmmYyyy(),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = AquaDeep
                            )
                        }
                        IconButton(onClick = { entryDate = entryDate.plusDays(1) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next Day",
                                tint = AquaDeep
                            )
                        }
                    }
                }

                // Staff = Vendor Link Selector
                if (category == ExpenseCategory.STAFF) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Select Staff / Vendor",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = AquaDeep
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            staffOptions.forEach { option ->
                                val isSelected = selectedStaff.equals(option, ignoreCase = true)
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedStaff = option }
                                        .testTag("staff_chip_${option.lowercase().replace(" ", "_")}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) AquaDeep else Color(0xFFF0F9FF),
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (isSelected) AquaDeep else GlassAquaBorder
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = option,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSelected) Color.White else AquaDeep,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Amount input (default 0 allowed)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        val parts = filtered.split(".")
                        amountText = if (parts.size <= 2) {
                            if (parts.size == 2) "${parts[0]}.${parts[1].take(2)}" else filtered
                        } else {
                            amountText
                        }.take(10)
                    },
                    label = { Text("Amount (₹) — 0 allowed for No Expense") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                // Cash / UPI toggle chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf("CASH" to "Cash", "UPI" to "UPI").forEach { (modeKey, modeLabel) ->
                        val isSelected = paymentMode.equals(modeKey, ignoreCase = true)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { paymentMode = modeKey }
                                .testTag("expense_mode_${modeKey.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) AquaPrimary else Color(0xFFF0F9FF),
                            border = BorderStroke(
                                1.2.dp,
                                if (isSelected) AquaPrimary else GlassAquaBorder
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = modeLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isSelected) Color.White else AquaDeep
                                )
                            }
                        }
                    }
                }

                // Note / Explanation input
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note / Explanation (Optional for ₹0)") },
                    placeholder = {
                        Text(
                            if (category == ExpenseCategory.STAFF) "Paid to $selectedStaff"
                            else "e.g., Shop rent, diesel refill, meter bill"
                        )
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_note_input"),
                    shape = RoundedCornerShape(14.dp)
                )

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
                            val parsedAmt = amountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                            onSave(
                                editingEntry?.id ?: 0L,
                                entryDate,
                                category,
                                parsedAmt,
                                paymentMode,
                                note,
                                if (category == ExpenseCategory.STAFF) selectedStaff else null
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_expense_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary)
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
