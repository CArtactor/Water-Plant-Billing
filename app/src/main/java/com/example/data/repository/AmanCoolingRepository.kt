package com.example.data.repository

import android.util.Base64
import androidx.room.withTransaction
import com.example.data.local.AmanCoolingDatabase
import com.example.data.local.AttendanceEntity
import com.example.data.local.BusinessProfileEntity
import com.example.data.local.ClosedBillSnapshotEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.DailyCollectionEntity
import com.example.data.local.DailyExpenseCheckEntity
import com.example.data.local.ExpenseEntryEntity
import com.example.data.local.MonthlyPaymentEntity
import com.example.data.model.CustomerMonthlyBill
import com.example.data.model.ExpenseCategory
import com.example.data.model.formatBillNumber
import com.example.data.model.normalizeVendorName
import com.example.util.AppDate
import com.example.util.AppMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class AmanCoolingRepository(private val database: AmanCoolingDatabase) {
    private val profileDao = database.businessProfileDao()
    private val customerDao = database.customerDao()
    private val attendanceDao = database.attendanceDao()
    private val paymentDao = database.monthlyPaymentDao()
    private val snapshotDao = database.closedBillSnapshotDao()
    private val collectionDao = database.dailyCollectionDao()
    private val expenseDao = database.expenseEntryDao()
    private val expenseCheckDao = database.dailyExpenseCheckDao()

    val businessProfile: Flow<BusinessProfileEntity> = profileDao.observeProfile()
        .map { it ?: BusinessProfileEntity() }

    val allCustomers: Flow<List<CustomerEntity>> = customerDao.observeAllCustomers()

    val allAttendance: Flow<List<AttendanceEntity>> = attendanceDao.observeAllAttendance()

    val allPayments: Flow<List<MonthlyPaymentEntity>> = paymentDao.observeAllPayments()

    val allClosedSnapshots: Flow<List<ClosedBillSnapshotEntity>> = snapshotDao.observeAllSnapshots()

    val allDailyCollections: Flow<List<DailyCollectionEntity>> = collectionDao.observeAllCollections()

    val allExpenses: Flow<List<ExpenseEntryEntity>> = expenseDao.observeAllExpenses()

    val allDailyExpenseChecks: Flow<List<DailyExpenseCheckEntity>> = expenseCheckDao.observeAllChecks()

    suspend fun ensureInitialProfile() {
        if (profileDao.getProfileOnce() == null) {
            profileDao.upsertProfile(BusinessProfileEntity())
        }
    }

    suspend fun saveBusinessProfile(
        firmName: String,
        address: String,
        phone: String,
        defaultRate: Int
    ) {
        val current = profileDao.getProfileOnce() ?: BusinessProfileEntity()
        profileDao.upsertProfile(
            current.copy(
                firmName = firmName.trim().ifEmpty { "Aman Cooling" },
                address = address.trim(),
                phone = phone.trim(),
                defaultRate = defaultRate.coerceAtLeast(1)
            )
        )
    }

    suspend fun updateLogo(bytes: ByteArray?) {
        val current = profileDao.getProfileOnce() ?: BusinessProfileEntity()
        profileDao.upsertProfile(current.copy(logoBytes = bytes))
    }

    suspend fun updateStamp(bytes: ByteArray?) {
        val current = profileDao.getProfileOnce() ?: BusinessProfileEntity()
        profileDao.upsertProfile(current.copy(stampBytes = bytes))
    }

    suspend fun saveUpiIds(upiId1: String, upiId2: String) {
        val current = profileDao.getProfileOnce() ?: BusinessProfileEntity()
        profileDao.upsertProfile(
            current.copy(
                upiId1 = upiId1.trim(),
                upiId2 = upiId2.trim()
            )
        )
    }

    suspend fun updateUpiQr(bytes: ByteArray?) {
        val current = profileDao.getProfileOnce() ?: BusinessProfileEntity()
        profileDao.upsertProfile(current.copy(upiQrBytes = bytes))
    }

    suspend fun saveExpenseReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        val current = profileDao.getProfileOnce() ?: BusinessProfileEntity()
        profileDao.upsertProfile(
            current.copy(
                expenseReminderEnabled = enabled,
                expenseReminderHour = hour.coerceIn(0, 23),
                expenseReminderMinute = minute.coerceIn(0, 59)
            )
        )
    }

    suspend fun saveExpenseEntry(
        id: Long = 0L,
        date: AppDate,
        category: ExpenseCategory,
        amount: Double,
        paymentMode: String,
        note: String,
        staffVendorName: String?
    ) {
        val cleanMode = if (paymentMode.equals("UPI", ignoreCase = true)) "UPI" else "CASH"
        val cleanAmount = amount.coerceAtLeast(0.0)
        val cleanStaff = if (category == ExpenseCategory.STAFF) {
            staffVendorName?.let { normalizeVendorName(it) }?.takeIf { it.isNotEmpty() } ?: "Other Staff"
        } else {
            null
        }
        val cleanNote = note.trim().ifEmpty {
            if (cleanStaff != null) "Paid to $cleanStaff" else ""
        }
        expenseDao.upsertExpense(
            ExpenseEntryEntity(
                id = id,
                month = date.toMonth().toKey(),
                date = date.toKey(),
                category = category.key,
                amount = cleanAmount,
                paymentMode = cleanMode,
                note = cleanNote,
                staffVendorName = cleanStaff,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteExpenseEntry(entry: ExpenseEntryEntity) {
        expenseDao.deleteExpense(entry)
    }

    suspend fun setNoExpenseForDate(date: AppDate, confirmed: Boolean) {
        val key = date.toKey()
        if (confirmed) {
            expenseCheckDao.upsertCheck(
                DailyExpenseCheckEntity(
                    date = key,
                    noExpenseConfirmed = true,
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            expenseCheckDao.deleteByDate(key)
        }
    }

    suspend fun copyLastMonthFixedExpenses(targetMonth: AppMonth): Int {
        val prevKey = targetMonth.prev().toKey()
        val targetKey = targetMonth.toKey()
        val prevEntries = expenseDao.getExpensesForMonthOnce(prevKey)
            .filter {
                val cat = ExpenseCategory.fromKey(it.category)
                cat == ExpenseCategory.RENT || cat == ExpenseCategory.STAFF
            }
        if (prevEntries.isEmpty()) return 0

        val existingTarget = expenseDao.getExpensesForMonthOnce(targetKey)
        val existingSignatures = existingTarget.map {
            Triple(
                it.category.uppercase(),
                (it.staffVendorName ?: "").trim().lowercase(),
                "${it.amount}|${it.note.trim().lowercase()}"
            )
        }.toSet()

        val now = System.currentTimeMillis()
        val toInsert = prevEntries.mapNotNull { prev ->
            val sig = Triple(
                prev.category.uppercase(),
                (prev.staffVendorName ?: "").trim().lowercase(),
                "${prev.amount}|${prev.note.trim().lowercase()}"
            )
            if (sig in existingSignatures) return@mapNotNull null
            val dayNum = AppDate.fromKey(prev.date)?.day ?: 1
            val targetDate = targetMonth.atDay(dayNum)
            ExpenseEntryEntity(
                id = 0L,
                month = targetKey,
                date = targetDate.toKey(),
                category = prev.category,
                amount = prev.amount,
                paymentMode = prev.paymentMode,
                note = prev.note,
                staffVendorName = prev.staffVendorName,
                createdAt = now
            )
        }
        if (toInsert.isNotEmpty()) {
            expenseDao.insertAll(toInsert)
        }
        return toInsert.size
    }

    suspend fun addCustomer(
        name: String,
        address: String,
        mobile: String,
        vendorName: String,
        ratePerJar: Int,
        openingDue: Int
    ) {
        val cleanVendor = normalizeVendorName(vendorName).ifEmpty { "Unassigned" }
        database.withTransaction {
            val nextSerial = (customerDao.getMaxSerialNumber() ?: 0) + 1
            customerDao.insertCustomer(
                CustomerEntity(
                    serialNumber = nextSerial,
                    name = name.trim(),
                    address = address.trim(),
                    mobile = mobile.trim(),
                    ratePerJar = ratePerJar.coerceAtLeast(1),
                    openingDue = openingDue.coerceAtLeast(0),
                    createdAt = System.currentTimeMillis(),
                    vendorName = cleanVendor
                )
            )
        }
    }

    suspend fun updateCustomer(
        customer: CustomerEntity,
        name: String,
        address: String,
        mobile: String,
        vendorName: String,
        ratePerJar: Int,
        openingDue: Int
    ) {
        val cleanVendor = normalizeVendorName(vendorName).ifEmpty { "Unassigned" }
        customerDao.updateCustomer(
            customer.copy(
                name = name.trim(),
                address = address.trim(),
                mobile = mobile.trim(),
                ratePerJar = ratePerJar.coerceAtLeast(1),
                openingDue = openingDue.coerceAtLeast(0),
                vendorName = cleanVendor
            )
        )
    }

    suspend fun deleteCustomer(customer: CustomerEntity) {
        customerDao.deleteAndResequence(customer)
    }

    suspend fun saveAttendance(date: AppDate, customerId: Long, jars: Int) {
        attendanceDao.upsertAttendance(
            AttendanceEntity(
                dateKey = date.toKey(),
                customerId = customerId,
                jars = jars.coerceAtLeast(0),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveAttendanceAndCollection(
        date: AppDate,
        customer: CustomerEntity,
        jars: Int,
        collectionAmount: Int,
        paymentMode: String
    ) {
        val cleanMode = if (paymentMode.equals("UPI", ignoreCase = true)) "UPI" else "CASH"
        val cleanAmount = collectionAmount.coerceAtLeast(0)
        val dateKey = date.toKey()
        val now = System.currentTimeMillis()
        val vendorSnapshot = normalizeVendorName(customer.vendorName).ifEmpty { "Unassigned" }

        database.withTransaction {
            attendanceDao.upsertAttendance(
                AttendanceEntity(
                    dateKey = dateKey,
                    customerId = customer.id,
                    jars = jars.coerceAtLeast(0),
                    updatedAt = now
                )
            )
            val existing = collectionDao.getCollectionForCustomerDate(customer.id, dateKey)
            collectionDao.upsertCollection(
                DailyCollectionEntity(
                    id = existing?.id ?: 0L,
                    customerId = customer.id,
                    vendorName = vendorSnapshot,
                    date = dateKey,
                    amount = cleanAmount,
                    paymentMode = cleanMode,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun clearAttendance(date: AppDate, customerId: Long) {
        attendanceDao.deleteEntry(date.toKey(), customerId)
    }

    /**
     * Stores only the direct/manual payment recorded from the Bills tab.
     * Daily Quick Card collections are summed separately into totalPaid in calculateMonthlyBills.
     */
    suspend fun savePayment(month: AppMonth, customerId: Long, manualAmountPaid: Int) {
        val cleanManual = manualAmountPaid.coerceAtLeast(0)
        val monthKey = month.toKey()
        database.withTransaction {
            paymentDao.upsertPayment(
                MonthlyPaymentEntity(
                    monthKey = monthKey,
                    customerId = customerId,
                    amountPaid = cleanManual,
                    updatedAt = System.currentTimeMillis()
                )
            )
            // Keep closed snapshot in sync if already closed for this month
            val existing = snapshotDao.getAllSnapshotsOnce()
                .firstOrNull { it.monthKey == monthKey && it.customerId == customerId }
            if (existing != null) {
                val dailySum = collectionDao.getAllCollectionsOnce()
                    .asSequence()
                    .filter { it.customerId == customerId && it.date.startsWith(monthKey) }
                    .sumOf { it.amount }
                val totalPaid = dailySum + cleanManual
                val newBalance = existing.totalPayable - totalPaid
                snapshotDao.upsertSnapshot(
                    existing.copy(
                        amountPaid = totalPaid,
                        balanceDue = newBalance
                    )
                )
            }
        }
    }

    suspend fun closeMonthForCustomer(bill: CustomerMonthlyBill) {
        val todayFormatted = AppDate.today().ddMmmYyyy()
        val snapshot = ClosedBillSnapshotEntity(
            monthKey = bill.month.toKey(),
            customerId = bill.customer.id,
            billNumber = formatBillNumber(bill.month, bill.customer.serialNumber),
            serialNumberSnapshot = bill.customer.serialNumber,
            customerName = bill.customer.name,
            customerAddress = bill.customer.address,
            customerMobile = bill.customer.mobile,
            ratePerJar = bill.ratePerJar,
            presentDays = bill.presentDays,
            absentDays = bill.absentDays,
            totalJars = bill.totalJars,
            currentMonthBill = bill.currentMonthBill,
            previousDue = bill.previousDue,
            totalPayable = bill.totalPayable,
            amountPaid = bill.amountPaid,
            balanceDue = bill.balanceDue,
            closedAtMillis = System.currentTimeMillis(),
            closedDateFormatted = todayFormatted,
            vendorName = normalizeVendorName(bill.customer.vendorName).ifEmpty { "Unassigned" }
        )
        snapshotDao.upsertSnapshot(snapshot)
    }

    suspend fun closeMonthForAll(bills: List<CustomerMonthlyBill>) {
        val todayFormatted = AppDate.today().ddMmmYyyy()
        val now = System.currentTimeMillis()
        database.withTransaction {
            val snapshots = bills.map { bill ->
                ClosedBillSnapshotEntity(
                    monthKey = bill.month.toKey(),
                    customerId = bill.customer.id,
                    billNumber = formatBillNumber(bill.month, bill.customer.serialNumber),
                    serialNumberSnapshot = bill.customer.serialNumber,
                    customerName = bill.customer.name,
                    customerAddress = bill.customer.address,
                    customerMobile = bill.customer.mobile,
                    ratePerJar = bill.ratePerJar,
                    presentDays = bill.presentDays,
                    absentDays = bill.absentDays,
                    totalJars = bill.totalJars,
                    currentMonthBill = bill.currentMonthBill,
                    previousDue = bill.previousDue,
                    totalPayable = bill.totalPayable,
                    amountPaid = bill.amountPaid,
                    balanceDue = bill.balanceDue,
                    closedAtMillis = now,
                    closedDateFormatted = todayFormatted,
                    vendorName = normalizeVendorName(bill.customer.vendorName).ifEmpty { "Unassigned" }
                )
            }
            snapshotDao.insertAll(snapshots)
        }
    }

    suspend fun reopenMonthForCustomer(month: AppMonth, customerId: Long) {
        snapshotDao.deleteSnapshot(month.toKey(), customerId)
    }

    suspend fun exportBackupJson(): String {
        val profile = profileDao.getProfileOnce() ?: BusinessProfileEntity()
        val customers = customerDao.getAllCustomersOnce()
        val attendance = attendanceDao.getAllAttendanceOnce()
        val payments = paymentDao.getAllPaymentsOnce()
        val snapshots = snapshotDao.getAllSnapshotsOnce()
        val collections = collectionDao.getAllCollectionsOnce()
        val expenses = expenseDao.getAllExpensesOnce()
        val checks = expenseCheckDao.getAllChecksOnce()

        val root = JSONObject()
        root.put("version", 3)
        root.put("exportedAt", System.currentTimeMillis())

        val profileObj = JSONObject().apply {
            put("firmName", profile.firmName)
            put("address", profile.address)
            put("phone", profile.phone)
            put("defaultRate", profile.defaultRate)
            put("logoBase64", profile.logoBytes?.let { Base64.encodeToString(it, Base64.NO_WRAP) } ?: JSONObject.NULL)
            put("stampBase64", profile.stampBytes?.let { Base64.encodeToString(it, Base64.NO_WRAP) } ?: JSONObject.NULL)
            put("upiId1", profile.upiId1)
            put("upiId2", profile.upiId2)
            put("upiQrBase64", profile.upiQrBytes?.let { Base64.encodeToString(it, Base64.NO_WRAP) } ?: JSONObject.NULL)
            put("expenseReminderEnabled", profile.expenseReminderEnabled)
            put("expenseReminderHour", profile.expenseReminderHour)
            put("expenseReminderMinute", profile.expenseReminderMinute)
        }
        root.put("profile", profileObj)

        val customersArr = JSONArray()
        customers.forEach { c ->
            customersArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("serialNumber", c.serialNumber)
                    put("name", c.name)
                    put("address", c.address)
                    put("mobile", c.mobile)
                    put("ratePerJar", c.ratePerJar)
                    put("openingDue", c.openingDue)
                    put("createdAt", c.createdAt)
                    put("vendorName", normalizeVendorName(c.vendorName).ifEmpty { "Unassigned" })
                }
            )
        }
        root.put("customers", customersArr)

        val attArr = JSONArray()
        attendance.forEach { a ->
            attArr.put(
                JSONObject().apply {
                    put("dateKey", a.dateKey)
                    put("customerId", a.customerId)
                    put("jars", a.jars)
                    put("updatedAt", a.updatedAt)
                }
            )
        }
        root.put("attendance", attArr)

        val payArr = JSONArray()
        payments.forEach { p ->
            payArr.put(
                JSONObject().apply {
                    put("monthKey", p.monthKey)
                    put("customerId", p.customerId)
                    put("amountPaid", p.amountPaid)
                    put("updatedAt", p.updatedAt)
                }
            )
        }
        root.put("payments", payArr)

        val snapArr = JSONArray()
        snapshots.forEach { s ->
            snapArr.put(
                JSONObject().apply {
                    put("monthKey", s.monthKey)
                    put("customerId", s.customerId)
                    put("billNumber", s.billNumber)
                    put("serialNumberSnapshot", s.serialNumberSnapshot)
                    put("customerName", s.customerName)
                    put("customerAddress", s.customerAddress)
                    put("customerMobile", s.customerMobile)
                    put("ratePerJar", s.ratePerJar)
                    put("presentDays", s.presentDays)
                    put("absentDays", s.absentDays)
                    put("totalJars", s.totalJars)
                    put("currentMonthBill", s.currentMonthBill)
                    put("previousDue", s.previousDue)
                    put("totalPayable", s.totalPayable)
                    put("amountPaid", s.amountPaid)
                    put("balanceDue", s.balanceDue)
                    put("closedAtMillis", s.closedAtMillis)
                    put("closedDateFormatted", s.closedDateFormatted)
                    put("vendorName", normalizeVendorName(s.vendorName).ifEmpty { "Unassigned" })
                }
            )
        }
        root.put("snapshots", snapArr)

        val collArr = JSONArray()
        collections.forEach { col ->
            collArr.put(
                JSONObject().apply {
                    put("customerId", col.customerId)
                    put("vendorName", normalizeVendorName(col.vendorName).ifEmpty { "Unassigned" })
                    put("date", col.date)
                    put("amount", col.amount)
                    put("paymentMode", if (col.paymentMode.equals("UPI", ignoreCase = true)) "UPI" else "CASH")
                    put("updatedAt", col.updatedAt)
                }
            )
        }
        root.put("dailyCollections", collArr)

        val expArr = JSONArray()
        expenses.forEach { e ->
            expArr.put(
                JSONObject().apply {
                    put("month", e.month)
                    put("date", e.date)
                    put("category", e.category)
                    put("amount", e.amount)
                    put("paymentMode", if (e.paymentMode.equals("UPI", ignoreCase = true)) "UPI" else "CASH")
                    put("note", e.note)
                    put("staffVendorName", e.staffVendorName ?: JSONObject.NULL)
                    put("createdAt", e.createdAt)
                }
            )
        }
        root.put("expenses", expArr)

        val chkArr = JSONArray()
        checks.forEach { chk ->
            chkArr.put(
                JSONObject().apply {
                    put("date", chk.date)
                    put("noExpenseConfirmed", chk.noExpenseConfirmed)
                    put("updatedAt", chk.updatedAt)
                }
            )
        }
        root.put("dailyExpenseChecks", chkArr)

        return root.toString(2)
    }

    suspend fun restoreBackupJson(jsonText: String): Result<Int> {
        return runCatching {
            val root = JSONObject(jsonText)
            val profileObj = root.optJSONObject("profile")
            val profile = if (profileObj != null) {
                val logoB64 = profileObj.optString("logoBase64", "").takeIf { it.isNotBlank() && it != "null" }
                val stampB64 = profileObj.optString("stampBase64", "").takeIf { it.isNotBlank() && it != "null" }
                val upiQrB64 = profileObj.optString("upiQrBase64", "").takeIf { it.isNotBlank() && it != "null" }
                BusinessProfileEntity(
                    id = 1,
                    firmName = profileObj.optString("firmName", "Aman Cooling").ifBlank { "Aman Cooling" },
                    address = profileObj.optString("address", ""),
                    phone = profileObj.optString("phone", ""),
                    defaultRate = profileObj.optInt("defaultRate", 25).coerceAtLeast(1),
                    logoBytes = logoB64?.let { Base64.decode(it, Base64.DEFAULT) },
                    stampBytes = stampB64?.let { Base64.decode(it, Base64.DEFAULT) },
                    upiId1 = profileObj.optString("upiId1", ""),
                    upiId2 = profileObj.optString("upiId2", ""),
                    upiQrBytes = upiQrB64?.let { Base64.decode(it, Base64.DEFAULT) },
                    expenseReminderEnabled = profileObj.optBoolean("expenseReminderEnabled", true),
                    expenseReminderHour = profileObj.optInt("expenseReminderHour", 19).coerceIn(0, 23),
                    expenseReminderMinute = profileObj.optInt("expenseReminderMinute", 0).coerceIn(0, 59)
                )
            } else {
                BusinessProfileEntity()
            }

            val customersArr = root.optJSONArray("customers") ?: JSONArray()
            val customers = mutableListOf<CustomerEntity>()
            for (i in 0 until customersArr.length()) {
                val o = customersArr.getJSONObject(i)
                customers.add(
                    CustomerEntity(
                        id = o.getLong("id"),
                        serialNumber = o.getInt("serialNumber"),
                        name = o.getString("name"),
                        address = o.optString("address", ""),
                        mobile = o.optString("mobile", ""),
                        ratePerJar = o.optInt("ratePerJar", 25).coerceAtLeast(1),
                        openingDue = o.optInt("openingDue", 0).coerceAtLeast(0),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        vendorName = normalizeVendorName(o.optString("vendorName", "Unassigned")).ifEmpty { "Unassigned" }
                    )
                )
            }
            val validIds = customers.map { it.id }.toSet()

            val attArr = root.optJSONArray("attendance") ?: JSONArray()
            val attendance = mutableListOf<AttendanceEntity>()
            for (i in 0 until attArr.length()) {
                val o = attArr.getJSONObject(i)
                val cid = o.getLong("customerId")
                if (cid in validIds) {
                    attendance.add(
                        AttendanceEntity(
                            dateKey = o.getString("dateKey"),
                            customerId = cid,
                            jars = o.getInt("jars").coerceAtLeast(0),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val payArr = root.optJSONArray("payments") ?: JSONArray()
            val payments = mutableListOf<MonthlyPaymentEntity>()
            for (i in 0 until payArr.length()) {
                val o = payArr.getJSONObject(i)
                val cid = o.getLong("customerId")
                if (cid in validIds) {
                    payments.add(
                        MonthlyPaymentEntity(
                            monthKey = o.getString("monthKey"),
                            customerId = cid,
                            amountPaid = o.getInt("amountPaid").coerceAtLeast(0),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val snapArr = root.optJSONArray("snapshots") ?: JSONArray()
            val snapshots = mutableListOf<ClosedBillSnapshotEntity>()
            for (i in 0 until snapArr.length()) {
                val o = snapArr.getJSONObject(i)
                val cid = o.getLong("customerId")
                if (cid in validIds) {
                    snapshots.add(
                        ClosedBillSnapshotEntity(
                            monthKey = o.getString("monthKey"),
                            customerId = cid,
                            billNumber = o.getString("billNumber"),
                            serialNumberSnapshot = o.getInt("serialNumberSnapshot"),
                            customerName = o.getString("customerName"),
                            customerAddress = o.optString("customerAddress", ""),
                            customerMobile = o.optString("customerMobile", ""),
                            ratePerJar = o.getInt("ratePerJar"),
                            presentDays = o.getInt("presentDays"),
                            absentDays = o.getInt("absentDays"),
                            totalJars = o.getInt("totalJars"),
                            currentMonthBill = o.getInt("currentMonthBill"),
                            previousDue = o.getInt("previousDue"),
                            totalPayable = o.getInt("totalPayable"),
                            amountPaid = o.getInt("amountPaid"),
                            balanceDue = o.getInt("balanceDue"),
                            closedAtMillis = o.optLong("closedAtMillis", System.currentTimeMillis()),
                            closedDateFormatted = o.optString("closedDateFormatted", ""),
                            vendorName = normalizeVendorName(o.optString("vendorName", "Unassigned")).ifEmpty { "Unassigned" }
                        )
                    )
                }
            }

            val collArr = root.optJSONArray("dailyCollections") ?: JSONArray()
            val collections = mutableListOf<DailyCollectionEntity>()
            for (i in 0 until collArr.length()) {
                val o = collArr.getJSONObject(i)
                val cid = o.getLong("customerId")
                if (cid in validIds) {
                    val mode = if (o.optString("paymentMode", "CASH").equals("UPI", ignoreCase = true)) "UPI" else "CASH"
                    collections.add(
                        DailyCollectionEntity(
                            customerId = cid,
                            vendorName = normalizeVendorName(o.optString("vendorName", "Unassigned")).ifEmpty { "Unassigned" },
                            date = o.getString("date"),
                            amount = o.optInt("amount", 0).coerceAtLeast(0),
                            paymentMode = mode,
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val expArr = root.optJSONArray("expenses") ?: JSONArray()
            val expenses = mutableListOf<ExpenseEntryEntity>()
            for (i in 0 until expArr.length()) {
                val o = expArr.getJSONObject(i)
                val cat = ExpenseCategory.fromKey(o.optString("category", "EXTRA"))
                val mode = if (o.optString("paymentMode", "CASH").equals("UPI", ignoreCase = true)) "UPI" else "CASH"
                val staffRaw = o.optString("staffVendorName", "").takeIf { it.isNotBlank() && it != "null" }
                val dateStr = o.getString("date")
                val monthStr = o.optString("month", dateStr.take(7))
                expenses.add(
                    ExpenseEntryEntity(
                        month = monthStr,
                        date = dateStr,
                        category = cat.key,
                        amount = o.optDouble("amount", 0.0).coerceAtLeast(0.0),
                        paymentMode = mode,
                        note = o.optString("note", ""),
                        staffVendorName = if (cat == ExpenseCategory.STAFF) staffRaw else null,
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            val chkArr = root.optJSONArray("dailyExpenseChecks") ?: JSONArray()
            val checks = mutableListOf<DailyExpenseCheckEntity>()
            for (i in 0 until chkArr.length()) {
                val o = chkArr.getJSONObject(i)
                checks.add(
                    DailyExpenseCheckEntity(
                        date = o.getString("date"),
                        noExpenseConfirmed = o.optBoolean("noExpenseConfirmed", true),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            database.withTransaction {
                expenseCheckDao.deleteAllChecks()
                expenseDao.deleteAllExpenses()
                collectionDao.deleteAllCollections()
                snapshotDao.deleteAllSnapshots()
                paymentDao.deleteAllPayments()
                attendanceDao.deleteAllAttendance()
                customerDao.deleteAllCustomers()

                profileDao.upsertProfile(profile)
                if (customers.isNotEmpty()) customerDao.insertCustomers(customers)
                if (attendance.isNotEmpty()) attendanceDao.insertAll(attendance)
                if (payments.isNotEmpty()) paymentDao.insertAll(payments)
                if (snapshots.isNotEmpty()) snapshotDao.insertAll(snapshots)
                if (collections.isNotEmpty()) collectionDao.insertAll(collections)
                if (expenses.isNotEmpty()) expenseDao.insertAll(expenses)
                if (checks.isNotEmpty()) expenseCheckDao.insertAll(checks)
            }
            customers.size
        }
    }

    suspend fun resetAllData() {
        database.withTransaction {
            expenseCheckDao.deleteAllChecks()
            expenseDao.deleteAllExpenses()
            collectionDao.deleteAllCollections()
            snapshotDao.deleteAllSnapshots()
            paymentDao.deleteAllPayments()
            attendanceDao.deleteAllAttendance()
            customerDao.deleteAllCustomers()
            profileDao.upsertProfile(BusinessProfileEntity())
        }
    }

    companion object {
        fun calculateMonthlyBills(
            month: AppMonth,
            customers: List<CustomerEntity>,
            allAttendance: List<AttendanceEntity>,
            allPayments: List<MonthlyPaymentEntity>,
            allSnapshots: List<ClosedBillSnapshotEntity>,
            allCollections: List<DailyCollectionEntity> = emptyList()
        ): List<CustomerMonthlyBill> {
            val targetMonthKey = month.toKey()
            val attendanceByCustMonth = allAttendance.groupBy { it.customerId to it.dateKey.take(7) }
            val collectionsByCustMonth = allCollections.groupBy { it.customerId to it.date.take(7) }
            val paymentsByCustMonth = allPayments.associateBy { it.customerId to it.monthKey }
            val snapshotsByCustMonth = allSnapshots.associateBy { it.customerId to it.monthKey }

            return customers.map { customer ->
                val createdMonth = AppDate.fromEpochMillis(customer.createdAt).toMonth()
                val earliestAttMonth = allAttendance
                    .asSequence()
                    .filter { it.customerId == customer.id }
                    .mapNotNull { AppMonth.fromKey(it.dateKey.take(7)) }
                    .minOrNull()
                val earliestCollMonth = allCollections
                    .asSequence()
                    .filter { it.customerId == customer.id }
                    .mapNotNull { AppMonth.fromKey(it.date.take(7)) }
                    .minOrNull()
                val earliestPayMonth = allPayments
                    .asSequence()
                    .filter { it.customerId == customer.id }
                    .mapNotNull { AppMonth.fromKey(it.monthKey) }
                    .minOrNull()
                val earliestSnapMonth = allSnapshots
                    .asSequence()
                    .filter { it.customerId == customer.id }
                    .mapNotNull { AppMonth.fromKey(it.monthKey) }
                    .minOrNull()

                val startMonth = listOfNotNull(
                    createdMonth,
                    earliestAttMonth,
                    earliestCollMonth,
                    earliestPayMonth,
                    earliestSnapMonth
                ).minOrNull() ?: createdMonth

                var previousDue = 0
                if (month >= startMonth) {
                    var runningBalance = customer.openingDue.coerceAtLeast(0)
                    var cursor = startMonth
                    while (cursor < month) {
                        val cKey = cursor.toKey()
                        val snap = snapshotsByCustMonth[customer.id to cKey]
                        val pay = paymentsByCustMonth[customer.id to cKey]?.amountPaid
                        val dailyColl = collectionsByCustMonth[customer.id to cKey].orEmpty().sumOf { it.amount }
                        if (snap != null) {
                            val effectivePaid = if (pay != null || dailyColl > 0) {
                                (pay ?: 0) + dailyColl
                            } else {
                                snap.amountPaid
                            }
                            runningBalance = runningBalance + snap.currentMonthBill - effectivePaid
                        } else {
                            val entries = attendanceByCustMonth[customer.id to cKey].orEmpty()
                            val jars = entries.sumOf { it.jars }
                            val billAmt = jars * customer.ratePerJar
                            val paidAmt = (pay ?: 0) + dailyColl
                            runningBalance = runningBalance + billAmt - paidAmt
                        }
                        cursor = cursor.next()
                    }
                    previousDue = runningBalance
                }

                val targetSnap = snapshotsByCustMonth[customer.id to targetMonthKey]
                val targetPayment = paymentsByCustMonth[customer.id to targetMonthKey]?.amountPaid
                val targetDailyColl = collectionsByCustMonth[customer.id to targetMonthKey].orEmpty().sumOf { it.amount }

                if (targetSnap != null) {
                    val effectiveManual = targetPayment ?: (targetSnap.amountPaid - targetDailyColl).coerceAtLeast(0)
                    val totalPaid = if (targetPayment != null || targetDailyColl > 0) {
                        (targetPayment ?: 0) + targetDailyColl
                    } else {
                        targetSnap.amountPaid
                    }
                    val totalPayable = targetSnap.currentMonthBill + previousDue
                    val balanceDue = totalPayable - totalPaid // signed: negative = Advance Credit
                    CustomerMonthlyBill(
                        customer = customer,
                        month = month,
                        presentDays = targetSnap.presentDays,
                        absentDays = targetSnap.absentDays,
                        totalJars = targetSnap.totalJars,
                        ratePerJar = targetSnap.ratePerJar,
                        currentMonthBill = targetSnap.currentMonthBill,
                        previousDue = previousDue,
                        totalPayable = totalPayable,
                        amountPaid = totalPaid,
                        balanceDue = balanceDue,
                        isClosed = true,
                        closedSnapshot = targetSnap.copy(
                            previousDue = previousDue,
                            totalPayable = totalPayable,
                            amountPaid = totalPaid,
                            balanceDue = balanceDue
                        ),
                        dailyCollectionsTotal = targetDailyColl,
                        manualPaid = effectiveManual
                    )
                } else {
                    val entries = attendanceByCustMonth[customer.id to targetMonthKey].orEmpty()
                    val presentDays = entries.count { it.jars > 0 }
                    val absentDays = entries.count { it.jars == 0 }
                    val totalJars = entries.sumOf { it.jars }
                    val currentMonthBill = totalJars * customer.ratePerJar
                    val totalPayable = currentMonthBill + previousDue
                    val manualPaid = targetPayment ?: 0
                    val totalPaid = manualPaid + targetDailyColl
                    val balanceDue = totalPayable - totalPaid // signed: negative = Advance Credit
                    CustomerMonthlyBill(
                        customer = customer,
                        month = month,
                        presentDays = presentDays,
                        absentDays = absentDays,
                        totalJars = totalJars,
                        ratePerJar = customer.ratePerJar,
                        currentMonthBill = currentMonthBill,
                        previousDue = previousDue,
                        totalPayable = totalPayable,
                        amountPaid = totalPaid,
                        balanceDue = balanceDue,
                        isClosed = false,
                        closedSnapshot = null,
                        dailyCollectionsTotal = targetDailyColl,
                        manualPaid = manualPaid
                    )
                }
            }
        }

        fun generateMonthCsv(
            month: AppMonth,
            bills: List<CustomerMonthlyBill>
        ): String {
            val sb = StringBuilder()
            sb.appendLine("Month,Sl No,Bill No,Customer Name,Vendor,Address,Mobile,Present Days,Absent Days,Total Jars,Rate Per Jar,Current Month Bill,Previous Balance,Total Payable,Amount Paid,Balance Due,Status")
            bills.forEach { b ->
                sb.appendLine(
                    listOf(
                        csvEscape(month.displayTitle()),
                        b.customer.serialNumber.toString(),
                        csvEscape(b.billNumber),
                        csvEscape(b.customer.name),
                        csvEscape(normalizeVendorName(b.customer.vendorName).ifEmpty { "Unassigned" }),
                        csvEscape(b.customer.address),
                        csvEscape(b.customer.mobile),
                        b.presentDays.toString(),
                        b.absentDays.toString(),
                        b.totalJars.toString(),
                        b.ratePerJar.toString(),
                        b.currentMonthBill.toString(),
                        b.previousDue.toString(),
                        b.totalPayable.toString(),
                        b.amountPaid.toString(),
                        b.balanceDue.toString(),
                        if (b.isClosed) "CLOSED" else "OPEN"
                    ).joinToString(",")
                )
            }
            return sb.toString()
        }

        private fun csvEscape(value: String): String {
            val escaped = value.replace("\"", "\"\"")
            return "\"$escaped\""
        }
    }
}
