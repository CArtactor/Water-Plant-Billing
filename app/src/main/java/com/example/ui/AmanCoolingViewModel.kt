package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AmanCoolingDatabase
import com.example.data.local.AttendanceEntity
import com.example.data.local.BusinessProfileEntity
import com.example.data.local.ClosedBillSnapshotEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.DailyCollectionEntity
import com.example.data.local.DailyExpenseCheckEntity
import com.example.data.local.ExpenseEntryEntity
import com.example.data.local.MonthlyPaymentEntity
import com.example.data.model.BillSlipData
import com.example.data.model.BillsSection
import com.example.data.model.CustomerMonthlyBill
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseCategorySummary
import com.example.data.model.MonthFolderGroup
import com.example.data.model.MonthlyEarningReport
import com.example.data.model.VendorDailySummary
import com.example.data.model.VendorOverviewSummary
import com.example.data.model.buildExpenseCategorySummaries
import com.example.data.model.buildMonthlyEarningReport
import com.example.data.model.buildVendorDailySummaries
import com.example.data.model.buildVendorOverviewSummaries
import com.example.data.model.formatReminderTime
import com.example.data.model.normalizeVendorName
import com.example.data.model.validateCustomerInput
import com.example.data.repository.AmanCoolingRepository
import java.util.Locale
import com.example.util.AppDate
import com.example.util.AppMonth
import com.example.util.ExpenseReminderScheduler
import com.example.util.ImageUtils
import com.example.util.NetworkStatusObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(val label: String) {
    TODAY("Today"),
    CUSTOMERS("Customers"),
    VENDORS("Vendors"),
    BILLS("Bills"),
    SETTINGS("Settings")
}

enum class TodayMode {
    QUICK_CARD,
    VENDOR_BLOCK
}

