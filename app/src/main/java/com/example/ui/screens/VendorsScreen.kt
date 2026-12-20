package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.AttendanceEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.DailyCollectionEntity
import com.example.data.model.CustomerMonthlyBill
import com.example.data.model.VendorOverviewSummary
import com.example.data.model.buildVendorPendingDuesShareMessage
import com.example.ui.AmanCoolingUiState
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
import kotlin.math.abs

import com.example.data.local.ExpenseEntryEntity
import com.example.data.model.formatRupeeAmount

@Composable
fun VendorsScreen(
    uiState: AmanCoolingUiState,
    selectedVendorDetailName: String?,
    onShiftDate: (Int) -> Unit,
    onSelectDate: (AppDate) -> Unit,
    onJumpToToday: () -> Unit,
    onOpenVendorDetail: (String) -> Unit,
    onCloseVendorDetail: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }
    var collectionModalVendorName by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialDate = uiState.selectedDate,
            onSelectDate = onSelectDate,
            onDismiss = { showDatePicker = false }
        )
    }

    val billsByCustomerId = remember(uiState.selectedDateMonthBills) {
        uiState.selectedDateMonthBills.associateBy { it.customer.id }
    }
    val staffPayoutsMap = remember(uiState.allExpenses, uiState.selectedDate) {
        uiState.staffPayoutsForSelectedDateMonth
    }

    // Active vendor detail lookup (reactive to selected date!)
    val activeDetailVendor = remember(selectedVendorDetailName, uiState.vendorOverviewSummaries) {
        selectedVendorDetailName?.let { name ->
            uiState.vendorOverviewSummaries.firstOrNull {
                it.vendorName.equals(name, ignoreCase = true)
            }
        }
    }

    // Active collection breakdown modal lookup
    val activeCollectionVendor = remember(collectionModalVendorName, uiState.vendorOverviewSummaries) {
        collectionModalVendorName?.let { name ->
            uiState.vendorOverviewSummaries.firstOrNull {
                it.vendorName.equals(name, ignoreCase = true)
            }
        }
    }

    if (activeCollectionVendor != null) {
        VendorTodayCollectionDialog(
            vendor = activeCollectionVendor,
            selectedDate = uiState.selectedDate,
            onDismiss = { collectionModalVendorName = null }
        )
    }

    if (activeDetailVendor != null) {
        val vendorStaffEntries = staffPayoutsMap[activeDetailVendor.vendorName.lowercase()].orEmpty()
        BackHandler { onCloseVendorDetail() }
        VendorDetailScreen(
            vendor = activeDetailVendor,
            selectedDate = uiState.selectedDate,
            attendanceMap = uiState.selectedDateAttendance,
            collectionMap = uiState.selectedDateCollections,
            billsByCustomerId = billsByCustomerId,
            staffPayoutEntries = vendorStaffEntries,
            onShiftDate = onShiftDate,
            onBack = onCloseVendorDetail,
            onSharePendingDues = {
                val msg = buildVendorPendingDuesShareMessage(
                    firmName = uiState.businessProfile.firmName,
                    vendorName = activeDetailVendor.vendorName,
                    date = uiState.selectedDate,
                    customers = activeDetailVendor.customers,
                    billsByCustomerId = billsByCustomerId
                )
                if (msg == null) {
                    onNotify("No pending dues to share for this vendor!")
                } else {
                    try {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, msg)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Pending Dues"))
                    } catch (_: Exception) {
                        onNotify("Unable to open share dialog.")
                    }
                }
            },
            onOpenCollectionBreakdown = { collectionModalVendorName = activeDetailVendor.vendorName },
            modifier = modifier
        )
        return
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
                onJumpToToday = onJumpToToday,
                tagPrefix = "vendors_date"
            )
        }

        // Summary Strip: Total Vendors | Collection (selected date) | Total Pending Dues
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPillCard(
                    label = "Vendors",
                    value = uiState.vendorOverviewSummaries.size.toString(),
                    accentColor = AquaDeep,
                    modifier = Modifier.weight(0.85f)
                )
                StatPillCard(
                    label = "Collection (${uiState.selectedDate.ddMmm()})",
                    value = "₹${uiState.todayCollectionTotal}",
                    accentColor = StatusGreen,
                    bgColor = StatusGreenSoft.copy(alpha = 0.92f),
                    modifier = Modifier.weight(1.1f)
                )
                StatPillCard(
                    label = "Pending Dues",
                    value = "₹${uiState.vendorsTotalPendingDue}",
                    accentColor = if (uiState.vendorsTotalPendingDue > 0) StatusRed else StatusGreen,
                    bgColor = if (uiState.vendorsTotalPendingDue > 0) StatusRedSoft.copy(alpha = 0.92f) else StatusGreenSoft.copy(alpha = 0.92f),
                    modifier = Modifier.weight(1.05f)
                )
            }
        }

        if (uiState.vendorOverviewSummaries.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = null,
                            tint = AquaPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No Vendors Yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = AquaDeep
                        )
                        Text(
                            text = "Add customers and assign a Vendor Name in the Customers tab to manage vendors and daily collections.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.vendorOverviewSummaries,
                key = { "overview_${it.vendorName.lowercase()}" }
            ) { vendor ->
                val vStaffTotal = staffPayoutsMap[vendor.vendorName.lowercase()]
                    .orEmpty()
                    .sumOf { it.amount.coerceAtLeast(0.0) }
                VendorOverviewCard(
                    vendor = vendor,
                    staffPayoutMonthTotal = vStaffTotal,
                    onCardClick = { onOpenVendorDetail(vendor.vendorName) },
                    onTodayCollectionClick = { collectionModalVendorName = vendor.vendorName }
                )
            }
        }
    }
}

