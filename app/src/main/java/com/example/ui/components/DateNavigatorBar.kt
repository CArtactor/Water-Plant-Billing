package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AquaDeep
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.StatusRedSoft
import com.example.util.AppDate
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

@Composable
fun DateNavigatorBar(
    selectedDate: AppDate,
    todayDeviceDate: AppDate,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenCalendarPicker: () -> Unit,
    onJumpToToday: () -> Unit,
    tagPrefix: String = "date"
) {
    val isToday = selectedDate == todayDeviceDate
    val isPast = selectedDate < todayDeviceDate

    val containerColor = when {
        isToday -> StatusGreenSoft.copy(alpha = 0.94f)
        isPast -> StatusRedSoft.copy(alpha = 0.94f)
        else -> Color.White.copy(alpha = 0.88f)
    }
    val borderColor = when {
        isToday -> StatusGreen
        isPast -> StatusRed
        else -> AquaPrimary
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = BorderStroke(1.6.dp, borderColor),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onPrevDay,
                    modifier = Modifier.testTag("${tagPrefix}_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous Day",
                        tint = if (isPast) StatusRed else AquaDeep,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenCalendarPicker() }
                        .padding(vertical = 4.dp, horizontal = 6.dp)
                        .testTag("${tagPrefix}_picker_trigger"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = "Pick Date",
                            tint = when {
                                isToday -> StatusGreen
                                isPast -> StatusRed
                                else -> AquaPrimary
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = selectedDate.ddMmmYyyy(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            ),
                            color = AquaDeep,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    when {
                        isToday -> {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = StatusGreenBg,
                                border = BorderStroke(1.dp, StatusGreen)
                            ) {
                                Text(
                                    text = "Today • ${selectedDate.weekdayFull()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = StatusGreen,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }

                        isPast -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Previous Date",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = StatusRed
                                )
                                Text(
                                    text = "  —  ",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = StatusRed
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = StatusRedBg,
                                    border = BorderStroke(1.2.dp, StatusRed)
                                ) {
                                    Text(
                                        text = selectedDate.weekdayFull(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = StatusRed,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        else -> {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFE0F2FE),
                                border = BorderStroke(1.dp, AquaPrimary)
                            ) {
                                Text(
                                    text = "Upcoming • ${selectedDate.weekdayFull()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AquaPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onNextDay,
                    modifier = Modifier.testTag("${tagPrefix}_next_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next Day",
                        tint = if (isPast) StatusRed else AquaDeep,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            if (!isToday) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onJumpToToday() }
                            .testTag("${tagPrefix}_jump_today_button"),
                        shape = RoundedCornerShape(50),
                        color = StatusGreen,
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = "Jump to Today (${todayDeviceDate.ddMmm()})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    initialDate: AppDate,
    onSelectDate: (AppDate) -> Unit,
    onDismiss: () -> Unit
) {
    val utcCal = remember(initialDate) {
        GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(initialDate.year, initialDate.month - 1, initialDate.day)
        }
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = utcCal.timeInMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = millis
                        }
                        onSelectDate(
                            AppDate(
                                year = cal.get(Calendar.YEAR),
                                month = cal.get(Calendar.MONTH) + 1,
                                day = cal.get(Calendar.DAY_OF_MONTH)
                            )
                        )
                    }
                    onDismiss()
                }
            ) {
                Text("Select", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}
