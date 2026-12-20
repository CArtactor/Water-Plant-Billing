package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.BusinessProfileEntity
import com.example.data.model.BillSlipData
import com.example.ui.components.BusinessLogoBadge
import com.example.ui.theme.AddressBlue
import com.example.ui.theme.AddressBoxBg
import com.example.ui.theme.AddressBoxBorder
import com.example.ui.theme.AquaDeep
import com.example.ui.theme.AquaOcean
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CustomerRed
import com.example.ui.theme.GlassAquaBorder
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.BillDocumentHelper
import com.example.util.ImageUtils

@Composable
fun BillSlipModal(
    slip: BillSlipData,
    profile: BusinessProfileEntity,
    onAutoSaveOnPdfPrint: (BillSlipData) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val stampBlackBitmap = remember(profile.stampBytes) {
        ImageUtils.convertStampToBlackInk(profile.stampBytes)
    }
    val firmName = profile.firmName.ifBlank { "Aman Cooling" }
    val savedUpis = remember(profile.upiId1, profile.upiId2) {
        listOf(profile.upiId1.trim(), profile.upiId2.trim()).filter { it.isNotEmpty() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.2.dp, GlassAquaBorder),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Scrollable Crisp White Bill Slip Preview
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.2.dp, GlassAquaBorder),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Header Banner
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, GlassAquaBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFFE0F2FE), Color(0xFFECFEFF))
                                            )
                                        )
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    BusinessLogoBadge(logoBytes = profile.logoBytes, size = 46.dp)

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = firmName,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp
                                            ),
                                            color = AquaDeep
                                        )
                                        if (profile.address.isNotBlank()) {
                                            Text(
                                                text = profile.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AquaOcean
                                            )
                                        }
                                        if (profile.phone.isNotBlank()) {
                                            Text(
                                                text = "Ph: ${profile.phone}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AquaOcean
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = stringResource(R.string.bill_slip_title),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = AquaPrimary
                                        )
                                        Text(
                                            text = slip.billNumber,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = AquaDeep
                                        )
                                        Text(
                                            text = slip.billingDateFormatted,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                            }

                            // Customer Section
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = AddressBoxBg,
                                border = BorderStroke(1.dp, AddressBoxBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Sl. No. #${slip.serialNumber}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = AquaDeep
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (slip.isClosed) StatusGreenBg else Color(0xFFE0F2FE)
                                        ) {
                                            Text(
                                                text = if (slip.isClosed) "MONTH CLOSED" else "LIVE ESTIMATE",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (slip.isClosed) StatusGreen else AquaDeep,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = slip.customerName,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = CustomerRed
                                    )
                                    Text(
                                        text = "Address: ${slip.customerAddress.ifBlank { "—" }}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = AddressBlue
                                    )
                                    Text(
                                        text = "Vendor: ${slip.vendorName.ifBlank { "Unassigned" }}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = AquaDeep,
                                        modifier = Modifier.testTag("bill_preview_vendor_text")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Mobile: ${slip.customerMobile.ifBlank { "—" }}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = slip.month.displayTitle(),
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = AquaOcean
                                        )
                                    }
                                }
                            }

                            // Particulars Table
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, GlassAquaBorder)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(AquaDeep)
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "PARTICULARS",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        Text(
                                            text = "AMOUNT",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }

                                    val previousRow = if (slip.previousDue < 0) {
                                        Triple("Advance Credit Carry Forward", "-₹${kotlin.math.abs(slip.previousDue)}", StatusGreen)
                                    } else {
                                        Triple("Previous Due Carry Forward", "₹${slip.previousDue}", if (slip.previousDue > 0) StatusRed else TextPrimary)
                                    }
                                    val balanceRow = when {
                                        slip.balanceDue > 0 -> Triple("Balance Due", "₹${slip.balanceDue}", StatusRed)
                                        slip.balanceDue == 0 -> Triple("Balance Due", "₹0 (Settled)", StatusGreen)
                                        else -> Triple("Advance Credit (Next Month)", "₹${kotlin.math.abs(slip.balanceDue)}", StatusGreen)
                                    }
                                    val rows = listOf(
                                        Triple("Present Days", "${slip.presentDays} days", TextPrimary),
                                        Triple("Absent Days", "${slip.absentDays} days", StatusRed),
                                        Triple("Total Jars Delivered", "${slip.totalJars} jars", AquaPrimary),
                                        Triple("Rate per Jar", "₹${slip.ratePerJar}", TextPrimary),
                                        Triple("Current Month Bill", "₹${slip.currentMonthBill}", AquaDeep),
                                        previousRow,
                                        Triple("Total Payable", "₹${slip.totalPayable}", AquaDeep),
                                        Triple("Amount Paid", "₹${slip.amountPaid}", StatusGreen),
                                        balanceRow
                                    )

                                    rows.forEachIndexed { idx, (lbl, valStr, valColor) ->
                                        val isLast = idx == rows.lastIndex
                                        val rowBg = when {
                                            isLast && slip.balanceDue > 0 -> StatusRedBg
                                            isLast -> StatusGreenBg
                                            idx % 2 == 1 -> Color(0xFFF0F9FF)
                                            else -> Color.White
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(rowBg)
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = lbl,
                                                style = if (idx >= 6) MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                                else MaterialTheme.typography.bodySmall,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = valStr,
                                                style = if (isLast) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                                else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = valColor
                                            )
                                        }
                                        if (!isLast) {
                                            HorizontalDivider(color = GlassAquaBorder.copy(alpha = 0.7f))
                                        }
                                    }
                                }
                            }

                            // Footer: Left Thank you + optional UPI box | Right Dashed STAMP box (with generous vertical padding)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 18.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(SpanStyle(color = TextSecondary)) {
                                                append("Thank you for choosing\n")
                                            }
                                            withStyle(
                                                SpanStyle(
                                                    color = AquaDeep,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 15.sp
                                                )
                                            ) {
                                                append("$firmName!")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodyMedium
                                    )

                                    if (savedUpis.isNotEmpty()) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("bill_preview_upi_box"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFF0F9FF),
                                            border = BorderStroke(1.dp, Color(0xFFBAE6FD))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = "Get payment on this UPI:",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = AquaDeep
                                                )
                                                savedUpis.forEach { upi ->
                                                    Text(
                                                        text = upi,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = Color(0xFF0F172A)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Box(
                                    modifier = Modifier
                                        .size(width = 114.dp, height = 68.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White)
                                        .drawBehind {
                                            drawRoundRect(
                                                color = Color(0xFF64748B),
                                                style = Stroke(
                                                    width = 2.2f,
                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                                ),
                                                cornerRadius = CornerRadius(18f, 18f)
                                            )
                                        }
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (stampBlackBitmap != null) {
                                        Image(
                                            bitmap = stampBlackBitmap.asImageBitmap(),
                                            contentDescription = "Stamp",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.bill_stamp_label),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.5.sp
                                            ),
                                            color = TextMuted
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = Color(0xFFCBD5E1))

                            Text(
                                text = stringResource(R.string.bill_footer_note),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontStyle = FontStyle.Italic
                                ),
                                color = TextMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 3 Modal Action Buttons: Close, green Share, Print / Save as PDF
                HorizontalDivider(color = GlassAquaBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(0.85f)
                            .height(48.dp)
                            .testTag("bill_modal_close_btn"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_close), color = TextSecondary, maxLines = 1)
                    }

                    Button(
                        onClick = {
                            try {
                                BillDocumentHelper.shareBillPngAndMessage(context, slip, profile)
                            } catch (_: Exception) {
                                onNotify("Unable to share bill images.")
                            }
                        },
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("bill_modal_share_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.btn_share), fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = {
                            onAutoSaveOnPdfPrint(slip)
                            try {
                                BillDocumentHelper.printOrSavePdf(context, slip, profile)
                            } catch (_: Exception) {
                                onNotify("Unable to open Print / PDF dialog.")
                            }
                        },
                        modifier = Modifier
                            .weight(1.55f)
                            .height(48.dp)
                            .testTag("bill_modal_pdf_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.btn_print_save_pdf),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            lineHeight = 13.sp,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