@Composable
private fun VendorOverviewCard(
    vendor: VendorOverviewSummary,
    staffPayoutMonthTotal: Double,
    onCardClick: () -> Unit,
    onTodayCollectionClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable { onCardClick() }
            .testTag("vendors_tab_card_${vendor.vendorName.lowercase().replace(" ", "_")}"),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Box(modifier = Modifier.padding(7.dp)) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = "Vendor",
                            tint = AquaDeep,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = vendor.vendorName,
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
                        text = "${vendor.customers.size} Customer${if (vendor.customers.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = AquaOcean,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(0.01f))
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Open Vendor Details",
                    tint = AquaOcean
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPillCard(
                    label = "Jars (Date)",
                    value = vendor.totalJarsOnDate.toString(),
                    accentColor = AquaPrimary,
                    bgColor = Color(0xFFF0F9FF),
                    modifier = Modifier.weight(0.95f)
                )
                StatPillCard(
                    label = "Total Paid",
                    value = "₹${vendor.totalMonthPaid}",
                    accentColor = StatusGreen,
                    bgColor = StatusGreenSoft,
                    modifier = Modifier.weight(1f)
                )
                val isAdvanceOnly = vendor.totalPendingDue == 0 && vendor.totalAdvanceCredit > 0
                StatPillCard(
                    label = when {
                        isAdvanceOnly -> "Advance"
                        vendor.totalPendingDue == 0 -> "Settled"
                        else -> "Pending Due"
                    },
                    value = if (isAdvanceOnly) "₹${vendor.totalAdvanceCredit}" else "₹${vendor.totalPendingDue}",
                    accentColor = if (vendor.totalPendingDue > 0) StatusRed else StatusGreen,
                    bgColor = if (vendor.totalPendingDue > 0) StatusRedSoft else StatusGreenSoft,
                    modifier = Modifier.weight(1.05f)
                )
            }

            // Clickable Today's Collection pill (opens breakdown modal of only customers who paid > 0)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onTodayCollectionClick() }
                    .testTag("vendor_today_collection_btn_${vendor.vendorName.lowercase().replace(" ", "_")}"),
                shape = RoundedCornerShape(14.dp),
                color = if (vendor.todayCollectionTotal > 0) StatusGreenBg else Color(0xFFF0F9FF),
                border = BorderStroke(
                    1.2.dp,
                    if (vendor.todayCollectionTotal > 0) StatusGreenBorder else GlassAquaBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Payments,
                            contentDescription = "Today's Collection",
                            tint = if (vendor.todayCollectionTotal > 0) StatusGreen else AquaOcean,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Today's Collection: ₹${vendor.todayCollectionTotal}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (vendor.todayCollectionTotal > 0) StatusGreen else AquaDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (vendor.todayPaidItems.isNotEmpty()) {
                                    "Cash ₹${vendor.todayCashTotal} • UPI ₹${vendor.todayUpiTotal} • Tap to view ${vendor.todayPaidItems.size}"
                                } else {
                                    "Tap to view collection list"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = if (vendor.todayCollectionTotal > 0) StatusGreen else AquaOcean,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Staff Payout Paid (This Month) badge synced live from Bills -> Expenses (STAFF)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vendor_staff_payout_${vendor.vendorName.lowercase().replace(" ", "_")}"),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF0F9FF),
                border = BorderStroke(1.dp, GlassAquaBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Staff Payout Paid (This Month):",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = AquaOcean
                    )
                    Text(
                        text = "₹${formatRupeeAmount(staffPayoutMonthTotal)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = AquaDeep
                    )
                }
            }
        }
    }
}

