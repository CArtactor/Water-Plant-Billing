package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AttendanceEntity
import com.example.data.local.CustomerEntity
import com.example.data.model.VendorDailySummary
import com.example.data.model.normalizeVendorName
import com.example.ui.AmanCoolingUiState
import com.example.ui.TodayMode
import com.example.ui.components.AppDatePickerDialog
import com.example.ui.components.CustomerAddressMobileBox
import com.example.ui.components.DateNavigatorBar
import com.example.ui.components.GlassCard
import com.example.ui.components.StatPillCard
import com.example.ui.theme.AquaDeep
import com.example.ui.theme.AquaOcean
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CustomerRed
import com.example.ui.theme.GlassAquaBorder
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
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
import com.example.util.AppDate

@Composable
fun TodayScreen(
    uiState: AmanCoolingUiState,
    onShiftDate: (Int) -> Unit,
    onSelectDate: (AppDate) -> Unit,
    onJumpToToday: () -> Unit,
    onModeChange: (TodayMode) -> Unit,
    onDraftJarDelta: (Int) -> Unit,
    onDraftCollectionChange: (String) -> Unit,
    onDraftPaymentModeChange: (String) -> Unit,
    onSaveQuickAndAdvance: (Int) -> Unit,
    onQuickPrev: () -> Unit,
    onQuickNext: () -> Unit,
    onToggleAllDoneSerialGrid: () -> Unit,
    onSelectCustomerFromAllDoneGrid: (CustomerEntity) -> Unit,
    onExitQuickEditToAllDone: () -> Unit,
    onAddFirstCustomer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialDate = uiState.selectedDate,
            onSelectDate = onSelectDate,
            onDismiss = { showDatePicker = false }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DateNavigatorBar(
                selectedDate = uiState.selectedDate,
                todayDeviceDate = uiState.todayDeviceDate,
                onPrevDay = { onShiftDate(-1) },
                onNextDay = { onShiftDate(1) },
                onOpenCalendarPicker = { showDatePicker = true },
                onJumpToToday = onJumpToToday
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPillCard(
                    label = "Jars Today",
                    value = uiState.jarsToday.toString(),
                    accentColor = AquaPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "Present",
                    value = uiState.presentToday.toString(),
                    accentColor = StatusGreen,
                    bgColor = StatusGreenSoft.copy(alpha = 0.9f),
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "Absent",
                    value = uiState.absentToday.toString(),
                    accentColor = StatusRed,
                    bgColor = StatusRedSoft.copy(alpha = 0.9f),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Compact Today's Total Collection pill with Cash / UPI split
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("today_collection_summary_pill"),
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, AquaPrimary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StatusGreenBg
                    ) {
                        Box(modifier = Modifier.padding(6.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Payments,
                                contentDescription = "Collection",
                                tint = StatusGreen,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "Collection: ₹${uiState.todayCollectionTotal}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = AquaDeep,
                        maxLines = 1
                    )
                    Text(
                        text = "(Cash ₹${uiState.todayCashTotal} • UPI ₹${uiState.todayUpiTotal})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = AquaOcean,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            ModeSwitcherBar(
                selectedMode = uiState.todayMode,
                onModeChange = onModeChange
            )
        }

        if (uiState.customers.isEmpty()) {
            item {
                EmptyCustomersTodayCard(onAddFirstCustomer = onAddFirstCustomer)
            }
        } else if (uiState.todayMode == TodayMode.QUICK_CARD) {
            if (uiState.isAllDoneForSelectedDate && !uiState.isQuickEditFromAllDone) {
                item {
                    AllDoneCompletionCard(
                        selectedDate = uiState.selectedDate,
                        todayDeviceDate = uiState.todayDeviceDate,
                        totalJars = uiState.jarsToday,
                        presentCount = uiState.presentToday,
                        absentCount = uiState.absentToday,
                        customers = uiState.customers,
                        attendanceMap = uiState.selectedDateAttendance,
                        showSerialGrid = uiState.showAllDoneSerialGrid,
                        onToggleSerialGrid = onToggleAllDoneSerialGrid,
                        onSelectCustomer = onSelectCustomerFromAllDoneGrid
                    )
                }
            } else {
                val activeCustomer = uiState.activeQuickCustomer
                if (activeCustomer != null) {
                    item {
                        QuickAttendanceCard(
                            customer = activeCustomer,
                            totalCustomers = uiState.customers.size,
                            markedCount = uiState.selectedDateAttendance.size,
                            existingEntry = uiState.selectedDateAttendance[activeCustomer.id],
                            draftJars = uiState.quickCardDraftJars,
                            draftCollectionText = uiState.quickCardDraftCollectionText,
                            draftPaymentMode = uiState.quickCardDraftPaymentMode,
                            isEditFromAllDone = uiState.isQuickEditFromAllDone,
                            onExitToAllDone = onExitQuickEditToAllDone,
                            onDraftDelta = onDraftJarDelta,
                            onDraftCollectionChange = onDraftCollectionChange,
                            onDraftPaymentModeChange = onDraftPaymentModeChange,
                            onQuickSave = onSaveQuickAndAdvance,
                            onPrev = onQuickPrev,
                            onNext = onQuickNext
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.vendorSummaries,
                key = { "vendor_${it.vendorName.lowercase()}" }
            ) { summary ->
                VendorBlockCard(summary = summary)
            }

            item(key = "all_vendors_total_card") {
                AllVendorsTotalCard(
                    totalCustomers = uiState.customers.size,
                    totalJars = uiState.jarsToday,
                    totalCollection = uiState.todayCollectionTotal,
                    totalVendors = uiState.vendorSummaries.size,
                    selectedDateLabel = uiState.selectedDate.ddMmm()
                )
            }
        }
    }
}

@Composable
private fun ModeSwitcherBar(
    selectedMode: TodayMode,
    onModeChange: (TodayMode) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, GlassAquaBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val quickSelected = selectedMode == TodayMode.QUICK_CARD
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onModeChange(TodayMode.QUICK_CARD) }
                    .testTag("mode_quick_card_btn"),
                shape = RoundedCornerShape(14.dp),
                color = if (quickSelected) AquaPrimary else Color.Transparent
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.mode_quick_card),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (quickSelected) Color.White else AquaDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val vendorBlockSelected = selectedMode == TodayMode.VENDOR_BLOCK
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onModeChange(TodayMode.VENDOR_BLOCK) }
                    .testTag("mode_vendor_block_btn"),
                shape = RoundedCornerShape(14.dp),
                color = if (vendorBlockSelected) AquaPrimary else Color.Transparent
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.mode_vendor_block),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (vendorBlockSelected) Color.White else AquaDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAttendanceCard(
    customer: CustomerEntity,
    totalCustomers: Int,
    markedCount: Int,
    existingEntry: AttendanceEntity?,
    draftJars: Int,
    draftCollectionText: String,
    draftPaymentMode: String,
    isEditFromAllDone: Boolean,
    onExitToAllDone: () -> Unit,
    onDraftDelta: (Int) -> Unit,
    onDraftCollectionChange: (String) -> Unit,
    onDraftPaymentModeChange: (String) -> Unit,
    onQuickSave: (Int) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val progress = if (totalCustomers > 0) markedCount.toFloat() / totalCustomers.toFloat() else 0f

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_attendance_card"),
        cornerRadius = 24.dp,
        containerColor = Color.White.copy(alpha = 0.88f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFE0F2FE),
                    border = BorderStroke(1.dp, GlassAquaBorder)
                ) {
                    Text(
                        text = "Sl. No. ${customer.serialNumber} / $totalCustomers",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = AquaDeep,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                if (isEditFromAllDone) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onExitToAllDone() }
                            .testTag("back_to_all_done_btn"),
                        shape = RoundedCornerShape(50),
                        color = StatusGreenBg,
                        border = BorderStroke(1.dp, StatusGreen)
                    ) {
                        Text(
                            text = stringResource(R.string.btn_back_to_all_done),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = StatusGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Text(
                        text = "$markedCount / $totalCustomers Marked",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = AquaOcean
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50)),
                color = AquaPrimary,
                trackColor = Color(0xFFE0F2FE)
            )

            // Customer Name (Bold Red) + Existing status pill if already filled
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = CustomerRed,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (existingEntry != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    val isAbsent = existingEntry.jars == 0
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isAbsent) StatusRedBg else StatusGreenBg,
                        border = BorderStroke(1.dp, if (isAbsent) StatusRedBorder else StatusGreenBorder)
                    ) {
                        Text(
                            text = if (isAbsent) "Saved: Absent" else "Saved: ${existingEntry.jars} Jar${if (existingEntry.jars > 1) "s" else ""}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isAbsent) StatusRed else StatusGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Compact Vendor badge inside customer details card
            val displayVendor = normalizeVendorName(customer.vendorName).ifEmpty { "Unassigned" }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFE0F2FE),
                border = BorderStroke(1.dp, AquaPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.testTag("quick_card_vendor_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalShipping,
                        contentDescription = "Vendor",
                        tint = AquaDeep,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Vendor: $displayVendor",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = AquaDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Blue Address + Mobile Box + Rate tag
            CustomerAddressMobileBox(
                address = customer.address,
                mobile = customer.mobile,
                trailingContent = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AquaPrimary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "₹${customer.ratePerJar}/jar",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = AquaDeep,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            )

            // Big Jar Count Stepper
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFF0F9FF),
                border = BorderStroke(1.dp, GlassAquaBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .clickable(enabled = draftJars > 0) { onDraftDelta(-1) }
                            .testTag("stepper_minus_btn"),
                        shape = CircleShape,
                        color = if (draftJars > 0) Color.White else Color.White.copy(alpha = 0.45f),
                        border = BorderStroke(1.5.dp, if (draftJars > 0) AquaPrimary else GlassAquaBorder),
                        shadowElevation = if (draftJars > 0) 2.dp else 0.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "Decrease Jars",
                                tint = if (draftJars > 0) AquaDeep else TextMuted
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (draftJars == 0) "0" else draftJars.toString(),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = if (draftJars == 0) StatusRed else AquaDeep
                        )
                        Text(
                            text = if (draftJars == 0) "Absent (0 Jars)" else "Water Jar${if (draftJars > 1) "s" else ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (draftJars == 0) StatusRed else AquaOcean
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .clickable { onDraftDelta(1) }
                            .testTag("stepper_plus_btn"),
                        shape = CircleShape,
                        color = AquaPrimary,
                        shadowElevation = 3.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Increase Jars",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Quick Buttons: Absent (0), 1 Jar ✓, 2 Jars ✓, 3 Jars ✓
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickJarButton(
                    label = "Absent",
                    subLabel = "(0)",
                    containerColor = StatusRedBg,
                    contentColor = StatusRed,
                    borderColor = StatusRedBorder,
                    onClick = { onQuickSave(0) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_btn_absent")
                )
                QuickJarButton(
                    label = "1 Jar",
                    subLabel = "✓",
                    containerColor = StatusGreenBg,
                    contentColor = StatusGreen,
                    borderColor = StatusGreenBorder,
                    onClick = { onQuickSave(1) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_btn_1")
                )
                QuickJarButton(
                    label = "2 Jars",
                    subLabel = "✓",
                    containerColor = StatusGreenBg,
                    contentColor = StatusGreen,
                    borderColor = StatusGreenBorder,
                    onClick = { onQuickSave(2) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_btn_2")
                )
                QuickJarButton(
                    label = "3 Jars",
                    subLabel = "✓",
                    containerColor = StatusGreenBg,
                    contentColor = StatusGreen,
                    borderColor = StatusGreenBorder,
                    onClick = { onQuickSave(3) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_btn_3")
                )
            }

            // Frosted "Today's Collection" Section (default 0, Cash / UPI toggle)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_collection_section"),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFF0F9FF),
                border = BorderStroke(1.dp, GlassAquaBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Payments,
                            contentDescription = "Today's Collection",
                            tint = AquaDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Today's Collection",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = AquaDeep
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draftCollectionText,
                            onValueChange = onDraftCollectionChange,
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("quick_collection_input"),
                            prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = AquaDeep) },
                            placeholder = { Text("0") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AquaPrimary,
                                unfocusedBorderColor = GlassAquaBorder,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            )
                        )

                        val isCash = !draftPaymentMode.equals("UPI", ignoreCase = true)
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onDraftPaymentModeChange("CASH") }
                                .testTag("quick_mode_cash"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCash) AquaPrimary else Color.White,
                            border = BorderStroke(1.2.dp, if (isCash) AquaPrimary else GlassAquaBorder)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = "Cash",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isCash) Color.White else AquaDeep
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onDraftPaymentModeChange("UPI") }
                                .testTag("quick_mode_upi"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (!isCash) AquaPrimary else Color.White,
                            border = BorderStroke(1.2.dp, if (!isCash) AquaPrimary else GlassAquaBorder)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = "UPI",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (!isCash) Color.White else AquaDeep
                                )
                            }
                        }
                    }
                }
            }

            // Prev, Save & Next, Next buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPrev,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .testTag("quick_prev_btn"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, AquaPrimary.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Prev",
                        modifier = Modifier.size(16.dp),
                        tint = AquaDeep
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_prev),
                        color = AquaDeep,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = { onQuickSave(draftJars) },
                    modifier = Modifier
                        .weight(1.6f)
                        .height(48.dp)
                        .testTag("quick_save_next_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isEditFromAllDone) "Save & Done" else stringResource(R.string.btn_save_next),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onNext,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .testTag("quick_next_btn"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, AquaPrimary.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.btn_next),
                        color = AquaDeep,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next",
                        modifier = Modifier.size(16.dp),
                        tint = AquaDeep
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickJarButton(
    label: String,
    subLabel: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.2.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = contentColor
            )
        }
    }
}

