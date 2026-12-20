package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.AttendanceEntity
import com.example.data.local.CustomerEntity
import com.example.ui.theme.AquaDeep
import com.example.ui.theme.AquaOcean
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CustomerRed
import com.example.ui.theme.GlassAquaBorder
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusGreenBorder
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.StatusRedBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.AppDate
import com.example.util.AppMonth

@Composable
fun MonthCalendarGridDialog(
    customer: CustomerEntity,
    month: AppMonth,
    allAttendance: List<AttendanceEntity>,
    onShiftMonth: (Int) -> Unit,
    onSetAttendance: (AppDate, Int) -> Unit,
    onClearAttendance: (AppDate) -> Unit,
    onDismiss: () -> Unit
) {
    val daysCount = month.daysInMonth()
    val leadingBlanks = month.firstDayOfWeekOffset()
    var selectedDay by remember(month) {
        val today = AppDate.today()
        val initial = if (today.toMonth() == month) today.day else 1
        mutableIntStateOf(initial.coerceIn(1, daysCount))
    }

    val monthKey = month.toKey()
    val dayAttendanceMap = remember(allAttendance, customer.id, monthKey) {
        allAttendance
            .asSequence()
            .filter { it.customerId == customer.id && it.dateKey.startsWith("$monthKey-") }
            .mapNotNull { entry ->
                val day = entry.dateKey.takeLast(2).toIntOrNull() ?: return@mapNotNull null
                day to entry.jars
            }
            .toMap()
    }

    val presentDays = dayAttendanceMap.values.count { it > 0 }
    val absentDays = dayAttendanceMap.values.count { it == 0 }
    val totalJars = dayAttendanceMap.values.sum()
    val estBill = totalJars * customer.ratePerJar

    val selectedDate = month.atDay(selectedDay)
    val selectedDayJars = dayAttendanceMap[selectedDay]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(1.2.dp, GlassAquaBorder),
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sl. #${customer.serialNumber} • ${customer.name}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = CustomerRed,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap any day to edit jar delivery",
                            style = MaterialTheme.typography.bodySmall,
                            color = AquaOcean
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close Calendar",
                            tint = AquaDeep
                        )
                    }
                }

                // Month Navigator
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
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
                        IconButton(onClick = { onShiftMonth(-1) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous Month",
                                tint = AquaDeep
                            )
                        }
                        Text(
                            text = "${month.displayTitle()} ($daysCount days)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = AquaDeep
                        )
                        IconButton(onClick = { onShiftMonth(1) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next Month",
                                tint = AquaDeep
                            )
                        }
                    }
                }

                // Weekday headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                        Text(
                            text = d,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextMuted
                        )
                    }
                }

                // 7-Column Calendar Grid
                val totalCells = leadingBlanks + daysCount
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(totalCells) { cellIndex ->
                        if (cellIndex < leadingBlanks) {
                            Spacer(modifier = Modifier.height(42.dp))
                        } else {
                            val day = cellIndex - leadingBlanks + 1
                            val jars = dayAttendanceMap[day]
                            val isSelected = day == selectedDay
                            val bg = when {
                                jars == null -> Color(0xFFF8FAFC)
                                jars == 0 -> StatusRedBg
                                else -> StatusGreenBg
                            }
                            val border = when {
                                isSelected -> AquaPrimary
                                jars == null -> GlassAquaBorder
                                jars == 0 -> StatusRedBorder
                                else -> StatusGreenBorder
                            }
                            val fg = when {
                                jars == null -> TextSecondary
                                jars == 0 -> StatusRed
                                else -> StatusGreen
                            }

                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedDay = day }
                                    .testTag("cal_day_$day"),
                                shape = RoundedCornerShape(10.dp),
                                color = bg,
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, border)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = day.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        color = AquaDeep
                                    )
                                    Text(
                                        text = when {
                                            jars == null -> "—"
                                            jars == 0 -> "Abs"
                                            else -> "${jars}J"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        ),
                                        color = fg
                                    )
                                }
                            }
                        }
                    }
                }

                // Selected Day Editor Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF0F9FF),
                    border = BorderStroke(1.dp, GlassAquaBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedDate.ddMmmYyyy()} (${selectedDate.weekdayShort()})",
                                style = MaterialTheme.typography.labelLarge,
                                color = AquaDeep
                            )
                            Text(
                                text = when {
                                    selectedDayJars == null -> "Not Filled"
                                    selectedDayJars == 0 -> "Absent (0)"
                                    else -> "$selectedDayJars Jar${if (selectedDayJars > 1) "s" else ""}"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    selectedDayJars == null -> TextMuted
                                    selectedDayJars == 0 -> StatusRed
                                    else -> StatusGreen
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(0 to "Absent", 1 to "1J", 2 to "2J", 3 to "3J").forEach { (qty, lbl) ->
                                val selected = selectedDayJars == qty
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSetAttendance(selectedDate, qty) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) {
                                        if (qty == 0) StatusRed else StatusGreen
                                    } else {
                                        if (qty == 0) StatusRedBg else StatusGreenBg
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) Color.White else if (qty == 0) StatusRed else StatusGreen
                                        )
                                    }
                                }
                            }

                            // Stepper - / +
                            val cur = selectedDayJars ?: 0
                            Surface(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSetAttendance(selectedDate, (cur - 1).coerceAtLeast(0)) },
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, GlassAquaBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease", tint = AquaDeep, modifier = Modifier.size(16.dp))
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSetAttendance(selectedDate, (cur + 1).coerceAtMost(99)) },
                                shape = RoundedCornerShape(10.dp),
                                color = AquaPrimary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        if (selectedDayJars != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { onClearAttendance(selectedDate) }) {
                                    Text("Clear Entry for Day $selectedDay", color = TextMuted)
                                }
                            }
                        }
                    }
                }

                // Footer summary + Done
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Present: $presentDays • Absent: $absentDays • Jars: $totalJars (₹$estBill)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = AquaDeep,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary)
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
