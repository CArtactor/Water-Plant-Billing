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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.CustomerEntity
import com.example.data.model.normalizeVendorName
import com.example.data.model.validateCustomerInput
import com.example.ui.AmanCoolingUiState
import com.example.ui.components.CustomerAddressMobileBox
import com.example.ui.components.GlassCard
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

@Composable
fun CustomersScreen(
    uiState: AmanCoolingUiState,
    onSearchChange: (String) -> Unit,
    onAddCustomerClick: () -> Unit,
    onEditCustomerClick: (CustomerEntity) -> Unit,
    onDeleteCustomerConfirm: (CustomerEntity) -> Unit,
    onOpenMonthGrid: (CustomerEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteCustomer by remember { mutableStateOf<CustomerEntity?>(null) }

    val billsByCustomerId = remember(uiState.monthlyBills) {
        uiState.monthlyBills.associateBy { it.customer.id }
    }

    if (pendingDeleteCustomer != null) {
        val target = pendingDeleteCustomer!!
        AlertDialog(
            onDismissRequest = { pendingDeleteCustomer = null },
            title = {
                Text(
                    text = "Delete Customer?",
                    fontWeight = FontWeight.Bold,
                    color = AquaDeep
                )
            },
            text = {
                Text(
                    text = "Delete ${target.name} (#${target.serialNumber}) and all their attendance and billing records? Remaining customers will be re-numbered sequentially."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomerConfirm(target)
                        pendingDeleteCustomer = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CustomerRed)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCustomer = null }) {
                    Text("Cancel")
                }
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
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Customer Book",
                                style = MaterialTheme.typography.titleLarge,
                                color = AquaDeep
                            )
                            Text(
                                text = "${uiState.customers.size} Customer${if (uiState.customers.size == 1) "" else "s"} • Status for ${uiState.selectedDate.ddMmm()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AquaOcean
                            )
                        }

                        Button(
                            onClick = onAddCustomerClick,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_customer_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonAdd,
                                contentDescription = "Add Customer",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Add",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedTextField(
                        value = uiState.customerSearchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_search_input"),
                        placeholder = {
                            Text("Search name, address, mobile, vendor, or Sl. No.")
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search",
                                tint = AquaOcean
                            )
                        },
                        trailingIcon = {
                            if (uiState.customerSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear Search",
                                        tint = TextMuted
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AquaPrimary,
                            unfocusedBorderColor = GlassAquaBorder,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White.copy(alpha = 0.85f)
                        )
                    )
                }
            }
        }

        if (uiState.filteredCustomers.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (uiState.customers.isEmpty()) "No Customers Yet" else "No Matching Customers",
                            style = MaterialTheme.typography.titleMedium,
                            color = AquaDeep
                        )
                        Text(
                            text = if (uiState.customers.isEmpty()) {
                                "Tap Add above to create your first water jar customer."
                            } else {
                                "Try searching with another name, address, mobile, vendor, or serial number."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.filteredCustomers,
                key = { it.id }
            ) { customer ->
                val dateEntry = uiState.selectedDateAttendance[customer.id]
                val selectedDatePrefix = uiState.selectedDate.ddMmm()
                val deliveryStatusLabel = when {
                    dateEntry == null -> "$selectedDatePrefix: Not Filled"
                    dateEntry.jars == 0 -> "$selectedDatePrefix: Absent"
                    else -> "$selectedDatePrefix: ${dateEntry.jars} Jar${if (dateEntry.jars > 1) "s" else ""}"
                }
                val deliveryStatusColor = when {
                    dateEntry == null -> TextMuted
                    dateEntry.jars == 0 -> StatusRed
                    else -> StatusGreen
                }
                val deliveryStatusBg = when {
                    dateEntry == null -> Color(0xFFF1F5F9)
                    dateEntry.jars == 0 -> StatusRedBg
                    else -> StatusGreenBg
                }
                val deliveryStatusBorder = when {
                    dateEntry == null -> GlassAquaBorder
                    dateEntry.jars == 0 -> StatusRedBorder
                    else -> StatusGreenBorder
                }

                val pendingDue = billsByCustomerId[customer.id]?.balanceDue ?: customer.openingDue

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_card_${customer.serialNumber}"),
                    cornerRadius = 22.dp,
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
                                    color = Color(0xFFE0F2FE),
                                    border = BorderStroke(1.dp, GlassAquaBorder)
                                ) {
                                    Text(
                                        text = "Sl. #${customer.serialNumber}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = AquaDeep,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = customer.name,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = CustomerRed,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Vendor Name badge
                        val displayVendor = normalizeVendorName(customer.vendorName).ifEmpty { "Unassigned" }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFE0F2FE),
                            border = BorderStroke(1.dp, AquaPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.testTag("customer_vendor_badge_${customer.serialNumber}")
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

                        // Delivery status for selected date + Pending Due pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = deliveryStatusBg,
                                border = BorderStroke(1.dp, deliveryStatusBorder)
                            ) {
                                Text(
                                    text = deliveryStatusLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = deliveryStatusColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (pendingDue > 0) StatusRedBg else StatusGreenBg,
                                border = BorderStroke(1.dp, if (pendingDue > 0) StatusRedBorder else StatusGreenBorder)
                            ) {
                                Text(
                                    text = when {
                                        pendingDue > 0 -> "Due: ₹$pendingDue"
                                        pendingDue < 0 -> "Advance: ₹${kotlin.math.abs(pendingDue)}"
                                        else -> "Due: ₹0"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (pendingDue > 0) StatusRed else StatusGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        CustomerAddressMobileBox(
                            address = customer.address,
                            mobile = customer.mobile,
                            trailingContent = {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, AquaPrimary.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "₹${customer.ratePerJar}/jar",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = AquaDeep,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        )

                        // Action row: Month Grid, Edit, Delete
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onOpenMonthGrid(customer) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("customer_month_grid_${customer.serialNumber}"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, AquaPrimary),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = "Month Grid",
                                    tint = AquaDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Month Grid",
                                    color = AquaDeep,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            IconButton(
                                onClick = { onEditCustomerClick(customer) },
                                modifier = Modifier.testTag("customer_edit_${customer.serialNumber}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color(0xFFE0F2FE), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit ${customer.name}",
                                        tint = AquaDeep,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { pendingDeleteCustomer = customer },
                                modifier = Modifier.testTag("customer_delete_${customer.serialNumber}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(StatusRedBg, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete ${customer.name}",
                                        tint = StatusRed,
                                        modifier = Modifier.size(20.dp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCustomerDialog(
    editingCustomer: CustomerEntity?,
    defaultRate: Int,
    existingVendors: List<String>,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (name: String, address: String, mobile: String, vendorName: String, rate: Int, openingDue: Int) -> Unit
) {
    val initialVendor = remember(editingCustomer) {
        normalizeVendorName(editingCustomer?.vendorName ?: "")
    }
    val initialVendorInList = remember(initialVendor, existingVendors) {
        initialVendor.isNotEmpty() && existingVendors.any { it.equals(initialVendor, ignoreCase = true) }
    }

    var name by remember(editingCustomer) { mutableStateOf(editingCustomer?.name ?: "") }
    var address by remember(editingCustomer) { mutableStateOf(editingCustomer?.address ?: "") }
    var mobile by remember(editingCustomer) { mutableStateOf(editingCustomer?.mobile ?: "") }
    var selectedVendor by remember(editingCustomer) {
        mutableStateOf(if (initialVendorInList) {
            existingVendors.first { it.equals(initialVendor, ignoreCase = true) }
        } else {
            initialVendor
        })
    }
    var isAddingNewVendor by remember(editingCustomer) {
        mutableStateOf(false)
    }
    var newVendorText by remember(editingCustomer) { mutableStateOf("") }
    var vendorMenuExpanded by remember { mutableStateOf(false) }

    var rateText by remember(editingCustomer) {
        mutableStateOf((editingCustomer?.ratePerJar ?: defaultRate).toString())
    }
    var openingDueText by remember(editingCustomer) {
        mutableStateOf((editingCustomer?.openingDue ?: 0).toString())
    }

    var nameError by remember { mutableStateOf<String?>(null) }
    var addressError by remember { mutableStateOf<String?>(null) }
    var mobileError by remember { mutableStateOf<String?>(null) }
    var vendorError by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AquaPrimary,
        unfocusedBorderColor = GlassAquaBorder,
        errorBorderColor = CustomerRed,
        errorLabelColor = CustomerRed,
        errorSupportingTextColor = CustomerRed,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(1.2.dp, GlassAquaBorder),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (editingCustomer == null) "Add New Customer" else "Edit Customer #${editingCustomer.serialNumber}",
                    style = MaterialTheme.typography.titleLarge,
                    color = AquaDeep
                )

                Text(
                    text = "Fields marked with * are mandatory.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (it.isNotBlank()) nameError = null
                    },
                    label = { Text("Customer Name *") },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg ->
                        { Text(msg, color = CustomerRed, fontWeight = FontWeight.SemiBold) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_customer_name"),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = {
                        address = it
                        if (it.isNotBlank()) addressError = null
                    },
                    label = { Text("Address / Shop / House No. *") },
                    isError = addressError != null,
                    supportingText = addressError?.let { msg ->
                        { Text(msg, color = CustomerRed, fontWeight = FontWeight.SemiBold) }
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    maxLines = 2,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_customer_address"),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = mobile,
                    onValueChange = {
                        mobile = it.take(20)
                        mobileError = null
                    },
                    label = { Text("Mobile Number (10 digits) *") },
                    placeholder = { Text("e.g., 9876543210") },
                    isError = mobileError != null,
                    supportingText = mobileError?.let { msg ->
                        { Text(msg, color = CustomerRed, fontWeight = FontWeight.SemiBold) }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_customer_mobile"),
                    shape = RoundedCornerShape(14.dp)
                )

                // Vendor Name Dropdown + "+ Add New Vendor" option
                ExposedDropdownMenuBox(
                    expanded = vendorMenuExpanded,
                    onExpandedChange = { vendorMenuExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val dropdownDisplayText = when {
                        isAddingNewVendor -> "+ Add New Vendor"
                        selectedVendor.isNotBlank() -> selectedVendor
                        else -> ""
                    }
                    OutlinedTextField(
                        value = dropdownDisplayText,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Vendor Name *") },
                        placeholder = { Text("Select or add vendor") },
                        isError = vendorError != null && !isAddingNewVendor,
                        supportingText = if (vendorError != null && !isAddingNewVendor) {
                            { Text(vendorError!!, color = CustomerRed, fontWeight = FontWeight.SemiBold) }
                        } else null,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = vendorMenuExpanded)
                        },
                        colors = fieldColors,
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("dialog_vendor_dropdown"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    ExposedDropdownMenu(
                        expanded = vendorMenuExpanded,
                        onDismissRequest = { vendorMenuExpanded = false },
                        containerColor = Color.White
                    ) {
                        existingVendors.forEach { vendor ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = vendor,
                                        fontWeight = if (vendor == selectedVendor && !isAddingNewVendor) {
                                            FontWeight.ExtraBold
                                        } else {
                                            FontWeight.Medium
                                        },
                                        color = AquaDeep
                                    )
                                },
                                onClick = {
                                    selectedVendor = vendor
                                    isAddingNewVendor = false
                                    newVendorText = ""
                                    vendorError = null
                                    vendorMenuExpanded = false
                                },
                                modifier = Modifier.testTag("vendor_option_${vendor.lowercase().replace(" ", "_")}")
                            )
                        }
                        if (existingVendors.isNotEmpty()) {
                            HorizontalDivider(color = GlassAquaBorder.copy(alpha = 0.7f))
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "+ Add New Vendor",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AquaPrimary
                                )
                            },
                            onClick = {
                                isAddingNewVendor = true
                                vendorError = null
                                vendorMenuExpanded = false
                            },
                            modifier = Modifier.testTag("vendor_option_add_new")
                        )
                    }
                }

                if (isAddingNewVendor) {
                    OutlinedTextField(
                        value = newVendorText,
                        onValueChange = {
                            newVendorText = it
                            if (normalizeVendorName(it).isNotEmpty()) vendorError = null
                        },
                        label = { Text("New Vendor Name *") },
                        placeholder = { Text("e.g., Rahul, Suresh") },
                        isError = vendorError != null,
                        supportingText = vendorError?.let { msg ->
                            { Text(msg, color = CustomerRed, fontWeight = FontWeight.SemiBold) }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_new_vendor_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Rate ₹/Jar") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_customer_rate"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = openingDueText,
                        onValueChange = { openingDueText = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("Prev Due ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_customer_due"),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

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
                            val effectiveVendor = if (isAddingNewVendor) {
                                normalizeVendorName(newVendorText)
                            } else {
                                normalizeVendorName(selectedVendor)
                            }
                            val validation = validateCustomerInput(
                                name = name,
                                address = address,
                                mobile = mobile,
                                vendorName = effectiveVendor
                            )
                            nameError = validation.nameError
                            addressError = validation.addressError
                            mobileError = validation.mobileError
                            vendorError = validation.vendorError

                            if (!validation.isValid) {
                                onNotify(validation.firstErrorMessage ?: "Please fill all required fields.")
                            } else {
                                val canonicalVendor = existingVendors
                                    .firstOrNull { it.equals(effectiveVendor, ignoreCase = true) }
                                    ?: effectiveVendor
                                onSave(
                                    name.trim(),
                                    address.trim(),
                                    mobile.trim(),
                                    canonicalVendor,
                                    rateText.toIntOrNull()?.coerceAtLeast(1) ?: defaultRate,
                                    openingDueText.toIntOrNull()?.coerceAtLeast(0) ?: 0
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dialog_customer_save_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
