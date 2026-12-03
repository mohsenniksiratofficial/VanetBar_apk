package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.OrderEntity
import com.example.data.model.OrderStatus
import com.example.data.model.ThemeMode
import com.example.ui.VantBarUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.JalaliDatePickerSheet
import com.example.ui.components.OrderListCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.RouteTimelineView
import com.example.ui.components.VantCard
import com.example.ui.components.VantDarkHeader
import com.example.ui.theme.LocalVantColors
import com.example.util.ExternalIntents
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.NavigationLeg
import com.example.util.PersianFormat

@Composable
fun TodayScreen(
    uiState: VantBarUiState,
    onShiftDate: (Int) -> Unit,
    onSelectDate: (JalaliDate) -> Unit,
    onOpenOrderDetail: (Long) -> Unit,
    onAdvanceStatus: (Long, OrderStatus) -> Unit,
    onOpenNewOrder: () -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenMapChooser: (OrderEntity, NavigationLeg) -> Unit,
    onToggleTheme: (ThemeMode) -> Unit
) {
    val context = LocalContext.current
    val vantColors = LocalVantColors.current
    val today = remember { JalaliCalendar.today() }
    val isViewingToday = uiState.selectedTodayDate == today
    val summary = uiState.selectedDaySummary
    val dayOrders = uiState.selectedDayOrders

    var showDatePicker by remember { mutableStateOf(false) }

    val activeOrder = remember(dayOrders) {
        dayOrders.firstOrNull {
            it.orderStatus == OrderStatus.EN_ROUTE_PICKUP || it.orderStatus == OrderStatus.LOADED
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        VantDarkHeader(
            title = "وانت‌بار",
            subtitle = if (isViewingToday) "برنامه امروز" else "آرشیو روزانه",
            actions = {
                // Offline indicator pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.12f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = "حالت آفلاین",
                            tint = Color(0xFF9EE6D8),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "آفلاین",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
                IconButton(
                    onClick = {
                        val text = ExternalIntents.buildDaySummaryText(
                            summary = summary,
                            driverName = uiState.preferences.driverName
                        )
                        ExternalIntents.shareText(context, "خلاصه روزانه وانت‌بار", text)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("today_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "اشتراک‌گذاری خلاصه روز",
                        tint = vantColors.headerContent
                    )
                }
                IconButton(
                    onClick = {
                        val next = if (vantColors.isDark) ThemeMode.LIGHT else ThemeMode.DARK
                        onToggleTheme(next)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("today_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (vantColors.isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = "تغییر حالت روشنایی",
                        tint = vantColors.headerContent
                    )
                }
            },
            bottomContent = {
                // Jalali Day Switcher bar
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onShiftDate(-1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("today_prev_day")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = "روز قبل",
                                tint = Color.White
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showDatePicker = true }
                                .padding(vertical = 8.dp)
                                .testTag("today_date_picker_trigger")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = Color(0xFFFFB285),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = uiState.selectedTodayDate.formatFullWithWeekday(),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                        }

                        IconButton(
                            onClick = { onShiftDate(1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("today_next_day")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChevronLeft,
                                contentDescription = "روز بعد",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isViewingToday) {
                item(key = "back_to_today_banner") {
                    Surface(
                        onClick = { onSelectDate(today) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "در حال مشاهده آرشیو ${uiState.selectedTodayDate.formatShort()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "بازگشت به امروز",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            // Daily KPI Summary Card
            item(key = "daily_kpi") {
                VantCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "سود خالص نقدی روز",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = PersianFormat.formatToman(summary.netCashProfit),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (summary.netCashProfit >= 0L) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.error
                            )
                        }
                        Surface(
                            onClick = onOpenAddExpense,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("today_add_expense_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalGasStation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "ثبت هزینه",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniKpiBox(
                            label = "دریافتی",
                            value = PersianFormat.formatCompactToman(summary.totalReceived),
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        MiniKpiBox(
                            label = "طلب روز",
                            value = PersianFormat.formatCompactToman(summary.totalDebt),
                            accentColor = if (summary.totalDebt > 0L) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        MiniKpiBox(
                            label = "هزینه",
                            value = PersianFormat.formatCompactToman(summary.totalExpenses),
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MiniKpiBox(
                            label = "سرویس",
                            value = "${PersianFormat.toPersianDigits(summary.deliveredCount.toString())}/${PersianFormat.toPersianDigits(summary.orderCount.toString())}",
                            accentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Active trip spotlight
            if (activeOrder != null) {
                item(key = "active_spotlight_${activeOrder.id}") {
                    val targetLeg = if (activeOrder.orderStatus == OrderStatus.EN_ROUTE_PICKUP) {
                        NavigationLeg.ORIGIN
                    } else {
                        NavigationLeg.DESTINATION
                    }
                    val nextStatus = activeOrder.orderStatus.nextStatus()
                    VantCard(
                        onClick = { onOpenOrderDetail(activeOrder.id) },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سرویس فعال الان",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            OrderStatusBadge(status = activeOrder.orderStatus)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = activeOrder.customerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        RouteTimelineView(
                            origin = activeOrder.originAddress,
                            destination = activeOrder.destinationAddress,
                            compact = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenMapChooser(activeOrder, targetLeg) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Navigation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (targetLeg == NavigationLeg.ORIGIN) "مسیر مبدا" else "مسیر مقصد",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            if (nextStatus != null) {
                                Button(
                                    onClick = { onAdvanceStatus(activeOrder.id, nextStatus) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = activeOrder.orderStatus.nextActionLabel() ?: "",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section header
            item(key = "orders_section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isViewingToday) "سفارش‌های امروز" else "سفارش‌های این روز",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${PersianFormat.toPersianDigits(dayOrders.size.toString())} مورد",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (dayOrders.isEmpty()) {
                item(key = "today_empty") {
                    EmptyStateCard(
                        icon = Icons.Filled.LocalShipping,
                        title = if (isViewingToday) "هنوز سفارشی برای امروز ثبت نشده"
                        else "سفارشی در این تاریخ ثبت نشده",
                        description = "اولین سرویس وانت‌بار را با مشخصات مشتری، مسیر و کرایه ثبت کنید تا زمان‌بندی و حساب‌وکتاب خودکار آماده شود.",
                        ctaLabel = "ثبت سفارش جدید",
                        onCtaClick = onOpenNewOrder,
                        ctaTestTag = "today_empty_cta"
                    )
                }
            } else {
                items(dayOrders, key = { it.id }) { order ->
                    OrderListCard(
                        order = order,
                        onClick = { onOpenOrderDetail(order.id) },
                        onCallClick = { ExternalIntents.dialPhone(context, order.customerPhone) },
                        onNavigateClick = {
                            val leg = if (order.orderStatus == OrderStatus.LOADED) {
                                NavigationLeg.DESTINATION
                            } else {
                                NavigationLeg.ORIGIN
                            }
                            onOpenMapChooser(order, leg)
                        },
                        onAdvanceStatus = order.orderStatus.nextStatus()?.let { next ->
                            { onAdvanceStatus(order.id, next) }
                        }
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        JalaliDatePickerSheet(
            initialDate = uiState.selectedTodayDate,
            activeDayKeys = uiState.activeDayKeys,
            onSelectDate = onSelectDate,
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun MiniKpiBox(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1
            )
        }
    }
}
