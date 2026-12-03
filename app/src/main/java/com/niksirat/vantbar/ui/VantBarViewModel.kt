package com.niksirat.vantbar.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.niksirat.vantbar.data.BackupSerializer
import com.niksirat.vantbar.data.BackupSnapshot
import com.niksirat.vantbar.data.VantBarRepository
import com.niksirat.vantbar.data.local.CustomerEntity
import com.niksirat.vantbar.data.local.DebtPaymentEntity
import com.niksirat.vantbar.data.local.ExpenseEntity
import com.niksirat.vantbar.data.local.OrderEntity
import com.niksirat.vantbar.data.local.VantBarDatabase
import com.niksirat.vantbar.data.model.ExpenseCategory
import com.niksirat.vantbar.data.model.MapAppPreference
import com.niksirat.vantbar.data.model.OrderStatus
import com.niksirat.vantbar.data.model.PaymentMethod
import com.niksirat.vantbar.data.model.ThemeMode
import com.niksirat.vantbar.data.prefs.AppPreferencesRepository
import com.niksirat.vantbar.data.prefs.UserPreferences
import com.niksirat.vantbar.domain.AnalyticsCalculator
import com.niksirat.vantbar.domain.CustomerDebtGroup
import com.niksirat.vantbar.domain.DaySummary
import com.niksirat.vantbar.domain.FinancialReport
import com.niksirat.vantbar.notifications.PickupReminderScheduler
import com.niksirat.vantbar.util.JalaliCalendar
import com.niksirat.vantbar.util.JalaliDate
import com.niksirat.vantbar.util.PersianFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab(val labelFa: String) {
    TODAY("امروز"),
    ORDERS("سفارش‌ها"),
    DEBTS("طلب‌ها"),
    REPORTS("گزارش‌ها"),
    MORE("بیشتر")
}

enum class ReportPeriod(val labelFa: String) {
    WEEKLY("هفتگی"),
    MONTHLY("ماهانه")
}

sealed class ActiveOverlay {
    data object None : ActiveOverlay()
    data class OrderDetail(val orderId: Long) : ActiveOverlay()
    data class OrderForm(
        val editingOrderId: Long? = null,
        val prefillCustomer: CustomerEntity? = null,
        val defaultDate: JalaliDate = JalaliCalendar.today()
    ) : ActiveOverlay()
    data object CustomerDirectory : ActiveOverlay()
}