@Composable
private fun VendorTodayCollectionDialog(
    vendor: VendorOverviewSummary,
    selectedDate: AppDate,
    onDismiss: () -> Unit
) {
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
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${vendor.vendorName} — Collections",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = AquaDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = selectedDate.ddMmmYyyy(),
                            style = MaterialTheme.typography.bodySmall,
                            color = AquaOcean
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = TextSecondary
                        )
                    }
                }

                if (vendor.todayPaidItems.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF0F9FF),
                        border = BorderStroke(1.dp, GlassAquaBorder)
                    ) {
                        Text(
                            text = "No collections recorded for ${selectedDate.ddMmmYyyy()}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 22.dp, horizontal = 14.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = vendor.todayPaidItems,
                            key = { it.customer.id }
                        ) { item ->
                            val isUpi = item.paymentMode.equals("UPI", ignoreCase = true)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, GlassAquaBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFE0F2FE)
                                    ) {
                                        Text(
                                            text = "#${item.customer.serialNumber}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = AquaDeep,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }

                                    Text(
                                        text = item.customer.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = CustomerRed,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isUpi) Color(0xFFE0F2FE) else StatusGreenBg,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isUpi) AquaPrimary.copy(alpha = 0.45f) else StatusGreenBorder
                                        )
                                    ) {
                                        Text(
                                            text = if (isUpi) "UPI" else "CASH",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.sp
                                            ),
                                            color = if (isUpi) AquaDeep else StatusGreen,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }

                                    Text(
                                        text = "₹${item.amount}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = StatusGreen
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = GlassAquaBorder)

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = StatusGreenSoft,
                        border = BorderStroke(1.dp, StatusGreenBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Total Collected",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = AquaDeep
                                )
                                Text(
                                    text = "Cash ₹${vendor.todayCashTotal} • UPI ₹${vendor.todayUpiTotal}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AquaOcean
                                )
                            }
                            Text(
                                text = "₹${vendor.todayCollectionTotal}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = StatusGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VendorDetailScreen(
    vendor: VendorOverviewSummary,
    selectedDate: AppDate,
    attendanceMap: Map<Long, AttendanceEntity>,
    collectionMap: Map<Long, DailyCollectionEntity>,
    billsByCustomerId: Map<Long, CustomerMonthlyBill>,
    staffPayoutEntries: List<ExpenseEntryEntity>,
    onShiftDate: (Int) -> Unit,
    onBack: () -> Unit,
    onSharePendingDues: () -> Unit,
    onOpenCollectionBreakdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("vendor_detail_screen"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("vendor_detail_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Vendors",
                                tint = AquaDeep
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = vendor.vendorName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = AquaDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Vendor Detail • ${selectedDate.toMonth().displayTitle()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AquaOcean,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onSharePendingDues,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("vendor_detail_share_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share Pending Dues",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Share", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    // Compact "< Date >" selector inside detail view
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
                            IconButton(
                                onClick = { onShiftDate(-1) },
                                modifier = Modifier.testTag("vendor_detail_prev_date")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous Day",
                                    tint = AquaDeep
                                )
                            }
                            Text(
                                text = "${selectedDate.ddMmmYyyy()} • ${selectedDate.weekdayFull()}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = AquaDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = { onShiftDate(1) },
                                modifier = Modifier.testTag("vendor_detail_next_date")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next Day",
                                    tint = AquaDeep
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4 Summary stats: Total Customers, Jars Sold, Today's Collection, Total Pending Dues
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatPillCard(
                        label = "Customers",
                        value = vendor.customers.size.toString(),
                        accentColor = AquaDeep,
                        modifier = Modifier.weight(1f)
                    )
                    StatPillCard(
                        label = "Jars (${selectedDate.ddMmm()})",
                        value = vendor.totalJarsOnDate.toString(),
                        accentColor = AquaPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenCollectionBreakdown() }
                    ) {
                        StatPillCard(
                            label = "Collection (${selectedDate.ddMmm()})",
                            value = "₹${vendor.todayCollectionTotal}",
                            accentColor = StatusGreen,
                            bgColor = StatusGreenSoft,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    StatPillCard(
                        label = "Pending Dues",
                        value = "₹${vendor.totalPendingDue}",
                        accentColor = if (vendor.totalPendingDue > 0) StatusRed else StatusGreen,
                        bgColor = if (vendor.totalPendingDue > 0) StatusRedSoft else StatusGreenSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Staff Payout Paid (This Month) card + itemized list synced from Expenses
        item {
            val staffTotal = staffPayoutEntries.sumOf { it.amount.coerceAtLeast(0.0) }
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vendor_detail_staff_payout_card"),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Staff Payout Paid (This Month)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = AquaDeep
                            )
                            Text(
                                text = "Synced from Bills → Expenses → Staff",
                                style = MaterialTheme.typography.labelSmall,
                                color = AquaOcean
                            )
                        }
                        Text(
                            text = "₹${formatRupeeAmount(staffTotal)}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = AquaDeep
                        )
                    }

                    if (staffPayoutEntries.isEmpty()) {
                        Text(
                            text = "No staff payouts recorded for ${vendor.vendorName} in ${selectedDate.toMonth().displayTitle()}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    } else {
                        HorizontalDivider(color = GlassAquaBorder.copy(alpha = 0.7f))
                        staffPayoutEntries.forEach { entry ->
                            val dLabel = AppDate.fromKey(entry.date)?.ddMmm() ?: entry.date
                            val isUpi = entry.paymentMode.equals("UPI", ignoreCase = true)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF0F9FF),
                                border = BorderStroke(1.dp, GlassAquaBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = dLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = AquaOcean
                                    )
                                    Text(
                                        text = entry.note.ifBlank { "Paid to ${vendor.vendorName}" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (isUpi) "UPI" else "CASH",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp
                                        ),
                                        color = if (isUpi) AquaPrimary else StatusGreen
                                    )
                                    Text(
                                        text = "₹${formatRupeeAmount(entry.amount)}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = AquaDeep
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        items(
            items = vendor.customers,
            key = { "detail_cust_${it.id}" }
        ) { customer ->
            val att = attendanceMap[customer.id]
            val coll = collectionMap[customer.id]
            val bill = billsByCustomerId[customer.id]
            VendorCustomerDetailCard(
                customer = customer,
                selectedDate = selectedDate,
                attendance = att,
                collection = coll,
                bill = bill
            )
        }
    }
}

@Composable
private fun VendorCustomerDetailCard(
    customer: CustomerEntity,
    selectedDate: AppDate,
    attendance: AttendanceEntity?,
    collection: DailyCollectionEntity?,
    bill: CustomerMonthlyBill?
) {
    val jarLabel = when {
        attendance == null -> "Not Filled"
        attendance.jars == 0 -> "Absent"
        else -> "${attendance.jars} Jar${if (attendance.jars > 1) "s" else ""}"
    }
    val jarColor = when {
        attendance == null -> TextMuted
        attendance.jars == 0 -> StatusRed
        else -> StatusGreen
    }
    val jarBg = when {
        attendance == null -> Color(0xFFF1F5F9)
        attendance.jars == 0 -> StatusRedBg
        else -> StatusGreenBg
    }

    val collAmount = collection?.amount ?: 0
    val collMode = if (collection?.paymentMode.equals("UPI", ignoreCase = true)) "UPI" else "CASH"
    val balanceDue = bill?.balanceDue ?: customer.openingDue
    val totalPaid = bill?.amountPaid ?: 0

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vendor_detail_customer_${customer.serialNumber}"),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Text(
                        text = "Sl. #${customer.serialNumber}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = AquaDeep,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = CustomerRed,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            CustomerAddressMobileBox(
                address = customer.address,
                mobile = customer.mobile
            )

            // Selected Date Jars + Today's Collection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = jarBg,
                    border = BorderStroke(1.dp, jarColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "${selectedDate.ddMmm()}: $jarLabel",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = jarColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (collAmount > 0) StatusGreenBg else Color(0xFFF1F5F9),
                    border = BorderStroke(
                        1.dp,
                        if (collAmount > 0) StatusGreenBorder else GlassAquaBorder
                    )
                ) {
                    Text(
                        text = if (collAmount > 0) "₹$collAmount ($collMode)" else "Coll: ₹0",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (collAmount > 0) StatusGreen else TextMuted,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Total Paid (Month Ledger) + Pending Due / Settled / Advance Credit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Paid: ₹$totalPaid",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = AquaDeep
                )

                val balanceLabel = when {
                    balanceDue > 0 -> "Pending Due: ₹$balanceDue"
                    balanceDue == 0 -> "Settled (₹0 Due)"
                    else -> "Advance Credit: ₹${abs(balanceDue)}"
                }
                val balanceColor = if (balanceDue > 0) StatusRed else StatusGreen
                val balanceBg = if (balanceDue > 0) StatusRedBg else StatusGreenBg
                val balanceBorder = if (balanceDue > 0) StatusRedBorder else StatusGreenBorder

                Surface(
                    shape = RoundedCornerShape(50),
                    color = balanceBg,
                    border = BorderStroke(1.dp, balanceBorder)
                ) {
                    Text(
                        text = balanceLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = balanceColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
