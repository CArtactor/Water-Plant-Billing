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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.BusinessProfileEntity
import com.example.data.model.MonthlyEarningReport
import com.example.data.model.buildExpenseGateMessage
import com.example.data.model.formatRupeeAmount
import com.example.ui.components.GlassCard
import com.example.ui.components.StatPillCard
import com.example.ui.theme.AquaDeep
import com.example.ui.theme.AquaOcean
import com.example.ui.theme.AquaPrimary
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
import com.example.util.EarningReportPdfHelper
import java.io.File
import kotlin.math.abs

@Composable
fun EarningReportContent(
    report: MonthlyEarningReport,
    profile: BusinessProfileEntity,
    onGoToExpenses: () -> Unit,
    onCheckGateOrBlock: () -> Boolean,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val expandedCats = remember { mutableStateMapOf<String, Boolean>() }
    var generatedPdfFile by remember { mutableStateOf<File?>(null) }

    generatedPdfFile?.let { pdfFile ->
        Dialog(onDismissRequest = { generatedPdfFile = null }) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.2.dp, GlassAquaBorder),
                shadowElevation = 14.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = AquaPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Earning Report PDF Ready",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = AquaDeep
                        )
                    }
                    Text(
                        text = "Generated PDF report for ${report.month.displayTitle()}. Choose how you want to export it:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Button(
                        onClick = {
                            try {
                                EarningReportPdfHelper.sharePdf(context, pdfFile, report, profile)
                            } catch (_: Exception) {
                                onNotify("Unable to open PDF share dialog.")
                            }
                            generatedPdfFile = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("report_share_pdf_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share PDF", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            try {
                                EarningReportPdfHelper.printOrSavePdf(context, pdfFile, report, profile)
                            } catch (_: Exception) {
                                onNotify("Unable to open Print / Save PDF dialog.")
                            }
                            generatedPdfFile = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("report_print_pdf_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary)
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download / Print PDF", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { generatedPdfFile = null },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Close", color = TextSecondary)
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Subtle checklist banner until all 5 categories are completed
        if (!report.isExpenseComplete) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_missing_expenses_banner"),
                shape = RoundedCornerShape(18.dp),
                color = StatusRedBg,
                border = BorderStroke(1.2.dp, StatusRedBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Missing Expenses",
                            tint = StatusRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = buildExpenseGateMessage(report.month, report.missingCategories),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = StatusRed
                        )
                    }
                    OutlinedButton(
                        onClick = onGoToExpenses,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusRed)
                    ) {
                        Text("Go to Expenses", color = StatusRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Revenue Summary Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Revenue Summary",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = AquaDeep
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatPillCard(
                        label = "Jars",
                        value = report.totalJars.toString(),
                        accentColor = AquaPrimary,
                        modifier = Modifier.weight(0.85f)
                    )
                    StatPillCard(
                        label = "Total Billed",
                        value = "₹${formatRupeeAmount(report.totalBilled)}",
                        accentColor = AquaDeep,
                        modifier = Modifier.weight(1.05f)
                    )
                    StatPillCard(
                        label = "Collected",
                        value = "₹${formatRupeeAmount(report.actualCollected)}",
                        accentColor = StatusGreen,
                        bgColor = StatusGreenSoft,
                        modifier = Modifier.weight(1.1f)
                    )
                }

                HorizontalDivider(color = GlassAquaBorder.copy(alpha = 0.7f))

                ReportMetricRow(
                    label = "Cash Collected",
                    value = "₹${formatRupeeAmount(report.cashCollected)}",
                    valueColor = StatusGreen
                )
                ReportMetricRow(
                    label = "UPI Collected",
                    value = "₹${formatRupeeAmount(report.upiCollected)}",
                    valueColor = AquaPrimary
                )
                ReportMetricRow(
                    label = "Pending Dues",
                    value = "₹${formatRupeeAmount(report.totalPendingDues)}",
                    valueColor = if (report.totalPendingDues > 0) StatusRed else StatusGreen
                )
                if (report.totalAdvanceCredits > 0) {
                    ReportMetricRow(
                        label = "Advance Credits (Next Month)",
                        value = "₹${formatRupeeAmount(report.totalAdvanceCredits)}",
                        valueColor = StatusGreen
                    )
                }
            }
        }

        // Vendor Summary Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Vendor Summary",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = AquaDeep
                )
                if (report.vendorSummaries.isEmpty()) {
                    Text(
                        text = "No vendor activity recorded for ${report.month.displayTitle()}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                } else {
                    report.vendorSummaries.forEach { v ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFF0F9FF),
                            border = BorderStroke(1.dp, GlassAquaBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = v.vendorName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = AquaDeep
                                    )
                                    Text(
                                        text = "${v.totalJars} Jars",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = AquaPrimary
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Collection: ₹${formatRupeeAmount(v.totalCollection)} (C ₹${formatRupeeAmount(v.cashCollection)} • U ₹${formatRupeeAmount(v.upiCollection)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Staff: ₹${formatRupeeAmount(v.staffPayoutTotal)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = AquaOcean
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // All 5 Expense Category Blocks with expandable itemized explanations
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Expenses (5 Categories)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = AquaDeep
                    )
                    Text(
                        text = "₹${formatRupeeAmount(report.totalExpenses)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = StatusRed
                    )
                }

                report.categorySummaries.forEach { catSummary ->
                    val key = catSummary.category.key
                    val isExpanded = expandedCats[key] ?: true
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(
                            1.dp,
                            if (catSummary.isLogged) GlassAquaBorder else StatusRedBorder
                        )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedCats[key] = !isExpanded }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = expenseCategoryIcon(catSummary.category),
                                    contentDescription = null,
                                    tint = AquaDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = catSummary.category.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = AquaDeep,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (catSummary.isLogged) StatusGreenBg else StatusRedBg
                                ) {
                                    Text(
                                        text = if (catSummary.isLogged) "Logged" else "Pending",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                        color = if (catSummary.isLogged) StatusGreen else StatusRed,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "₹${formatRupeeAmount(catSummary.totalAmount)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = AquaDeep
                                )
                                Icon(
                                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                                    tint = AquaOcean,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (catSummary.entries.isEmpty()) {
                                        Text(
                                            text = "No entries recorded yet.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusRed
                                        )
                                    } else {
                                        catSummary.entries.forEach { entry ->
                                            val dLabel = AppDate.fromKey(entry.date)?.ddMmm() ?: entry.date
                                            val staffPrefix = if (!entry.staffVendorName.isNullOrBlank()) "[${entry.staffVendorName}] " else ""
                                            val noteText = staffPrefix + entry.note.ifBlank { if (entry.amount == 0.0) "No Expense Confirmed" else "—" }
                                            val mode = if (entry.paymentMode.equals("UPI", ignoreCase = true)) "UPI" else "CASH"
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(Color.White, RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = dLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = AquaOcean
                                                )
                                                Text(
                                                    text = noteText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextPrimary,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = mode,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 9.5.sp
                                                    ),
                                                    color = if (mode == "UPI") AquaPrimary else StatusGreen
                                                )
                                                Text(
                                                    text = "₹${formatRupeeAmount(entry.amount)}",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = AquaDeep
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

        // Net Profit Summary Card
        val cashProfitColor = if (report.netCashProfit >= 0) StatusGreen else StatusRed
        val cashProfitBg = if (report.netCashProfit >= 0) StatusGreenBg else StatusRedBg
        val cashProfitBorder = if (report.netCashProfit >= 0) StatusGreenBorder else StatusRedBorder
        val billedProfitColor = if (report.netBilledProfit >= 0) StatusGreen else StatusRed

        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("earning_report_net_profit_card"),
            cornerRadius = 22.dp,
            borderColor = cashProfitBorder,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Net Profit Summary",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = AquaDeep
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = cashProfitBg,
                    border = BorderStroke(1.2.dp, cashProfitBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Net Cash Profit",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = AquaDeep
                            )
                            Text(
                                text = "Actual Collected − Total Expenses",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = "${if (report.netCashProfit < 0) "-" else ""}₹${formatRupeeAmount(abs(report.netCashProfit))}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = cashProfitColor
                        )
                    }
                }
                ReportMetricRow(
                    label = "Net Billed Profit (Billed − Expenses)",
                    value = "${if (report.netBilledProfit < 0) "-" else ""}₹${formatRupeeAmount(abs(report.netBilledProfit))}",
                    valueColor = billedProfitColor,
                    bold = true
                )
                HorizontalDivider(color = GlassAquaBorder.copy(alpha = 0.7f))
                ReportMetricRow(
                    label = "Cash Balance (₹${formatRupeeAmount(report.cashCollected)} − ₹${formatRupeeAmount(report.cashExpenses)})",
                    value = "${if (report.cashBalance < 0) "-" else ""}₹${formatRupeeAmount(abs(report.cashBalance))}",
                    valueColor = if (report.cashBalance >= 0) AquaDeep else StatusRed
                )
                ReportMetricRow(
                    label = "UPI Balance (₹${formatRupeeAmount(report.upiCollected)} − ₹${formatRupeeAmount(report.upiExpenses)})",
                    value = "${if (report.upiBalance < 0) "-" else ""}₹${formatRupeeAmount(abs(report.upiBalance))}",
                    valueColor = if (report.upiBalance >= 0) AquaDeep else StatusRed
                )
            }
        }

        // PDF-Only Export / Share Button
        Button(
            onClick = {
                if (!onCheckGateOrBlock()) return@Button
                try {
                    val file = EarningReportPdfHelper.generatePdfFile(context, report, profile)
                    generatedPdfFile = file
                } catch (_: Exception) {
                    onNotify("Could not generate Earning Report PDF.")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("download_share_report_pdf_btn"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (report.isExpenseComplete) AquaDeep else AquaOcean
            )
        ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Download / Share PDF",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
        }
    }
}

@Composable
private fun ReportMetricRow(
    label: String,
    value: String,
    valueColor: Color = AquaDeep,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            else MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
    }
}