data class VantBarUiState(
    val selectedTab: MainTab = MainTab.TODAY,
    val overlay: ActiveOverlay = ActiveOverlay.None,
    val selectedTodayDate: JalaliDate = JalaliCalendar.today(),
    val orders: List<OrderEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val debtPayments: List<DebtPaymentEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val ordersSearchQuery: String = "",
    val ordersStatusFilter: OrderStatus? = null,
    val ordersDateFilter: JalaliDate? = null,
    val reportPeriod: ReportPeriod = ReportPeriod.WEEKLY,
    val reportMonthYear: Pair<Int, Int> = JalaliCalendar.today().let { it.year to it.month },
    val pendingRestorePreview: BackupSnapshot? = null
) {
    val activeDayKeys: Set<String>
        get() = orders.map { it.dayKey }.toSet()

    val selectedDayOrders: List<OrderEntity>
        get() = orders
            .filter { it.dayKey == selectedTodayDate.dayKey }
            .sortedWith(
                compareBy<OrderEntity> {
                    when (it.orderStatus) {
                        OrderStatus.EN_ROUTE_PICKUP -> 0
                        OrderStatus.LOADED -> 1
                        OrderStatus.PENDING -> 2
                        OrderStatus.DELIVERED -> 3
                        OrderStatus.CANCELLED -> 4
                    }
                }.thenBy { it.scheduledAtMillis }
            )

    val selectedDaySummary: DaySummary
        get() = AnalyticsCalculator.calculateDaySummary(selectedTodayDate, orders, expenses)

    val filteredOrders: List<OrderEntity>
        get() {
            val q = ordersSearchQuery.trim()
            val qLatin = PersianFormat.toLatinDigits(q)
            return orders.filter { o ->
                val matchesStatus = ordersStatusFilter == null || o.orderStatus == ordersStatusFilter
                val matchesDate = ordersDateFilter == null || o.dayKey == ordersDateFilter.dayKey
                val matchesQuery = q.isEmpty() ||
                    o.customerName.contains(q, ignoreCase = true) ||
                    o.customerPhone.contains(qLatin) ||
                    o.originAddress.contains(q, ignoreCase = true) ||
                    o.destinationAddress.contains(q, ignoreCase = true) ||
                    o.cargoDescription.contains(q, ignoreCase = true)
                matchesStatus && matchesDate && matchesQuery
            }
        }

    val customerDebtGroups: List<CustomerDebtGroup>
        get() = AnalyticsCalculator.calculateCustomerDebts(orders, debtPayments)

    val totalOutstandingDebt: Long
        get() = customerDebtGroups.sumOf { it.totalDebt }

    val currentReport: FinancialReport
        get() = when (reportPeriod) {
            ReportPeriod.WEEKLY -> AnalyticsCalculator.calculateWeeklyReport(
                endDate = JalaliCalendar.today(),
                allOrders = orders,
                allExpenses = expenses
            )
            ReportPeriod.MONTHLY -> AnalyticsCalculator.calculateMonthlyReport(
                year = reportMonthYear.first,
                month = reportMonthYear.second,
                allOrders = orders,
                allExpenses = expenses
            )
        }
}

class VantBarViewModel(application: Application) : AndroidViewModel(application) {

    private val db = VantBarDatabase.getInstance(application)
    private val repository = VantBarRepository(db)
    private val prefsRepo = AppPreferencesRepository(application)

