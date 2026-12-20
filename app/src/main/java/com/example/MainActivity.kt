package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AmanCoolingViewModel
import com.example.ui.AppTab
import com.example.ui.components.AmanCoolingHeader
import com.example.ui.components.AquaAmbientBackground
import com.example.ui.components.FloatingGlassBottomDock
import com.example.ui.screens.AddEditCustomerDialog
import com.example.ui.screens.BillSlipModal
import com.example.ui.screens.BillsScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.MonthCalendarGridDialog
import com.example.ui.screens.PayBillDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.VendorsScreen
import com.example.ui.theme.AmanCoolingTheme

import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import com.example.data.model.buildExpenseGateMessage
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.StatusRed
import com.example.util.ExpenseReminderScheduler

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.ui.screens.SplashVideoScreen

class MainActivity : ComponentActivity() {
    private var openExpensesTrigger by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(ExpenseReminderScheduler.EXTRA_OPEN_EXPENSES, false) == true) {
            openExpensesTrigger += 1
        }
        enableEdgeToEdge()
        setContent {
            AmanCoolingTheme {
                var showSplash by rememberSaveable { mutableStateOf(true) }
                val view = LocalView.current
                if (!view.isInEditMode) {
                    SideEffect {
                        val window = (view.context as? Activity)?.window ?: return@SideEffect
                        val controller = WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = !showSplash
                        controller.isAppearanceLightNavigationBars = !showSplash
                    }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    AmanCoolingApp(openExpensesTrigger = openExpensesTrigger)
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = EnterTransition.None,
                        exit = fadeOut(animationSpec = tween(durationMillis = 450))
                    ) {
                        SplashVideoScreen(
                            onSplashFinished = { showSplash = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(ExpenseReminderScheduler.EXTRA_OPEN_EXPENSES, false)) {
            openExpensesTrigger += 1
        }
    }
}

@Composable
fun AmanCoolingApp(
    openExpensesTrigger: Int = 0,
    viewModel: AmanCoolingViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showCustomerModal by viewModel.showCustomerModal.collectAsStateWithLifecycle()
    val editingCustomer by viewModel.editingCustomer.collectAsStateWithLifecycle()
    val calendarModalCustomer by viewModel.calendarModalCustomer.collectAsStateWithLifecycle()
    val calendarModalMonth by viewModel.calendarModalMonth.collectAsStateWithLifecycle()
    val payModalBill by viewModel.payModalBill.collectAsStateWithLifecycle()
    val billSlipModalData by viewModel.billSlipModalData.collectAsStateWithLifecycle()
    val selectedVendorDetailName by viewModel.selectedVendorDetailName.collectAsStateWithLifecycle()
    val expenseGateAlert by viewModel.expenseGateAlert.collectAsStateWithLifecycle()

    LaunchedEffect(openExpensesTrigger) {
        if (openExpensesTrigger > 0) {
            viewModel.openExpensesFromNotification()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = uiState.selectedTab != AppTab.TODAY && selectedVendorDetailName == null) {
        viewModel.selectTab(AppTab.TODAY)
    }

    AquaAmbientBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    AmanCoolingHeader(
                        firmName = uiState.businessProfile.firmName,
                        logoBytes = uiState.businessProfile.logoBytes,
                        isOnline = uiState.isOnline
                    )
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = 86.dp)
                    )
                }
            ) { innerPadding ->
                Crossfade(
                    targetState = uiState.selectedTab,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    label = "TabCrossfade"
                ) { tab ->
                    when (tab) {
                        AppTab.TODAY -> TodayScreen(
                            uiState = uiState,
                            onShiftDate = viewModel::shiftDate,
                            onSelectDate = viewModel::selectDate,
                            onJumpToToday = viewModel::jumpToToday,
                            onModeChange = viewModel::setTodayMode,
                            onDraftJarDelta = viewModel::updateQuickDraftJars,
                            onDraftCollectionChange = viewModel::updateQuickDraftCollectionText,
                            onDraftPaymentModeChange = viewModel::setQuickDraftPaymentMode,
                            onSaveQuickAndAdvance = viewModel::saveQuickAttendanceAndAdvance,
                            onQuickPrev = viewModel::moveQuickCardPrev,
                            onQuickNext = viewModel::moveQuickCardNext,
                            onToggleAllDoneSerialGrid = viewModel::toggleAllDoneSerialGrid,
                            onSelectCustomerFromAllDoneGrid = viewModel::openQuickEditFromAllDone,
                            onExitQuickEditToAllDone = viewModel::exitQuickEditToAllDone,
                            onAddFirstCustomer = {
                                viewModel.selectTab(AppTab.CUSTOMERS)
                                viewModel.openAddCustomerModal()
                            }
                        )

                        AppTab.CUSTOMERS -> CustomersScreen(
                            uiState = uiState,
                            onSearchChange = viewModel::updateCustomerSearch,
                            onAddCustomerClick = viewModel::openAddCustomerModal,
                            onEditCustomerClick = viewModel::openEditCustomerModal,
                            onDeleteCustomerConfirm = viewModel::deleteCustomer,
                            onOpenMonthGrid = { customer ->
                                viewModel.openCalendarGrid(customer, uiState.selectedDate.toMonth())
                            }
                        )

                        AppTab.VENDORS -> VendorsScreen(
                            uiState = uiState,
                            selectedVendorDetailName = selectedVendorDetailName,
                            onShiftDate = viewModel::shiftDate,
                            onSelectDate = viewModel::selectDate,
                            onJumpToToday = viewModel::jumpToToday,
                            onOpenVendorDetail = viewModel::openVendorDetail,
                            onCloseVendorDetail = viewModel::closeVendorDetail,
                            onNotify = viewModel::notifyMessage
                        )

                        AppTab.BILLS -> BillsScreen(
                            uiState = uiState,
                            onShiftMonth = viewModel::shiftBillingMonth,
                            onJumpCurrentMonth = viewModel::jumpBillingToCurrentMonth,
                            onSelectSection = viewModel::selectBillsSection,
                            onCloseMonth = viewModel::closeMonth,
                            onReopenMonth = viewModel::reopenMonth,
                            onCloseAllMonths = viewModel::closeMonthForAll,
                            onOpenPayModal = viewModel::openPayModal,
                            onOpenDaysGrid = { customer, month ->
                                viewModel.openCalendarGrid(customer, month)
                            },
                            onOpenPdfBill = viewModel::openBillSlipFromLive,
                            onOpenSavedSnapshotPdf = viewModel::openBillSlipFromSnapshot,
                            onSaveExpenseEntry = viewModel::saveExpenseEntry,
                            onDeleteExpenseEntry = viewModel::deleteExpenseEntry,
                            onCopyLastMonthFixedExpenses = viewModel::copyLastMonthFixedExpenses,
                            onToggleNoExpenseToday = viewModel::toggleNoExpenseToday,
                            onCheckExpenseGateOrBlock = viewModel::checkExpenseGateOrBlock,
                            onNotify = viewModel::notifyMessage
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onSaveProfile = viewModel::saveBusinessProfile,
                            onPickCustomLogo = viewModel::setCustomLogo,
                            onResetLogo = viewModel::resetLogoToDefault,
                            onPickDigitalStamp = viewModel::setDigitalStamp,
                            onRemoveStamp = viewModel::removeDigitalStamp,
                            onSaveUpiIds = viewModel::saveUpiIds,
                            onPickUpiQr = viewModel::setUpiQrImage,
                            onRemoveUpiQr = viewModel::removeUpiQrImage,
                            onGenerateBackupJson = viewModel::exportBackupJson,
                            onRestoreBackupJson = viewModel::restoreBackupJson,
                            onGenerateMonthCsv = viewModel::generateCurrentMonthCsv,
                            onSaveExpenseReminder = viewModel::saveExpenseReminderSettings,
                            onResetAllData = viewModel::resetAllData,
                            onNotify = viewModel::notifyMessage
                        )
                    }
                }
            }

            FloatingGlassBottomDock(
                selectedTab = uiState.selectedTab,
                onSelectTab = viewModel::selectTab,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showCustomerModal) {
        AddEditCustomerDialog(
            editingCustomer = editingCustomer,
            defaultRate = uiState.businessProfile.defaultRate,
            existingVendors = uiState.existingVendors,
            onNotify = viewModel::notifyMessage,
            onDismiss = viewModel::dismissCustomerModal,
            onSave = viewModel::saveCustomer
        )
    }

    calendarModalCustomer?.let { cust ->
        // Keep customer reference fresh from uiState
        val liveCustomer = uiState.customers.firstOrNull { it.id == cust.id } ?: cust
        MonthCalendarGridDialog(
            customer = liveCustomer,
            month = calendarModalMonth,
            allAttendance = uiState.allAttendance,
            onShiftMonth = viewModel::shiftCalendarGridMonth,
            onSetAttendance = { date, jars ->
                viewModel.setCustomerAttendance(date, liveCustomer.id, jars)
            },
            onClearAttendance = { date ->
                viewModel.clearCustomerAttendance(date, liveCustomer.id)
            },
            onDismiss = viewModel::dismissCalendarGrid
        )
    }

    payModalBill?.let { bill ->
        val liveBill = uiState.monthlyBills.firstOrNull {
            it.customer.id == bill.customer.id && it.month == bill.month
        } ?: bill
        PayBillDialog(
            bill = liveBill,
            onDismiss = viewModel::dismissPayModal,
            onSavePayment = { amt -> viewModel.savePayment(liveBill, amt) },
            onMarkFullPaid = { viewModel.markFullPaid(liveBill) }
        )
    }

    billSlipModalData?.let { slip ->
        BillSlipModal(
            slip = slip,
            profile = uiState.businessProfile,
            onAutoSaveOnPdfPrint = viewModel::autoSaveSnapshotOnPdfPrint,
            onNotify = viewModel::notifyMessage,
            onDismiss = viewModel::dismissBillSlip
        )
    }

    expenseGateAlert?.let { (month, missing) ->
        AlertDialog(
            onDismissRequest = viewModel::dismissExpenseGateAlert,
            icon = {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = "Missing Expenses",
                    tint = StatusRed
                )
            },
            title = {
                Text(
                    text = "Expenses Required First",
                    fontWeight = FontWeight.Bold,
                    color = StatusRed
                )
            },
            text = {
                Text(text = buildExpenseGateMessage(month, missing))
            },
            confirmButton = {
                Button(
                    onClick = viewModel::goToExpensesFromGate,
                    colors = ButtonDefaults.buttonColors(containerColor = AquaPrimary)
                ) {
                    Text("Go to Expenses", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissExpenseGateAlert) {
                    Text("Close")
                }
            }
        )
    }
}