@Composable
private fun AllDoneCompletionCard(
    selectedDate: AppDate,
    todayDeviceDate: AppDate,
    totalJars: Int,
    presentCount: Int,
    absentCount: Int,
    customers: List<CustomerEntity>,
    attendanceMap: Map<Long, AttendanceEntity>,
    showSerialGrid: Boolean,
    onToggleSerialGrid: () -> Unit,
    onSelectCustomer: (CustomerEntity) -> Unit
) {
    var popped by remember { mutableStateOf(false) }
    LaunchedEffect(selectedDate) { popped = true }
    val scale by animateFloatAsState(
        targetValue = if (popped) 1f else 0.5f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "AllDoneCheckScale"
    )

    val subtitle = if (selectedDate == todayDeviceDate) {
        "Today's data is complete."
    } else {
        "${selectedDate.ddMmm()}'s data is complete."
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("all_done_card"),
        cornerRadius = 26.dp,
        containerColor = Color.White.copy(alpha = 0.90f),
        borderColor = StatusGreenBorder
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(StatusGreen, Color(0xFF22C55E)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "All Done",
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
            }

            Text(
                text = stringResource(R.string.all_done_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = StatusGreen
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = AquaDeep,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPillCard(
                    label = "Total Jars",
                    value = totalJars.toString(),
                    accentColor = AquaPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "Present",
                    value = presentCount.toString(),
                    accentColor = StatusGreen,
                    bgColor = StatusGreenSoft,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "Absent",
                    value = absentCount.toString(),
                    accentColor = StatusRed,
                    bgColor = StatusRedSoft,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedButton(
                onClick = onToggleSerialGrid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("edit_entry_select_sl_btn"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.3.dp, AquaPrimary)
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    tint = AquaDeep,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_edit_entry_select_sl),
                    style = MaterialTheme.typography.labelLarge,
                    color = AquaDeep
                )
            }

            AnimatedVisibility(
                visible = showSerialGrid,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 176.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF0F9FF),
                    border = BorderStroke(1.dp, GlassAquaBorder)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 176.dp)
                            .padding(8.dp)
                            .testTag("all_done_serial_grid"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(customers, key = { it.id }) { cust ->
                            val jars = attendanceMap[cust.id]?.jars ?: 0
                            val isAbsent = jars == 0
                            val firstName = cust.name.trim().split(" ").firstOrNull().orEmpty()
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectCustomer(cust) }
                                    .testTag("serial_block_${cust.serialNumber}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isAbsent) StatusRedBg else StatusGreenBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isAbsent) StatusRedBorder else StatusGreenBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "#${cust.serialNumber}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = AquaDeep,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = firstName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isAbsent) "Absent" else "$jars Jar${if (jars > 1) "s" else ""}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        color = if (isAbsent) StatusRed else StatusGreen,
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

@Composable
private fun VendorBlockCard(
    summary: VendorDailySummary
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vendor_block_${summary.vendorName.lowercase().replace(" ", "_")}"),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFE0F2FE),
                    border = BorderStroke(1.dp, GlassAquaBorder)
                ) {
                    Box(
                        modifier = Modifier.padding(7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = "Vendor",
                            tint = AquaDeep,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = summary.vendorName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = AquaDeep,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFE0F2FE),
                    border = BorderStroke(1.dp, AquaPrimary.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "${summary.totalCustomers} Customer${if (summary.totalCustomers == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = AquaOcean,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPillCard(
                    label = "Jars Sold",
                    value = summary.totalJars.toString(),
                    accentColor = AquaPrimary,
                    bgColor = Color(0xFFF0F9FF),
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "Present",
                    value = summary.presentCount.toString(),
                    accentColor = StatusGreen,
                    bgColor = StatusGreenSoft,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "Absent",
                    value = summary.absentCount.toString(),
                    accentColor = StatusRed,
                    bgColor = StatusRedSoft,
                    modifier = Modifier.weight(1f)
                )
            }

            // Vendor Today's Collection pill
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = StatusGreenSoft,
                border = BorderStroke(1.dp, StatusGreenBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Payments,
                            contentDescription = "Today's Collection",
                            tint = StatusGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Today's Collection",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = AquaDeep
                        )
                    }
                    Text(
                        text = if (summary.todayCollectionTotal > 0) {
                            "₹${summary.todayCollectionTotal} (C ₹${summary.todayCashTotal} • U ₹${summary.todayUpiTotal})"
                        } else {
                            "₹0"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = StatusGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (summary.pendingCount > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = StatusAmberBg,
                    border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("vendor_pending_pill_${summary.vendorName.lowercase().replace(" ", "_")}")
                ) {
                    Text(
                        text = "Pending / Unmarked: ${summary.pendingCount}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = StatusAmber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AllVendorsTotalCard(
    totalCustomers: Int,
    totalJars: Int,
    totalCollection: Int,
    totalVendors: Int,
    selectedDateLabel: String
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("all_vendors_total_card"),
        cornerRadius = 22.dp,
        containerColor = Color(0xFFE0F2FE).copy(alpha = 0.92f),
        borderColor = AquaPrimary.copy(alpha = 0.45f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "All Vendors Total",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = AquaDeep
                )
                Text(
                    text = "$totalVendors Vendor${if (totalVendors == 1) "" else "s"} • $selectedDateLabel",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = AquaOcean
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPillCard(
                    label = "Customers",
                    value = totalCustomers.toString(),
                    accentColor = AquaDeep,
                    bgColor = Color.White,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "Jars Sold",
                    value = totalJars.toString(),
                    accentColor = AquaPrimary,
                    bgColor = Color.White,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "Collection",
                    value = "₹$totalCollection",
                    accentColor = StatusGreen,
                    bgColor = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EmptyCustomersTodayCard(onAddFirstCustomer: () -> Unit) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE0F2FE)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.WaterDrop,
                    contentDescription = null,
                    tint = AquaPrimary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = "Welcome to Aman Cooling",
                style = MaterialTheme.typography.titleLarge,
                color = AquaDeep
            )
            Text(
                text = "Add your water jar customers to start tracking daily attendance and monthly bills.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAddFirstCustomer,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_add_customer_btn"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary)
            ) {
                Icon(
                    imageVector = Icons.Filled.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Add First Customer",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