data class AmanCoolingUiState(
    val selectedTab: AppTab = AppTab.TODAY,
    val selectedDate: AppDate = AppDate.today(),
    val todayDeviceDate: AppDate = AppDate.today(),
    val todayMode: TodayMode = TodayMode.QUICK_CARD,
    val quickCardCustomerId: Long? = null,
    val quickCardDraftJars: Int = 1,
    val quickCardDraftCollectionText: String = "0",
    val quickCardDraftPaymentMode: String = "CASH",
    val isQuickEditFromAllDone: Boolean = false,
    val showAllDoneSerialGrid: Boolean = false,
    val customerSearchQuery: String = "",
    val selectedBillingMonth: AppMonth = AppMonth.current(),
    val selectedBillsSection: BillsSection = BillsSection.CUSTOMER_BILLS,
    val businessProfile: BusinessProfileEntity = BusinessProfileEntity(),
    val customers: List<CustomerEntity> = emptyList(),
    val allAttendance: List<AttendanceEntity> = emptyList(),
    val allPayments: List<MonthlyPaymentEntity> = emptyList(),
    val allClosedSnapshots: List<ClosedBillSnapshotEntity> = emptyList(),
    val allDailyCollections: List<DailyCollectionEntity> = emptyList(),
    val allExpenses: List<ExpenseEntryEntity> = emptyList(),
    val allDailyExpenseChecks: List<DailyExpenseCheckEntity> = emptyList(),
    val isOnline: Boolean = false
) {
    val selectedDateAttendance: Map<Long, AttendanceEntity>
        get() {
            val key = selectedDate.toKey()
            return allAttendance
                .asSequence()
                .filter { it.dateKey == key }
                .associateBy { it.customerId }
        }

    val selectedDateCollections: Map<Long, DailyCollectionEntity>
        get() {
            val key = selectedDate.toKey()
            return allDailyCollections
                .asSequence()
                .filter { it.date == key }
                .associateBy { it.customerId }
        }

    val todayCollectionTotal: Int
        get() = selectedDateCollections.values.sumOf { it.amount.coerceAtLeast(0) }

    val todayCashTotal: Int
        get() = selectedDateCollections.values
            .filter { !it.paymentMode.equals("UPI", ignoreCase = true) }
            .sumOf { it.amount.coerceAtLeast(0) }

    val todayUpiTotal: Int
        get() = selectedDateCollections.values
            .filter { it.paymentMode.equals("UPI", ignoreCase = true) }
            .sumOf { it.amount.coerceAtLeast(0) }

    val jarsToday: Int
        get() = selectedDateAttendance.values.sumOf { it.jars }

    val presentToday: Int
        get() = selectedDateAttendance.values.count { it.jars > 0 }

    val absentToday: Int
        get() = selectedDateAttendance.values.count { it.jars == 0 }

    val unmarkedCustomersForDate: List<CustomerEntity>
        get() {
            val map = selectedDateAttendance
            return customers.filter { !map.containsKey(it.id) }
        }

    val isAllDoneForSelectedDate: Boolean
        get() = customers.isNotEmpty() && unmarkedCustomersForDate.isEmpty()

    val activeQuickCustomer: CustomerEntity?
        get() {
            if (customers.isEmpty()) return null
            if (isAllDoneForSelectedDate && !isQuickEditFromAllDone) return null
            val byId = quickCardCustomerId?.let { id -> customers.firstOrNull { it.id == id } }
            return byId ?: unmarkedCustomersForDate.firstOrNull() ?: customers.firstOrNull()
        }

    val existingVendors: List<String>
        get() {
            val seen = linkedMapOf<String, String>()
            customers.forEach { customer ->
                val normalized = normalizeVendorName(customer.vendorName)
                if (normalized.isNotEmpty()) {
                    val key = normalized.lowercase(Locale.US)
                    if (!seen.containsKey(key)) {
                        seen[key] = normalized
                    }
                }
            }
            return seen.values.sortedWith(
                compareBy<String> { it.equals("Unassigned", ignoreCase = true) }
                    .thenBy { it.lowercase(Locale.US) }
            )
        }

    val vendorSummaries: List<VendorDailySummary>
        get() = buildVendorDailySummaries(customers, selectedDateAttendance, selectedDateCollections)

    val selectedDateMonthBills: List<CustomerMonthlyBill>
        get() = AmanCoolingRepository.calculateMonthlyBills(
            month = selectedDate.toMonth(),
            customers = customers,
            allAttendance = allAttendance,
            allPayments = allPayments,
            allSnapshots = allClosedSnapshots,
            allCollections = allDailyCollections
        )

    val vendorOverviewSummaries: List<VendorOverviewSummary>
        get() = buildVendorOverviewSummaries(
            customers = customers,
            attendanceByCustomerId = selectedDateAttendance,
            collectionsByCustomerId = selectedDateCollections,
            billsByCustomerId = selectedDateMonthBills.associateBy { it.customer.id }
        )

    val vendorsTotalPendingDue: Int
        get() = vendorOverviewSummaries.sumOf { it.totalPendingDue }

    val filteredCustomers: List<CustomerEntity>
        get() {
            val q = customerSearchQuery.trim()
            if (q.isEmpty()) return customers
            return customers.filter { c ->
                c.name.contains(q, ignoreCase = true) ||
                    c.address.contains(q, ignoreCase = true) ||
                    c.mobile.contains(q, ignoreCase = true) ||
                    c.vendorName.contains(q, ignoreCase = true) ||
                    c.serialNumber.toString() == q ||
                    "#${c.serialNumber}".equals(q, ignoreCase = true)
            }
        }

    val monthlyBills: List<CustomerMonthlyBill>
        get() = AmanCoolingRepository.calculateMonthlyBills(
            month = selectedBillingMonth,
            customers = customers,
            allAttendance = allAttendance,
            allPayments = allPayments,
            allSnapshots = allClosedSnapshots,
            allCollections = allDailyCollections
        )

    val monthTotalJars: Int
        get() = monthlyBills.sumOf { it.totalJars }

    val monthTotalBilled: Int
        get() = monthlyBills.sumOf { it.currentMonthBill }

    val monthTotalPendingDue: Int
        get() = monthlyBills.sumOf { if (it.balanceDue > 0) it.balanceDue else 0 }

    val monthTotalAdvanceCredit: Int
        get() = monthlyBills.sumOf { if (it.balanceDue < 0) kotlin.math.abs(it.balanceDue) else 0 }

    val savedMonthFolders: List<MonthFolderGroup>
        get() {
            return allClosedSnapshots
                .groupBy { it.monthKey }
                .entries
                .mapNotNull { (key, snaps) ->
                    val month = AppMonth.fromKey(key) ?: return@mapNotNull null
                    MonthFolderGroup(
                        month = month,
                        folderTitle = month.folderTitle(),
                        snapshots = snaps.sortedBy { it.serialNumberSnapshot }
                    )
                }
                .sortedByDescending { it.month }
        }

    val selectedMonthExpenses: List<ExpenseEntryEntity>
        get() {
            val mKey = selectedBillingMonth.toKey()
            return allExpenses.filter { it.month == mKey }
        }

    val expenseCategorySummaries: List<ExpenseCategorySummary>
        get() = buildExpenseCategorySummaries(selectedMonthExpenses)

    val missingExpenseCategories: List<ExpenseCategory>
        get() = expenseCategorySummaries.filter { !it.isLogged }.map { it.category }

    val selectedMonthTotalExpenses: Double
        get() = expenseCategorySummaries.sumOf { it.totalAmount }

    val isNoExpenseMarkedToday: Boolean
        get() {
            val key = todayDeviceDate.toKey()
            return allDailyExpenseChecks.any { it.date == key && it.noExpenseConfirmed }
        }

    val hasAnyExpenseLoggedToday: Boolean
        get() {
            val key = todayDeviceDate.toKey()
            return allExpenses.any { it.date == key }
        }

    val monthlyEarningReport: MonthlyEarningReport
        get() = buildMonthlyEarningReport(
            month = selectedBillingMonth,
            customers = customers,
            bills = monthlyBills,
            allCollections = allDailyCollections,
            allExpenses = allExpenses
        )

    /**
     * Staff payouts for the Vendors tab month (`selectedDate.toMonth()`), keyed by lowercase vendor name.
     */
    val staffPayoutsForSelectedDateMonth: Map<String, List<ExpenseEntryEntity>>
        get() {
            val mKey = selectedDate.toMonth().toKey()
            return allExpenses
                .asSequence()
                .filter {
                    it.month == mKey &&
                        ExpenseCategory.fromKey(it.category) == ExpenseCategory.STAFF &&
                        !it.staffVendorName.isNullOrBlank()
                }
                .groupBy { normalizeVendorName(it.staffVendorName!!).lowercase(Locale.US) }
        }

    /**
     * All saved vendor names + staff vendor names used previously (excluding "Other Staff").
     */
    val vendorNamesForStaffLink: List<String>
        get() = existingVendors.filter { !it.equals("Other Staff", ignoreCase = true) }
}

class AmanCoolingViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AmanCoolingDatabase.getInstance(application)
    private val repository = AmanCoolingRepository(database)
    private val networkObserver = NetworkStatusObserver(application)

    private val _selectedTab = MutableStateFlow(AppTab.TODAY)
    private val _selectedDate = MutableStateFlow(AppDate.today())
    private val _todayMode = MutableStateFlow(TodayMode.QUICK_CARD)
    private val _quickCardCustomerId = MutableStateFlow<Long?>(null)
    private val _quickCardDraftJars = MutableStateFlow(1)
    private val _quickCardDraftCollectionText = MutableStateFlow("0")
    private val _quickCardDraftPaymentMode = MutableStateFlow("CASH")
    private val _isQuickEditFromAllDone = MutableStateFlow(false)
    private val _showAllDoneSerialGrid = MutableStateFlow(false)
    private val _customerSearchQuery = MutableStateFlow("")
    private val _selectedBillingMonth = MutableStateFlow(AppMonth.current())
    private val _selectedBillsSection = MutableStateFlow(BillsSection.CUSTOMER_BILLS)

    // Modal / Detail states
    private val _selectedVendorDetailName = MutableStateFlow<String?>(null)
    val selectedVendorDetailName: StateFlow<String?> = _selectedVendorDetailName.asStateFlow()

    private val _expenseGateAlert = MutableStateFlow<Pair<AppMonth, List<ExpenseCategory>>?>(null)
    val expenseGateAlert: StateFlow<Pair<AppMonth, List<ExpenseCategory>>?> = _expenseGateAlert.asStateFlow()

    private val _showCustomerModal = MutableStateFlow(false)
    val showCustomerModal: StateFlow<Boolean> = _showCustomerModal.asStateFlow()

    private val _editingCustomer = MutableStateFlow<CustomerEntity?>(null)
    val editingCustomer: StateFlow<CustomerEntity?> = _editingCustomer.asStateFlow()

    private val _calendarModalCustomer = MutableStateFlow<CustomerEntity?>(null)
    val calendarModalCustomer: StateFlow<CustomerEntity?> = _calendarModalCustomer.asStateFlow()

    private val _calendarModalMonth = MutableStateFlow(AppMonth.current())
    val calendarModalMonth: StateFlow<AppMonth> = _calendarModalMonth.asStateFlow()

    private val _payModalBill = MutableStateFlow<CustomerMonthlyBill?>(null)
    val payModalBill: StateFlow<CustomerMonthlyBill?> = _payModalBill.asStateFlow()

    private val _billSlipModalData = MutableStateFlow<BillSlipData?>(null)
    val billSlipModalData: StateFlow<BillSlipData?> = _billSlipModalData.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private data class NavigationFilterState(
        val selectedTab: AppTab,
        val selectedDate: AppDate,
        val todayMode: TodayMode,
        val quickCardCustomerId: Long?,
        val quickCardDraftJars: Int,
        val quickCardDraftCollectionText: String,
        val quickCardDraftPaymentMode: String,
        val isQuickEditFromAllDone: Boolean,
        val showAllDoneSerialGrid: Boolean,
        val customerSearchQuery: String,
        val selectedBillingMonth: AppMonth,
        val selectedBillsSection: BillsSection
    )

    private val quickDraftFlow = combine(
        _quickCardCustomerId,
        _quickCardDraftJars,
        _quickCardDraftCollectionText,
        _quickCardDraftPaymentMode
    ) { qId, jars, collText, mode ->
        arrayOf<Any?>(qId, jars, collText, mode)
    }

    private val navFlow = combine(
        _selectedTab,
        _selectedDate,
        _todayMode,
        quickDraftFlow
    ) { tab, date, mode, draft ->
        arrayOf<Any?>(tab, date, mode, draft[0], draft[1], draft[2], draft[3])
    }.combine(
        combine(
            _isQuickEditFromAllDone,
            _showAllDoneSerialGrid,
            _customerSearchQuery,
            _selectedBillingMonth,
            _selectedBillsSection
        ) { editAllDone, showGrid, search, billMonth, billSection ->
            arrayOf<Any?>(editAllDone, showGrid, search, billMonth, billSection)
        }
    ) { a, b ->
        NavigationFilterState(
            selectedTab = a[0] as AppTab,
            selectedDate = a[1] as AppDate,
            todayMode = a[2] as TodayMode,
            quickCardCustomerId = a[3] as Long?,
            quickCardDraftJars = a[4] as Int,
            quickCardDraftCollectionText = a[5] as String,
            quickCardDraftPaymentMode = a[6] as String,
            isQuickEditFromAllDone = b[0] as Boolean,
            showAllDoneSerialGrid = b[1] as Boolean,
            customerSearchQuery = b[2] as String,
            selectedBillingMonth = b[3] as AppMonth,
            selectedBillsSection = b[4] as BillsSection
        )
    }

    private val expenseDataFlow = combine(
        repository.allDailyCollections,
        repository.allExpenses,
        repository.allDailyExpenseChecks
    ) { collections, expenses, checks ->
        Triple(collections, expenses, checks)
    }

    private val dataFlow = combine(
        repository.businessProfile,
        repository.allCustomers,
        repository.allAttendance,
        repository.allPayments,
        repository.allClosedSnapshots
    ) { profile, customers, attendance, payments, snapshots ->
        arrayOf<Any?>(profile, customers, attendance, payments, snapshots)
    }.combine(expenseDataFlow) { base, (collections, expenses, checks) ->
        @Suppress("UNCHECKED_CAST")
        DataBundle(
            profile = base[0] as BusinessProfileEntity,
            customers = base[1] as List<CustomerEntity>,
            attendance = base[2] as List<AttendanceEntity>,
            payments = base[3] as List<MonthlyPaymentEntity>,
            snapshots = base[4] as List<ClosedBillSnapshotEntity>,
            collections = collections,
            expenses = expenses,
            expenseChecks = checks
        )
    }

    private data class DataBundle(
        val profile: BusinessProfileEntity,
        val customers: List<CustomerEntity>,
        val attendance: List<AttendanceEntity>,
        val payments: List<MonthlyPaymentEntity>,
        val snapshots: List<ClosedBillSnapshotEntity>,
        val collections: List<DailyCollectionEntity>,
        val expenses: List<ExpenseEntryEntity>,
        val expenseChecks: List<DailyExpenseCheckEntity>
    )

    val uiState: StateFlow<AmanCoolingUiState> = combine(
        navFlow,
        dataFlow,
        networkObserver.isOnline
    ) { nav, data, online ->
        AmanCoolingUiState(
            selectedTab = nav.selectedTab,
            selectedDate = nav.selectedDate,
            todayDeviceDate = AppDate.today(),
            todayMode = nav.todayMode,
            quickCardCustomerId = nav.quickCardCustomerId,
            quickCardDraftJars = nav.quickCardDraftJars,
            quickCardDraftCollectionText = nav.quickCardDraftCollectionText,
            quickCardDraftPaymentMode = nav.quickCardDraftPaymentMode,
            isQuickEditFromAllDone = nav.isQuickEditFromAllDone,
            showAllDoneSerialGrid = nav.showAllDoneSerialGrid,
            customerSearchQuery = nav.customerSearchQuery,
            selectedBillingMonth = nav.selectedBillingMonth,
            selectedBillsSection = nav.selectedBillsSection,
            businessProfile = data.profile,
            customers = data.customers,
            allAttendance = data.attendance,
            allPayments = data.payments,
            allClosedSnapshots = data.snapshots,
            allDailyCollections = data.collections,
            allExpenses = data.expenses,
            allDailyExpenseChecks = data.expenseChecks,
            isOnline = online
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AmanCoolingUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialProfile()
            val profile = database.businessProfileDao().getProfileOnce() ?: BusinessProfileEntity()
            ExpenseReminderScheduler.ensureNotificationChannel(getApplication())
            ExpenseReminderScheduler.scheduleOrCancel(
                context = getApplication(),
                enabled = profile.expenseReminderEnabled,
                hour = profile.expenseReminderHour,
                minute = profile.expenseReminderMinute
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        networkObserver.release()
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun setTodayMode(mode: TodayMode) {
        _todayMode.value = mode
        if (mode == TodayMode.QUICK_CARD) {
            syncQuickCardToCurrentDate()
        }
    }

    fun selectDate(date: AppDate) {
        _selectedDate.value = date
        _isQuickEditFromAllDone.value = false
        _showAllDoneSerialGrid.value = false
        syncQuickCardToDate(date)
    }

    fun shiftDate(deltaDays: Int) {
        selectDate(_selectedDate.value.plusDays(deltaDays))
    }

    fun jumpToToday() {
        selectDate(AppDate.today())
    }

    private fun syncQuickCardToCurrentDate() {
        syncQuickCardToDate(_selectedDate.value)
    }

    fun openVendorDetail(vendorName: String) {
        _selectedVendorDetailName.value = vendorName
    }

    fun closeVendorDetail() {
        _selectedVendorDetailName.value = null
    }

    private fun loadQuickDraftForCustomer(date: AppDate, customerId: Long?) {
        val state = uiState.value
        val key = date.toKey()
        if (customerId == null) {
            _quickCardDraftJars.value = 1
            _quickCardDraftCollectionText.value = "0"
            _quickCardDraftPaymentMode.value = "CASH"
            return
        }
        val att = state.allAttendance.firstOrNull { it.dateKey == key && it.customerId == customerId }
        val coll = state.allDailyCollections.firstOrNull { it.date == key && it.customerId == customerId }
        _quickCardDraftJars.value = att?.jars ?: 1
        _quickCardDraftCollectionText.value = (coll?.amount ?: 0).toString()
        _quickCardDraftPaymentMode.value = if (coll?.paymentMode.equals("UPI", ignoreCase = true)) "UPI" else "CASH"
    }

    private fun syncQuickCardToDate(date: AppDate) {
        val state = uiState.value
        val key = date.toKey()
        val attMap = state.allAttendance.filter { it.dateKey == key }.associateBy { it.customerId }
        val nextUnmarked = state.customers.firstOrNull { !attMap.containsKey(it.id) }
        val targetId = nextUnmarked?.id ?: state.customers.firstOrNull()?.id
        _quickCardCustomerId.value = targetId
        loadQuickDraftForCustomer(date, targetId)
    }

    fun updateQuickDraftJars(delta: Int) {
        _quickCardDraftJars.value = (_quickCardDraftJars.value + delta).coerceIn(0, 99)
    }

    fun setQuickDraftJars(value: Int) {
        _quickCardDraftJars.value = value.coerceIn(0, 99)
    }

    fun updateQuickDraftCollectionText(raw: String) {
        _quickCardDraftCollectionText.value = raw.filter { it in '0'..'9' }.take(7)
    }

    fun setQuickDraftPaymentMode(mode: String) {
        _quickCardDraftPaymentMode.value = if (mode.equals("UPI", ignoreCase = true)) "UPI" else "CASH"
    }

    fun saveQuickAttendanceAndAdvance(jars: Int) {
        val state = uiState.value
        val customer = state.activeQuickCustomer ?: return
        val date = state.selectedDate
        // Mandatory default rule: blank/cleared field always saves as 0
        val collectionAmount = _quickCardDraftCollectionText.value.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val paymentMode = if (_quickCardDraftPaymentMode.value.equals("UPI", ignoreCase = true)) "UPI" else "CASH"

        viewModelScope.launch {
            repository.saveAttendanceAndCollection(
                date = date,
                customer = customer,
                jars = jars,
                collectionAmount = collectionAmount,
                paymentMode = paymentMode
            )

            if (_isQuickEditFromAllDone.value) {
                _isQuickEditFromAllDone.value = false
                _showAllDoneSerialGrid.value = false
                _quickCardCustomerId.value = null
                _quickCardDraftCollectionText.value = "0"
                _quickCardDraftPaymentMode.value = "CASH"
                val collSuffix = if (collectionAmount > 0) " • ₹$collectionAmount $paymentMode" else ""
                _toastEvents.tryEmit("Updated ${customer.name} (${if (jars == 0) "Absent" else "$jars Jar${if (jars > 1) "s" else ""}"}$collSuffix)")
                return@launch
            }

            // Compute next unmarked customer after saving this one
            val attMap = state.allAttendance
                .filter { it.dateKey == date.toKey() }
                .associateBy { it.customerId }
                .toMutableMap()
            attMap[customer.id] = AttendanceEntity(date.toKey(), customer.id, jars)

            val customers = state.customers
            val currentIdx = customers.indexOfFirst { it.id == customer.id }
            var nextUnmarked: CustomerEntity? = null
            if (currentIdx >= 0 && customers.isNotEmpty()) {
                for (offset in 1 until customers.size) {
                    val candidate = customers[(currentIdx + offset) % customers.size]
                    if (!attMap.containsKey(candidate.id)) {
                        nextUnmarked = candidate
                        break
                    }
                }
            }

            if (nextUnmarked != null) {
                _quickCardCustomerId.value = nextUnmarked.id
                loadQuickDraftForCustomer(date, nextUnmarked.id)
            } else {
                _quickCardCustomerId.value = null
                _quickCardDraftCollectionText.value = "0"
                _quickCardDraftPaymentMode.value = "CASH"
            }
        }
    }

    fun moveQuickCardPrev() {
        val state = uiState.value
        val customers = state.customers
        if (customers.isEmpty()) return
        val current = state.activeQuickCustomer ?: customers.first()
        val idx = customers.indexOfFirst { it.id == current.id }
        val prevIdx = if (idx <= 0) customers.lastIndex else idx - 1
        val target = customers[prevIdx]
        _quickCardCustomerId.value = target.id
        loadQuickDraftForCustomer(state.selectedDate, target.id)
    }

    fun moveQuickCardNext() {
        val state = uiState.value
        val customers = state.customers
        if (customers.isEmpty()) return
        val current = state.activeQuickCustomer ?: customers.first()
        val idx = customers.indexOfFirst { it.id == current.id }
        val nextIdx = (idx + 1) % customers.size
        val target = customers[nextIdx]
        _quickCardCustomerId.value = target.id
        loadQuickDraftForCustomer(state.selectedDate, target.id)
    }

    fun toggleAllDoneSerialGrid() {
        _showAllDoneSerialGrid.value = !_showAllDoneSerialGrid.value
    }

    fun openQuickEditFromAllDone(customer: CustomerEntity) {
        _quickCardCustomerId.value = customer.id
        loadQuickDraftForCustomer(uiState.value.selectedDate, customer.id)
        _isQuickEditFromAllDone.value = true
        _showAllDoneSerialGrid.value = false
    }

    fun exitQuickEditToAllDone() {
        _isQuickEditFromAllDone.value = false
        _showAllDoneSerialGrid.value = false
        _quickCardCustomerId.value = null
        _quickCardDraftCollectionText.value = "0"
        _quickCardDraftPaymentMode.value = "CASH"
    }

    fun setCustomerAttendance(date: AppDate, customerId: Long, jars: Int) {
        viewModelScope.launch {
            repository.saveAttendance(date, customerId, jars)
        }
    }

    fun clearCustomerAttendance(date: AppDate, customerId: Long) {
        viewModelScope.launch {
            repository.clearAttendance(date, customerId)
        }
    }

    fun updateCustomerSearch(query: String) {
        _customerSearchQuery.value = query
    }

    fun openAddCustomerModal() {
        _editingCustomer.value = null
        _showCustomerModal.value = true
    }

    fun openEditCustomerModal(customer: CustomerEntity) {
        _editingCustomer.value = customer
        _showCustomerModal.value = true
    }

    fun dismissCustomerModal() {
        _showCustomerModal.value = false
        _editingCustomer.value = null
    }

    fun saveCustomer(
        name: String,
        address: String,
        mobile: String,
        vendorName: String,
        ratePerJar: Int,
        openingDue: Int
    ) {
        val validation = validateCustomerInput(
            name = name,
            address = address,
            mobile = mobile,
            vendorName = vendorName
        )
        if (!validation.isValid) {
            _toastEvents.tryEmit(validation.firstErrorMessage ?: "Please fill all required fields correctly.")
            return
        }
        val normalizedVendor = normalizeVendorName(vendorName)
        val canonicalVendor = uiState.value.existingVendors
            .firstOrNull { it.equals(normalizedVendor, ignoreCase = true) }
            ?: normalizedVendor

        val editing = _editingCustomer.value
        viewModelScope.launch {
            if (editing == null) {
                repository.addCustomer(
                    name = name,
                    address = address,
                    mobile = mobile.trim(),
                    vendorName = canonicalVendor,
                    ratePerJar = ratePerJar,
                    openingDue = openingDue
                )
                _toastEvents.tryEmit("Customer added.")
            } else {
                repository.updateCustomer(
                    customer = editing,
                    name = name,
                    address = address,
                    mobile = mobile.trim(),
                    vendorName = canonicalVendor,
                    ratePerJar = ratePerJar,
                    openingDue = openingDue
                )
                _toastEvents.tryEmit("Customer updated.")
            }
            dismissCustomerModal()
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            _toastEvents.tryEmit("Deleted ${customer.name}.")
        }
    }

    // Calendar Grid modal
    fun openCalendarGrid(customer: CustomerEntity, month: AppMonth = _selectedDate.value.toMonth()) {
        _calendarModalCustomer.value = customer
        _calendarModalMonth.value = month
    }

    fun shiftCalendarGridMonth(delta: Int) {
        val current = _calendarModalMonth.value
        _calendarModalMonth.value = if (delta < 0) current.prev() else current.next()
    }

    fun dismissCalendarGrid() {
        _calendarModalCustomer.value = null
    }

    // Billing Tab
    fun shiftBillingMonth(delta: Int) {
        val current = _selectedBillingMonth.value
        _selectedBillingMonth.value = if (delta < 0) current.prev() else current.next()
    }

    fun jumpBillingToCurrentMonth() {
        _selectedBillingMonth.value = AppMonth.current()
    }

    fun openPayModal(bill: CustomerMonthlyBill) {
        _payModalBill.value = bill
    }

    fun dismissPayModal() {
        _payModalBill.value = null
    }

    fun savePayment(bill: CustomerMonthlyBill, totalAmountPaid: Int) {
        // Store only the direct/manual payment portion; daily Quick Card collections are summed automatically.
        val manualPortion = (totalAmountPaid.coerceAtLeast(0) - bill.dailyCollectionsTotal).coerceAtLeast(0)
        viewModelScope.launch {
            repository.savePayment(bill.month, bill.customer.id, manualPortion)
            _payModalBill.value = null
            val resultingBalance = bill.totalPayable - (bill.dailyCollectionsTotal + manualPortion)
            val msg = when {
                resultingBalance < 0 -> "Payment saved (${bill.customer.name} Advance Credit: ₹${kotlin.math.abs(resultingBalance)})."
                resultingBalance == 0 -> "${bill.customer.name} settled (₹0 due)."
                else -> "Payment saved for ${bill.customer.name}."
            }
            _toastEvents.tryEmit(msg)
        }
    }

    fun markFullPaid(bill: CustomerMonthlyBill) {
        val manualNeeded = (bill.totalPayable - bill.dailyCollectionsTotal).coerceAtLeast(0)
        viewModelScope.launch {
            repository.savePayment(bill.month, bill.customer.id, manualNeeded)
            _payModalBill.value = null
            _toastEvents.tryEmit("${bill.customer.name} marked Full Paid (₹0 due).")
        }
    }

    fun selectBillsSection(section: BillsSection) {
        _selectedBillsSection.value = section
    }

    fun openExpensesFromNotification() {
        _selectedBillingMonth.value = AppMonth.current()
        _selectedBillsSection.value = BillsSection.EXPENSES
        _selectedTab.value = AppTab.BILLS
    }

    fun dismissExpenseGateAlert() {
        _expenseGateAlert.value = null
    }

    fun goToExpensesFromGate() {
        _expenseGateAlert.value?.let { (month, _) ->
            _selectedBillingMonth.value = month
        }
        _expenseGateAlert.value = null
        _selectedBillsSection.value = BillsSection.EXPENSES
        _selectedTab.value = AppTab.BILLS
    }

    /**
     * Checks whether all 5 mandatory expense categories have at least 1 entry (including ₹0).
     * Returns true if allowed to proceed; false (and opens gate dialog) if blocked.
     */
    fun checkExpenseGateOrBlock(month: AppMonth): Boolean {
        val monthExpenses = uiState.value.allExpenses.filter { it.month == month.toKey() }
        val missing = com.example.data.model.getMissingExpenseCategories(monthExpenses)
        return if (missing.isEmpty()) {
            true
        } else {
            _expenseGateAlert.value = month to missing
            false
        }
    }

    fun saveExpenseEntry(
        id: Long,
        date: AppDate,
        category: ExpenseCategory,
        amount: Double,
        paymentMode: String,
        note: String,
        staffVendorName: String?
    ) {
        viewModelScope.launch {
            repository.saveExpenseEntry(
                id = id,
                date = date,
                category = category,
                amount = amount,
                paymentMode = paymentMode,
                note = note,
                staffVendorName = staffVendorName
            )
            val label = if (id == 0L) "added" else "updated"
            _toastEvents.tryEmit("${category.displayName} expense $label.")
        }
    }

    fun deleteExpenseEntry(entry: ExpenseEntryEntity) {
        viewModelScope.launch {
            repository.deleteExpenseEntry(entry)
            _toastEvents.tryEmit("Expense entry deleted.")
        }
    }

    fun copyLastMonthFixedExpenses() {
        val month = uiState.value.selectedBillingMonth
        viewModelScope.launch {
            val copied = repository.copyLastMonthFixedExpenses(month)
            if (copied > 0) {
                _toastEvents.tryEmit("Copied $copied fixed expense entr${if (copied == 1) "y" else "ies"} from ${month.prev().displayTitle()}.")
            } else {
                _toastEvents.tryEmit("No new Rent or Staff entries found in ${month.prev().displayTitle()} to copy.")
            }
        }
    }

    fun toggleNoExpenseToday() {
        val today = AppDate.today()
        val currentlyMarked = uiState.value.isNoExpenseMarkedToday
        viewModelScope.launch {
            repository.setNoExpenseForDate(today, !currentlyMarked)
            if (!currentlyMarked) {
                _toastEvents.tryEmit("Marked No Expense Today (${today.ddMmm()}). Reminder silenced for today.")
            } else {
                _toastEvents.tryEmit("Cleared No Expense Today mark.")
            }
        }
    }

    fun saveExpenseReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.saveExpenseReminderSettings(enabled, hour, minute)
            ExpenseReminderScheduler.scheduleOrCancel(
                context = getApplication(),
                enabled = enabled,
                hour = hour,
                minute = minute
            )
            val msg = if (enabled) {
                "Daily expense reminder set for ${formatReminderTime(hour, minute)}."
            } else {
                "Daily expense reminder turned off."
            }
            _toastEvents.tryEmit(msg)
        }
    }

    fun closeMonth(bill: CustomerMonthlyBill) {
        if (!checkExpenseGateOrBlock(bill.month)) return
        viewModelScope.launch {
            repository.closeMonthForCustomer(bill)
            _toastEvents.tryEmit("Closed ${bill.month.folderTitle()} for ${bill.customer.name}.")
        }
    }

    fun closeMonthForAll() {
        val bills = uiState.value.monthlyBills
        if (bills.isEmpty()) return
        val month = uiState.value.selectedBillingMonth
        if (!checkExpenseGateOrBlock(month)) return
        viewModelScope.launch {
            repository.closeMonthForAll(bills)
            _toastEvents.tryEmit("Closed ${month.folderTitle()} for all customers.")
        }
    }

    fun reopenMonth(bill: CustomerMonthlyBill) {
        viewModelScope.launch {
            repository.reopenMonthForCustomer(bill.month, bill.customer.id)
            _toastEvents.tryEmit("Reopened ${bill.month.folderTitle()} for ${bill.customer.name}.")
        }
    }

    fun openBillSlipFromLive(bill: CustomerMonthlyBill) {
        _billSlipModalData.value = BillSlipData(
            customerId = bill.customer.id,
            month = bill.month,
            billNumber = bill.billNumber,
            billingDateFormatted = bill.closedSnapshot?.closedDateFormatted?.takeIf { it.isNotBlank() }
                ?: AppDate.today().ddMmmYyyy(),
            serialNumber = bill.customer.serialNumber,
            customerName = bill.customer.name,
            customerAddress = bill.customer.address,
            customerMobile = bill.customer.mobile,
            vendorName = normalizeVendorName(bill.customer.vendorName).ifEmpty { "Unassigned" },
            presentDays = bill.presentDays,
            absentDays = bill.absentDays,
            totalJars = bill.totalJars,
            ratePerJar = bill.ratePerJar,
            currentMonthBill = bill.currentMonthBill,
            previousDue = bill.previousDue,
            totalPayable = bill.totalPayable,
            amountPaid = bill.amountPaid,
            balanceDue = bill.balanceDue,
            isClosed = bill.isClosed
        )
    }

    fun openBillSlipFromSnapshot(snapshot: ClosedBillSnapshotEntity) {
        val month = AppMonth.fromKey(snapshot.monthKey) ?: AppMonth.current()
        _billSlipModalData.value = BillSlipData(
            customerId = snapshot.customerId,
            month = month,
            billNumber = snapshot.billNumber,
            billingDateFormatted = snapshot.closedDateFormatted.ifBlank { AppDate.today().ddMmmYyyy() },
            serialNumber = snapshot.serialNumberSnapshot,
            customerName = snapshot.customerName,
            customerAddress = snapshot.customerAddress,
            customerMobile = snapshot.customerMobile,
            vendorName = normalizeVendorName(snapshot.vendorName).ifEmpty { "Unassigned" },
            presentDays = snapshot.presentDays,
            absentDays = snapshot.absentDays,
            totalJars = snapshot.totalJars,
            ratePerJar = snapshot.ratePerJar,
            currentMonthBill = snapshot.currentMonthBill,
            previousDue = snapshot.previousDue,
            totalPayable = snapshot.totalPayable,
            amountPaid = snapshot.amountPaid,
            balanceDue = snapshot.balanceDue,
            isClosed = true
        )
    }

    fun dismissBillSlip() {
        _billSlipModalData.value = null
    }

    fun autoSaveSnapshotOnPdfPrint(slip: BillSlipData) {
        val matchingBill = uiState.value.monthlyBills.firstOrNull {
            it.customer.id == slip.customerId && it.month == slip.month
        }
        if (matchingBill != null && !matchingBill.isClosed) {
            viewModelScope.launch {
                repository.closeMonthForCustomer(matchingBill)
            }
        }
    }

    // Settings
    fun saveBusinessProfile(
        firmName: String,
        address: String,
        phone: String,
        defaultRate: Int
    ) {
        viewModelScope.launch {
            repository.saveBusinessProfile(firmName, address, phone, defaultRate)
            _toastEvents.tryEmit("Business profile saved.")
        }
    }

    fun setCustomLogo(uri: Uri) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                ImageUtils.uriToScaledPngBytes(getApplication(), uri, 512)
            }
            if (bytes != null) {
                repository.updateLogo(bytes)
                _toastEvents.tryEmit("Custom logo updated.")
            } else {
                _toastEvents.tryEmit("Could not read selected logo image.")
            }
        }
    }

    fun resetLogoToDefault() {
        viewModelScope.launch {
            repository.updateLogo(null)
            _toastEvents.tryEmit("Reset to default water droplet logo.")
        }
    }

    fun setDigitalStamp(uri: Uri) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                ImageUtils.uriToScaledPngBytes(getApplication(), uri, 512)
            }
            if (bytes != null) {
                repository.updateStamp(bytes)
                _toastEvents.tryEmit("Digital stamp uploaded.")
            } else {
                _toastEvents.tryEmit("Could not read selected stamp image.")
            }
        }
    }

    fun removeDigitalStamp() {
        viewModelScope.launch {
            repository.updateStamp(null)
            _toastEvents.tryEmit("Digital stamp removed.")
        }
    }

    fun saveUpiIds(upiId1: String, upiId2: String) {
        viewModelScope.launch {
            repository.saveUpiIds(upiId1, upiId2)
            _toastEvents.tryEmit("UPI IDs saved.")
        }
    }

    fun setUpiQrImage(uri: Uri) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                ImageUtils.uriToScaledPngBytes(getApplication(), uri, 640)
            }
            if (bytes != null) {
                repository.updateUpiQr(bytes)
                _toastEvents.tryEmit("UPI QR code image uploaded.")
            } else {
                _toastEvents.tryEmit("Could not read selected UPI QR image.")
            }
        }
    }

    fun removeUpiQrImage() {
        viewModelScope.launch {
            repository.updateUpiQr(null)
            _toastEvents.tryEmit("UPI QR code image removed.")
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        repository.exportBackupJson()
    }

    fun restoreBackupJson(jsonText: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.restoreBackupJson(jsonText)
            }
            result.onSuccess { count ->
                syncQuickCardToCurrentDate()
                _toastEvents.tryEmit("Restored backup ($count customers).")
            }.onFailure { err ->
                _toastEvents.tryEmit("Restore failed: ${err.localizedMessage ?: "Invalid JSON"}")
            }
        }
    }

    fun generateCurrentMonthCsv(): String {
        val state = uiState.value
        return AmanCoolingRepository.generateMonthCsv(
            month = state.selectedBillingMonth,
            bills = state.monthlyBills
        )
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllData()
            _quickCardCustomerId.value = null
            _isQuickEditFromAllDone.value = false
            _showAllDoneSerialGrid.value = false
            _toastEvents.tryEmit("All local data reset.")
        }
    }

    fun notifyMessage(message: String) {
        _toastEvents.tryEmit(message)
    }
}
