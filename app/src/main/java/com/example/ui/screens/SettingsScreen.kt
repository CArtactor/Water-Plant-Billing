package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import android.Manifest
import android.os.Build
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import com.example.data.model.formatReminderTime
import com.example.util.ExpenseReminderScheduler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.AmanCoolingUiState
import com.example.ui.components.BusinessLogoBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.AquaDeep
import com.example.ui.theme.AquaOcean
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.CustomerRed
import com.example.ui.theme.GlassAquaBorder
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.AppDate
import com.example.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    uiState: AmanCoolingUiState,
    onSaveProfile: (firmName: String, address: String, phone: String, defaultRate: Int) -> Unit,
    onPickCustomLogo: (Uri) -> Unit,
    onResetLogo: () -> Unit,
    onPickDigitalStamp: (Uri) -> Unit,
    onRemoveStamp: () -> Unit,
    onSaveUpiIds: (upiId1: String, upiId2: String) -> Unit,
    onPickUpiQr: (Uri) -> Unit,
    onRemoveUpiQr: () -> Unit,
    onGenerateBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onGenerateMonthCsv: () -> String,
    onSaveExpenseReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onResetAllData: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile = uiState.businessProfile

    var firmName by remember { mutableStateOf(profile.firmName) }
    var plantAddress by remember { mutableStateOf(profile.address) }
    var mobileNumber by remember { mutableStateOf(profile.phone) }
    var defaultRateText by remember { mutableStateOf(profile.defaultRate.toString()) }
    var upiId1 by remember { mutableStateOf(profile.upiId1) }
    var upiId2 by remember { mutableStateOf(profile.upiId2) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showTimePickerDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSaveExpenseReminder(true, profile.expenseReminderHour, profile.expenseReminderMinute)
        } else {
            onSaveExpenseReminder(false, profile.expenseReminderHour, profile.expenseReminderMinute)
            onNotify("Notification permission denied. Daily reminder turned off.")
        }
    }

    LaunchedEffect(
        profile.firmName,
        profile.address,
        profile.phone,
        profile.defaultRate,
        profile.upiId1,
        profile.upiId2
    ) {
        firmName = profile.firmName
        plantAddress = profile.address
        mobileNumber = profile.phone
        defaultRateText = profile.defaultRate.toString()
        upiId1 = profile.upiId1
        upiId2 = profile.upiId2
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickCustomLogo(uri)
    }

    val stampPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickDigitalStamp(uri)
    }

    val upiQrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickUpiQr(uri)
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = onGenerateBackupJson()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open output stream")
                    }.isSuccess
                }
                onNotify(if (ok) "Backup JSON saved." else "Failed to save JSON backup.")
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (text != null) {
                    onRestoreBackupJson(text)
                } else {
                    onNotify("Could not read selected backup file.")
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val csv = onGenerateMonthCsv()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open output stream")
                    }.isSuccess
                }
                onNotify(if (ok) "Month CSV exported." else "Failed to export CSV.")
            }
        }
    }

    val stampBlackPreview = remember(profile.stampBytes) {
        ImageUtils.convertStampToBlackInk(profile.stampBytes)
    }

    val upiQrPreview = remember(profile.upiQrBytes) {
        ImageUtils.decodeBitmap(profile.upiQrBytes)
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Text("Reset All Data?", fontWeight = FontWeight.Bold, color = CustomerRed)
            },
            text = {
                Text("This will permanently erase all customers, daily attendance, payments, and closed bill folders from this device.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllData()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CustomerRed)
                ) {
                    Text("Reset Everything", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showTimePickerDialog) {
        ReminderTimePickerDialog(
            initialHour = profile.expenseReminderHour,
            initialMinute = profile.expenseReminderMinute,
            onDismiss = { showTimePickerDialog = false },
            onConfirm = { h, m ->
                showTimePickerDialog = false
                onSaveExpenseReminder(profile.expenseReminderEnabled, h, m)
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Business Profile Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Business Profile",
                        style = MaterialTheme.typography.titleLarge,
                        color = AquaDeep
                    )
                    Text(
                        text = "Displayed on the app header, PDF bill slips, and shared PNG bills.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AquaOcean
                    )

                    OutlinedTextField(
                        value = firmName,
                        onValueChange = { firmName = it },
                        label = { Text("Firm Name") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_firm_name"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    OutlinedTextField(
                        value = plantAddress,
                        onValueChange = { plantAddress = it },
                        label = { Text("Plant Address") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_plant_address"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = mobileNumber,
                            onValueChange = { mobileNumber = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(15) },
                            label = { Text("Mobile Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("settings_mobile"),
                            shape = RoundedCornerShape(14.dp)
                        )

                        OutlinedTextField(
                            value = defaultRateText,
                            onValueChange = { defaultRateText = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("Default ₹/Jar") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("settings_default_rate"),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    Button(
                        onClick = {
                            onSaveProfile(
                                firmName,
                                plantAddress,
                                mobileNumber,
                                defaultRateText.toIntOrNull()?.coerceAtLeast(1) ?: 25
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_save_profile_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary)
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Business Profile", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Custom Business Logo Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Business Logo",
                        style = MaterialTheme.typography.titleMedium,
                        color = AquaDeep
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BusinessLogoBadge(logoBytes = profile.logoBytes, size = 62.dp)

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    logoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("settings_upload_logo_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary)
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upload Logo", fontWeight = FontWeight.Bold)
                            }

                            if (profile.logoBytes != null) {
                                OutlinedButton(
                                    onClick = onResetLogo,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, GlassAquaBorder)
                                ) {
                                    Text("Reset to Default", color = AquaDeep, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Digital Stamp Card (with crisp black-ink preview)
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Digital Stamp (Black Ink)",
                        style = MaterialTheme.typography.titleMedium,
                        color = AquaDeep
                    )
                    Text(
                        text = "Auto-converted to crisp black ink inside the STAMP box on every PDF and PNG bill.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Dashed Stamp Preview Box
                        Box(
                            modifier = Modifier
                                .size(width = 124.dp, height = 74.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .drawBehind {
                                    drawRoundRect(
                                        color = Color(0xFF475569),
                                        style = Stroke(
                                            width = 2.5f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                        ),
                                        cornerRadius = CornerRadius(20f, 20f)
                                    )
                                }
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (stampBlackPreview != null) {
                                Image(
                                    bitmap = stampBlackPreview.asImageBitmap(),
                                    contentDescription = "Black Ink Stamp Preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = "STAMP",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextMuted
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    stampPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("settings_upload_stamp_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AquaDeep)
                            ) {
                                Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upload Stamp", fontWeight = FontWeight.Bold)
                            }

                            if (profile.stampBytes != null) {
                                OutlinedButton(
                                    onClick = onRemoveStamp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CustomerRed.copy(alpha = 0.5f))
                                ) {
                                    Text("Remove Stamp", color = CustomerRed, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // UPI Payment Details (Bill & QR Share) Card
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_upi_card"),
                cornerRadius = 22.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "UPI Payment Details (Bill & QR Share)",
                        style = MaterialTheme.typography.titleMedium,
                        color = AquaDeep
                    )
                    Text(
                        text = "Shown in the Bill Slip footer and on your branded UPI QR Card when sharing bills.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    OutlinedTextField(
                        value = upiId1,
                        onValueChange = { upiId1 = it },
                        label = { Text("UPI ID 1 (Primary)") },
                        placeholder = { Text("e.g., amancooling@ybl") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_upi_id_1"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    OutlinedTextField(
                        value = upiId2,
                        onValueChange = { upiId2 = it },
                        label = { Text("UPI ID 2 (Secondary / Optional)") },
                        placeholder = { Text("e.g., 9876543210@paytm") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_upi_id_2"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Button(
                        onClick = { onSaveUpiIds(upiId1, upiId2) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_save_upi_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary)
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save UPI IDs", fontWeight = FontWeight.Bold)
                    }

                    // Centered Live UPI QR Preview Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(170.dp)
                                .testTag("settings_upi_qr_preview"),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.5.dp, GlassAquaBorder),
                            shadowElevation = 2.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (upiQrPreview != null) {
                                    Image(
                                        bitmap = upiQrPreview.asImageBitmap(),
                                        contentDescription = "UPI QR Code Preview",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.QrCode2,
                                            contentDescription = "No UPI QR Uploaded",
                                            tint = AquaOcean.copy(alpha = 0.55f),
                                            modifier = Modifier.size(46.dp)
                                        )
                                        Text(
                                            text = "No UPI QR",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                upiQrPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("settings_upload_upi_qr_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AquaDeep)
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload UPI QR Image", fontWeight = FontWeight.Bold)
                        }

                        if (profile.upiQrBytes != null) {
                            OutlinedButton(
                                onClick = onRemoveUpiQr,
                                modifier = Modifier
                                    .height(46.dp)
                                    .testTag("settings_remove_upi_qr_btn"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CustomerRed.copy(alpha = 0.5f))
                            ) {
                                Text("Remove", color = CustomerRed, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Daily Expense Reminder Card
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_expense_reminder_card"),
                cornerRadius = 22.dp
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
                            Box(modifier = Modifier.padding(8.dp)) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = "Daily Expense Reminder",
                                    tint = AquaDeep,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Expense Reminder",
                                style = MaterialTheme.typography.titleMedium,
                                color = AquaDeep
                            )
                            Text(
                                text = "Offline daily check — skips automatically if today's expense or \"No Expense Today\" is logged.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (profile.expenseReminderEnabled) "Reminder ON" else "Reminder OFF",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (profile.expenseReminderEnabled) StatusGreen else TextMuted
                            )
                            Text(
                                text = "Scheduled daily at ${formatReminderTime(profile.expenseReminderHour, profile.expenseReminderMinute)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AquaOcean
                            )
                        }
                        Switch(
                            checked = profile.expenseReminderEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ExpenseReminderScheduler.canPostNotifications(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSaveExpenseReminder(
                                        wantEnable,
                                        profile.expenseReminderHour,
                                        profile.expenseReminderMinute
                                    )
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AquaPrimary
                            ),
                            modifier = Modifier.testTag("settings_reminder_switch")
                        )
                    }

                    OutlinedButton(
                        onClick = { showTimePickerDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_reminder_time_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, AquaPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = AquaDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Change Reminder Time (${formatReminderTime(profile.expenseReminderHour, profile.expenseReminderMinute)})",
                            color = AquaDeep,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Offline Backup & Export Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Offline Backup & Export",
                        style = MaterialTheme.typography.titleMedium,
                        color = AquaDeep
                    )
                    Text(
                        text = "All data lives locally in SQLite on this device. Export JSON backups or monthly CSV sheets anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Button(
                        onClick = {
                            val fileName = "aman_cooling_backup_${AppDate.today().toKey()}.json"
                            exportJsonLauncher.launch(fileName)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_export_json_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download Backup (JSON)", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            restoreJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_restore_json_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, AquaPrimary)
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, tint = AquaDeep, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Restore Backup (JSON)", color = AquaDeep, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val fileName = "aman_cooling_${uiState.selectedBillingMonth.toKey()}.csv"
                            exportCsvLauncher.launch(fileName)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_export_csv_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, StatusGreen)
                    ) {
                        Icon(Icons.Filled.TableChart, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Export ${uiState.selectedBillingMonth.folderTitle()} CSV",
                            color = StatusGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = StatusRedBg.copy(alpha = 0.65f)
                    ) {
                        TextButton(
                            onClick = { showResetDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_reset_data_btn")
                        ) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = CustomerRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reset All Local Data", color = CustomerRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Set Daily Reminder Time",
                fontWeight = FontWeight.Bold,
                color = AquaDeep
            )
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = state)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(state.hour, state.minute) },
                colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary),
                modifier = Modifier.testTag("confirm_reminder_time_btn")
            ) {
                Text("Save Time", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
