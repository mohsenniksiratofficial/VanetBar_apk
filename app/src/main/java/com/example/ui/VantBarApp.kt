package com.example.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.OrderEntity
import com.example.data.model.MapAppPreference
import com.example.ui.components.AddExpenseSheet
import com.example.ui.components.MapChooserBottomSheet
import com.example.ui.screens.CustomerDirectoryScreen
import com.example.ui.screens.DebtsScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.screens.OrderFormScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.VantBarTheme
import com.example.util.ExternalIntents
import com.example.util.NavigationLeg
import com.example.util.PersianFormat
import kotlinx.coroutines.launch

@Composable
fun VantBarApp(
    viewModel: VantBarViewModel,
    initialOrderIdFromNotification: Long? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var mapChooserTarget by remember { mutableStateOf<Pair<OrderEntity, NavigationLeg>?>(null) }
    var showAddExpenseSheet by remember { mutableStateOf(false) }
    var lastBackPressTime by remember { mutableLongStateOf(0L) }

    LaunchedEffect(initialOrderIdFromNotification) {
        if (initialOrderIdFromNotification != null && initialOrderIdFromNotification > 0L) {
            viewModel.openOrderDetail(initialOrderIdFromNotification)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    fun handleMapRequest(order: OrderEntity, leg: NavigationLeg) {
        val pref = uiState.preferences.preferredMapApp
        if (pref == MapAppPreference.ASK) {
            mapChooserTarget = order to leg
        } else {
            val addr = if (leg == NavigationLeg.ORIGIN) order.originAddress else order.destinationAddress
            ExternalIntents.launchNavigation(context, addr, pref)
        }
    }

    // Hardware Back Button Hierarchy:
    // 1. Close open sheets -> 2. Close full-screen overlays (handled in overlays) ->
    // 3. Return to Today tab -> 4. Double-press within 2s on Today tab to exit.
    BackHandler(enabled = uiState.overlay is ActiveOverlay.None) {
        when {
            mapChooserTarget != null -> mapChooserTarget = null
            showAddExpenseSheet -> showAddExpenseSheet = false
            uiState.pendingRestorePreview != null -> viewModel.dismissRestorePreview()
            uiState.selectedTab != MainTab.TODAY -> viewModel.selectTab(MainTab.TODAY)
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressTime < 2_000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressTime = now
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = "برای خروج دوباره بزن",
                            duration = SnackbarDuration.Short
                        )
                    }
                }
            }
        }
    }

    VantBarTheme(themeMode = uiState.preferences.themeMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = uiState.overlay,
                transitionSpec = {
                    (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 16 }) togetherWith
                        (fadeOut(tween(150)) + slideOutVertically(tween(150)) { it / 20 })
                },
                label = "overlay_transition"
            ) { activeOverlay ->
                when (activeOverlay) {
                    is ActiveOverlay.OrderForm -> {
                        val editingOrder = activeOverlay.editingOrderId?.let { id ->
                            uiState.orders.find { it.id == id }
                        }
                        OrderFormScreen(
                            existingOrder = editingOrder,
                            prefillCustomer = activeOverlay.prefillCustomer,
                            defaultDate = activeOverlay.defaultDate,
                            defaultReminderMinutes = uiState.preferences.defaultReminderMinutes,
                            customers = uiState.customers,
                            activeDayKeys = uiState.activeDayKeys,
                            onSave = { order -> viewModel.saveOrder(order) },
                            onClose = { viewModel.closeOverlay() }
                        )
                    }

                    is ActiveOverlay.OrderDetail -> {
                        val order = uiState.orders.find { it.id == activeOverlay.orderId }
                        if (order == null) {
                            LaunchedEffect(activeOverlay.orderId) { viewModel.closeOverlay() }
                        } else {
                            OrderDetailScreen(
                                order = order,
                                preferences = uiState.preferences,
                                onUpdateStatus = { st -> viewModel.updateOrderStatus(order.id, st) },
                                onSettleDebt = { amt, method, note ->
                                    viewModel.settleSingleOrderDebt(order.id, amt, method, note)
                                },
                                onEdit = { viewModel.openEditOrderForm(order.id) },
                                onDelete = { viewModel.deleteOrder(order.id) },
                                onOpenMapChooser = { leg -> mapChooserTarget = order to leg },
                                onBack = { viewModel.closeOverlay() }
                            )
                        }
                    }

                    ActiveOverlay.CustomerDirectory -> {
                        CustomerDirectoryScreen(
                            customers = uiState.customers,
                            onStartOrderForCustomer = { c -> viewModel.openNewOrderForm(prefillCustomer = c) },
                            onDeleteCustomer = { phone -> viewModel.deleteCustomer(phone) },
                            onBack = { viewModel.closeOverlay() }
                        )
                    }

                    ActiveOverlay.None -> {
                        MainTabShell(
                            uiState = uiState,
                            snackbarHostState = snackbarHostState,
                            onSelectTab = viewModel::selectTab,
                            onOpenNewOrder = { viewModel.openNewOrderForm() },
                            onOpenOrderDetail = viewModel::openOrderDetail,
                            onShiftTodayDate = viewModel::shiftTodayDate,
                            onSelectTodayDate = viewModel::selectTodayDate,
                            onAdvanceStatus = viewModel::updateOrderStatus,
                            onOpenAddExpense = { showAddExpenseSheet = true },
                            onOpenMapChooser = ::handleMapRequest,
                            onToggleTheme = viewModel::setThemeMode,
                            onOrdersSearch = viewModel::setOrdersSearch,
                            onOrdersStatusFilter = viewModel::setOrdersStatusFilter,
                            onOrdersDateFilter = viewModel::setOrdersDateFilter,
                            onSettleCustomer = viewModel::settleCustomerDebts,
                            onSelectReportPeriod = viewModel::setReportPeriod,
                            onShiftReportMonth = viewModel::shiftReportMonth,
                            onDeleteExpense = viewModel::deleteExpense,
                            onSetPreferredMapApp = viewModel::setPreferredMapApp,
                            onSetDefaultReminder = viewModel::setDefaultReminderMinutes,
                            onSaveDriverProfile = viewModel::setDriverProfile,
                            onOpenCustomerDirectory = viewModel::openCustomerDirectory,
                            onExportBackup = viewModel::exportBackupToUri,
                            onImportBackup = viewModel::previewBackupFromUri,
                            onEmitMessage = viewModel::emitMessage
                        )
                    }
                }
            }

            // Global Map App Chooser Sheet (2-leg Balad / Google Maps / Waze)
            mapChooserTarget?.let { (order, leg) ->
                MapChooserBottomSheet(
                    order = order,
                    initialLeg = leg,
                    preferredMapApp = uiState.preferences.preferredMapApp,
                    onDismiss = { mapChooserTarget = null }
                )
            }

            // Global Add Expense Sheet
            if (showAddExpenseSheet) {
                AddExpenseSheet(
                    defaultDate = uiState.selectedTodayDate,
                    onSave = { dayKey, cat, amt, title, note ->
                        viewModel.addExpense(dayKey, cat, amt, title, note)
                    },
                    onDismiss = { showAddExpenseSheet = false }
                )
            }

            // Backup Restore Preview & Confirmation Dialog
            uiState.pendingRestorePreview?.let { preview ->
                AlertDialog(
                    onDismissRequest = { viewModel.dismissRestorePreview() },
                    title = { Text("بازیابی فایل پشتیبان") },
                    text = {
                        Column {
                            Text("محتوای فایل انتخاب‌شده:")
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("• ${PersianFormat.toPersianDigits(preview.orders.size.toString())} سفارش")
                            Text("• ${PersianFormat.toPersianDigits(preview.customers.size.toString())} مشتری")
                            Text("• ${PersianFormat.toPersianDigits(preview.expenses.size.toString())} هزینه")
                            Text("• ${PersianFormat.toPersianDigits(preview.debtPayments.size.toString())} سند تسویه")
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "می‌خواهید اطلاعات جدید به داده‌های فعلی اضافه شود یا جایگزین کل حافظه شود؟",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { viewModel.confirmRestore(replaceExisting = true) }) {
                            Text("جایگزینی کامل", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    dismissButton = {
                        Row {
                            TextButton(onClick = { viewModel.dismissRestorePreview() }) {
                                Text("انصراف")
                            }
                            TextButton(onClick = { viewModel.confirmRestore(replaceExisting = false) }) {
                                Text("ادغام با فعلی")
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MainTabShell(
    uiState: VantBarUiState,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (MainTab) -> Unit,
    onOpenNewOrder: () -> Unit,
    onOpenOrderDetail: (Long) -> Unit,
    onShiftTodayDate: (Int) -> Unit,
    onSelectTodayDate: (com.example.util.JalaliDate) -> Unit,
    onAdvanceStatus: (Long, com.example.data.model.OrderStatus) -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenMapChooser: (OrderEntity, NavigationLeg) -> Unit,
    onToggleTheme: (com.example.data.model.ThemeMode) -> Unit,
    onOrdersSearch: (String) -> Unit,
    onOrdersStatusFilter: (com.example.data.model.OrderStatus?) -> Unit,
    onOrdersDateFilter: (com.example.util.JalaliDate?) -> Unit,
    onSettleCustomer: (String, Long, com.example.data.model.PaymentMethod, String) -> Unit,
    onSelectReportPeriod: (ReportPeriod) -> Unit,
    onShiftReportMonth: (Int) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onSetPreferredMapApp: (MapAppPreference) -> Unit,
    onSetDefaultReminder: (Int) -> Unit,
    onSaveDriverProfile: (String, String) -> Unit,
    onOpenCustomerDirectory: () -> Unit,
    onExportBackup: (android.net.Uri) -> Unit,
    onImportBackup: (android.net.Uri) -> Unit,
    onEmitMessage: (String) -> Unit
) {
    val showFab = uiState.selectedTab == MainTab.TODAY || uiState.selectedTab == MainTab.ORDERS
    val debtCount = uiState.customerDebtGroups.size

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (showFab) {
                    ExtendedFloatingActionButton(
                        onClick = onOpenNewOrder,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = {
                            Text(
                                text = "ثبت سفارش",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        },
                        modifier = Modifier.testTag("fab_new_order")
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    TabIconWithOptionalBadge(
                                        tab = tab,
                                        selected = selected,
                                        debtCount = debtCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.labelFa,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        MainTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    TabIconWithOptionalBadge(
                                        tab = tab,
                                        selected = selected,
                                        debtCount = debtCount
                                    )
                                },
                                label = { Text(tab.labelFa, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(130)) },
                        label = "tab_content"
                    ) { tab ->
                        when (tab) {
                            MainTab.TODAY -> TodayScreen(
                                uiState = uiState,
                                onShiftDate = onShiftTodayDate,
                                onSelectDate = onSelectTodayDate,
                                onOpenOrderDetail = onOpenOrderDetail,
                                onAdvanceStatus = onAdvanceStatus,
                                onOpenNewOrder = onOpenNewOrder,
                                onOpenAddExpense = onOpenAddExpense,
                                onOpenMapChooser = onOpenMapChooser,
                                onToggleTheme = onToggleTheme
                            )

                            MainTab.ORDERS -> OrdersScreen(
                                uiState = uiState,
                                onSearchChange = onOrdersSearch,
                                onStatusFilterChange = onOrdersStatusFilter,
                                onDateFilterChange = onOrdersDateFilter,
                                onOpenOrderDetail = onOpenOrderDetail,
                                onAdvanceStatus = onAdvanceStatus,
                                onOpenNewOrder = onOpenNewOrder,
                                onOpenMapChooser = onOpenMapChooser
                            )

                            MainTab.DEBTS -> DebtsScreen(
                                uiState = uiState,
                                onSettleCustomer = onSettleCustomer,
                                onOpenOrderDetail = onOpenOrderDetail,
                                onGoToOrders = { onSelectTab(MainTab.ORDERS) }
                            )

                            MainTab.REPORTS -> ReportsScreen(
                                uiState = uiState,
                                onSelectPeriod = onSelectReportPeriod,
                                onShiftMonth = onShiftReportMonth,
                                onOpenAddExpense = onOpenAddExpense,
                                onDeleteExpense = onDeleteExpense
                            )

                            MainTab.MORE -> MoreScreen(
                                uiState = uiState,
                                onSetThemeMode = onToggleTheme,
                                onSetPreferredMapApp = onSetPreferredMapApp,
                                onSetDefaultReminder = onSetDefaultReminder,
                                onSaveDriverProfile = onSaveDriverProfile,
                                onOpenCustomerDirectory = onOpenCustomerDirectory,
                                onExportBackup = onExportBackup,
                                onImportBackup = onImportBackup,
                                onEmitMessage = onEmitMessage
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithOptionalBadge(
    tab: MainTab,
    selected: Boolean,
    debtCount: Int
) {
    val icon: ImageVector = when (tab) {
        MainTab.TODAY -> if (selected) Icons.Filled.Today else Icons.Outlined.Today
        MainTab.ORDERS -> if (selected) Icons.Filled.ListAlt else Icons.Outlined.ListAlt
        MainTab.DEBTS -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
        MainTab.REPORTS -> if (selected) Icons.Filled.BarChart else Icons.Outlined.BarChart
        MainTab.MORE -> if (selected) Icons.Filled.MoreHoriz else Icons.Outlined.MoreHoriz
    }

    if (tab == MainTab.DEBTS && debtCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ) {
                    Text(PersianFormat.toPersianDigits(debtCount.coerceAtMost(99).toString()))
                }
            }
        ) {
            Icon(icon, contentDescription = tab.labelFa, modifier = Modifier.size(24.dp))
        }
    } else {
        Icon(icon, contentDescription = tab.labelFa, modifier = Modifier.size(24.dp))
    }
}