    private val _navState = MutableStateFlow(NavInternalState())
    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            val initialOrders = repository.ordersFlow.first()
            PickupReminderScheduler.rescheduleAllUpcoming(getApplication(), initialOrders)
        }
    }

    val uiState: StateFlow<VantBarUiState> = combine(
        repository.ordersFlow,
        repository.customersFlow,
        repository.expensesFlow,
        repository.debtPaymentsFlow,
        prefsRepo.preferencesFlow,
        _navState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val orders = values[0] as List<OrderEntity>
        @Suppress("UNCHECKED_CAST")
        val customers = values[1] as List<CustomerEntity>
        @Suppress("UNCHECKED_CAST")
        val expenses = values[2] as List<ExpenseEntity>
        @Suppress("UNCHECKED_CAST")
        val payments = values[3] as List<DebtPaymentEntity>
        val prefs = values[4] as UserPreferences
        val nav = values[5] as NavInternalState

        VantBarUiState(
            selectedTab = nav.selectedTab,
            overlay = nav.overlay,
            selectedTodayDate = nav.selectedTodayDate,
            orders = orders,
            customers = customers,
            expenses = expenses,
            debtPayments = payments,
            preferences = prefs,
            ordersSearchQuery = nav.ordersSearchQuery,
            ordersStatusFilter = nav.ordersStatusFilter,
            ordersDateFilter = nav.ordersDateFilter,
            reportPeriod = nav.reportPeriod,
            reportMonthYear = nav.reportMonthYear,
            pendingRestorePreview = nav.pendingRestorePreview
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VantBarUiState()
    )

    private data class NavInternalState(
        val selectedTab: MainTab = MainTab.TODAY,
        val overlay: ActiveOverlay = ActiveOverlay.None,
        val selectedTodayDate: JalaliDate = JalaliCalendar.today(),
        val ordersSearchQuery: String = "",
        val ordersStatusFilter: OrderStatus? = null,
        val ordersDateFilter: JalaliDate? = null,
        val reportPeriod: ReportPeriod = ReportPeriod.WEEKLY,
        val reportMonthYear: Pair<Int, Int> = JalaliCalendar.today().let { it.year to it.month },
        val pendingRestorePreview: BackupSnapshot? = null
    )

    fun selectTab(tab: MainTab) {
        _navState.value = _navState.value.copy(selectedTab = tab, overlay = ActiveOverlay.None)
    }

    fun openNewOrderForm(prefillCustomer: CustomerEntity? = null) {
        val defaultDate = if (_navState.value.selectedTab == MainTab.TODAY) {
            _navState.value.selectedTodayDate
        } else {
            JalaliCalendar.today()
        }
        _navState.value = _navState.value.copy(
            overlay = ActiveOverlay.OrderForm(
                editingOrderId = null,
                prefillCustomer = prefillCustomer,
                defaultDate = defaultDate
            )
        )
    }

    fun openEditOrderForm(orderId: Long) {
        _navState.value = _navState.value.copy(
            overlay = ActiveOverlay.OrderForm(editingOrderId = orderId)
        )
    }

    fun openOrderDetail(orderId: Long) {
        _navState.value = _navState.value.copy(
            overlay = ActiveOverlay.OrderDetail(orderId = orderId)
        )
    }

    fun openCustomerDirectory() {
        _navState.value = _navState.value.copy(overlay = ActiveOverlay.CustomerDirectory)
    }

    fun closeOverlay() {
        _navState.value = _navState.value.copy(overlay = ActiveOverlay.None)
    }

    fun selectTodayDate(date: JalaliDate) {
        _navState.value = _navState.value.copy(selectedTodayDate = date)
    }

    fun shiftTodayDate(deltaDays: Int) {
        val current = _navState.value.selectedTodayDate
        _navState.value = _navState.value.copy(
            selectedTodayDate = JalaliCalendar.addDays(current, deltaDays)
        )
    }

    fun setOrdersSearch(query: String) {
        _navState.value = _navState.value.copy(ordersSearchQuery = query)
    }

    fun setOrdersStatusFilter(status: OrderStatus?) {
        _navState.value = _navState.value.copy(ordersStatusFilter = status)
    }

    fun setOrdersDateFilter(date: JalaliDate?) {
        _navState.value = _navState.value.copy(ordersDateFilter = date)
    }

    fun setReportPeriod(period: ReportPeriod) {
        _navState.value = _navState.value.copy(reportPeriod = period)
    }

    fun shiftReportMonth(delta: Int) {
        val (y, m) = _navState.value.reportMonthYear
        var newM = m + delta
        var newY = y
        while (newM > 12) {
            newM -= 12
            newY += 1
        }
        while (newM < 1) {
            newM += 12
            newY -= 1
        }
        _navState.value = _navState.value.copy(reportMonthYear = newY to newM)
    }

    fun saveOrder(order: OrderEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val savedId = repository.saveOrder(order)
            val savedOrder = order.copy(id = savedId)
            PickupReminderScheduler.scheduleForOrder(getApplication(), savedOrder)
            _navState.value = _navState.value.copy(overlay = ActiveOverlay.None)
            _snackbarEvents.tryEmit(if (order.id == 0L) "سفارش با موفقیت ثبت شد" else "تغییرات سفارش ذخیره شد")
            onSaved(savedId)
        }
    }

    fun updateOrderStatus(orderId: Long, newStatus: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, newStatus)
            if (newStatus == OrderStatus.DELIVERED || newStatus == OrderStatus.CANCELLED) {
                PickupReminderScheduler.cancelForOrder(getApplication(), orderId)
            }
            _snackbarEvents.tryEmit("وضعیت به «${newStatus.labelFa}» تغییر کرد")
        }
    }

    fun deleteOrder(orderId: Long) {
        viewModelScope.launch {
            PickupReminderScheduler.cancelForOrder(getApplication(), orderId)
            repository.deleteOrder(orderId)
            if ((_navState.value.overlay as? ActiveOverlay.OrderDetail)?.orderId == orderId) {
                _navState.value = _navState.value.copy(overlay = ActiveOverlay.None)
            }
            _snackbarEvents.tryEmit("سفارش حذف شد")
        }
    }

    fun settleSingleOrderDebt(
        orderId: Long,
        amount: Long,
        method: PaymentMethod,
        note: String
    ) {
        viewModelScope.launch {
            repository.settleSingleOrderDebt(orderId, amount, method, note)
            _snackbarEvents.tryEmit("پرداخت ${PersianFormat.formatToman(amount)} ثبت شد")
        }
    }

    fun settleCustomerDebts(
        customerGroupKey: String,
        amount: Long,
        method: PaymentMethod,
        note: String
    ) {
        viewModelScope.launch {
            repository.settleCustomerDebts(customerGroupKey, amount, method, note)
            _snackbarEvents.tryEmit("تسویه ${PersianFormat.formatToman(amount)} ثبت شد")
        }
    }

    fun addExpense(
        dayKey: String,
        category: ExpenseCategory,
        amount: Long,
        title: String,
        note: String
    ) {
        viewModelScope.launch {
            repository.addExpense(
                ExpenseEntity(
                    dayKey = dayKey,
                    timestampMillis = System.currentTimeMillis(),
                    category = category.name,
                    amount = amount,
                    title = title.trim().ifBlank { category.labelFa },
                    note = note.trim()
                )
            )
            _snackbarEvents.tryEmit("هزینه ${PersianFormat.formatToman(amount)} ثبت شد")
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.deleteExpense(id)
            _snackbarEvents.tryEmit("هزینه حذف شد")
        }
    }

    fun deleteCustomer(phone: String) {
        viewModelScope.launch {
            repository.deleteCustomer(phone)
            _snackbarEvents.tryEmit("مشتری از حافظه حذف شد")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setDefaultReminderMinutes(minutes: Int) {
        viewModelScope.launch { prefsRepo.setDefaultReminderMinutes(minutes) }
    }

    fun setDriverProfile(name: String, plate: String) {
        viewModelScope.launch {
            prefsRepo.setDriverProfile(name, plate)
            _snackbarEvents.tryEmit("مشخصات راننده ذخیره شد")
        }
    }

    fun setPreferredMapApp(pref: MapAppPreference) {
        viewModelScope.launch { prefsRepo.setPreferredMapApp(pref) }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val snapshot = repository.getSnapshot()
                    val json = BackupSerializer.toJson(snapshot)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("دسترسی به فایل ممکن نشد")
                    snapshot
                }
            }
            result.onSuccess { snap ->
                _snackbarEvents.tryEmit(
                    "فایل پشتیبان ذخیره شد (${PersianFormat.toPersianDigits(snap.orders.size.toString())} سفارش)"
                )
            }.onFailure {
                _snackbarEvents.tryEmit("خطا در ذخیره فایل پشتیبان")
            }
        }
    }

    fun previewBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = getApplication<Application>().contentResolver
                        .openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("فایل قابل خواندن نیست")
                    BackupSerializer.fromJson(text).getOrThrow()
                }
            }
            result.onSuccess { snapshot ->
                _navState.value = _navState.value.copy(pendingRestorePreview = snapshot)
            }.onFailure {
                _snackbarEvents.tryEmit("فایل پشتیبان معتبر نیست")
            }
        }
    }

    fun dismissRestorePreview() {
        _navState.value = _navState.value.copy(pendingRestorePreview = null)
    }

    fun confirmRestore(replaceExisting: Boolean) {
        val snapshot = _navState.value.pendingRestorePreview ?: return
        viewModelScope.launch {
            repository.restoreSnapshot(snapshot, replaceExisting)
            val allOrders = repository.getSnapshot().orders
            PickupReminderScheduler.rescheduleAllUpcoming(getApplication(), allOrders)
            _navState.value = _navState.value.copy(pendingRestorePreview = null)
            _snackbarEvents.tryEmit("اطلاعات پشتیبان با موفقیت بازیابی شد")
        }
    }

    fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }
}
