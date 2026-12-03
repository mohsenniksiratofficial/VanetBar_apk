package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.OrderEntity
import com.example.data.model.OrderStatus
import com.example.ui.VantBarUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.JalaliDatePickerSheet
import com.example.ui.components.OrderListCard
import com.example.ui.components.VantDarkHeader
import com.example.util.ExternalIntents
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.NavigationLeg
import com.example.util.PersianFormat

@Composable
fun OrdersScreen(
    uiState: VantBarUiState,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (OrderStatus?) -> Unit,
    onDateFilterChange: (JalaliDate?) -> Unit,
    onOpenOrderDetail: (Long) -> Unit,
    onAdvanceStatus: (Long, OrderStatus) -> Unit,
    onOpenNewOrder: () -> Unit,
    onOpenMapChooser: (OrderEntity, NavigationLeg) -> Unit
) {
    val context = LocalContext.current
    var showSearch by remember { mutableStateOf(uiState.ordersSearchQuery.isNotBlank()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val filtered = uiState.filteredOrders
    val groupedByDay = remember(filtered) {
        filtered.groupBy { it.dayKey }.toSortedMap(compareByDescending { it })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        VantDarkHeader(
            title = "سفارش‌ها",
            subtitle = "${PersianFormat.toPersianDigits(filtered.size.toString())} سفارش ثبت‌شده",
            actions = {
                IconButton(
                    onClick = {
                        showSearch = !showSearch
                        if (!showSearch) onSearchChange("")
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("orders_search_toggle")
                ) {
                    Icon(
                        imageVector = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = "جستجو",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("orders_archive_calendar_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = "آرشیو تاریخ شمسی",
                        tint = if (uiState.ordersDateFilter != null) Color(0xFFFFB285) else Color.White
                    )
                }
            },
            bottomContent = if (showSearch) {
                {
                    OutlinedTextField(
                        value = uiState.ordersSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                "جستجوی نام مشتری، تلفن، مبدا، مقصد یا بار...",
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFFFB285),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                            cursorColor = Color.White
                        ),
                        trailingIcon = {
                            if (uiState.ordersSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "پاک کردن", tint = Color.White)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("orders_search_input")
                    )
                }
            } else null
        )

        // Status filter strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = uiState.ordersStatusFilter == null,
                onClick = { onStatusFilterChange(null) },
                label = { Text("همه") }
            )
            OrderStatus.entries.forEach { status ->
                FilterChip(
                    selected = uiState.ordersStatusFilter == status,
                    onClick = {
                        onStatusFilterChange(if (uiState.ordersStatusFilter == status) null else status)
                    },
                    label = { Text(status.labelFa) }
                )
            }
        }

        // Active date archive filter chip
        AnimatedVisibility(visible = uiState.ordersDateFilter != null) {
            uiState.ordersDateFilter?.let { date ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InputChip(
                        selected = true,
                        onClick = { onDateFilterChange(null) },
                        label = { Text("تاریخ: ${date.formatFullWithWeekday()}") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "حذف فیلتر تاریخ",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                val hasFilters = uiState.ordersSearchQuery.isNotBlank() ||
                    uiState.ordersStatusFilter != null ||
                    uiState.ordersDateFilter != null
                EmptyStateCard(
                    icon = Icons.Filled.Inbox,
                    title = if (hasFilters) "سفارشی با این فیلتر پیدا نشد" else "لیست سفارش‌ها خالی است",
                    description = if (hasFilters) "فیلترهای جستجو یا تاریخ را پاک کنید تا همه سفارش‌ها نمایش داده شوند."
                    else "با ثبت اولین سفارش، آرشیو کامل روزانه و تاریخچه سرویس‌های شما اینجا ذخیره می‌شود.",
                    ctaLabel = if (hasFilters) "پاک کردن فیلترها" else "ثبت سفارش جدید",
                    onCtaClick = {
                        if (hasFilters) {
                            onSearchChange("")
                            onStatusFilterChange(null)
                            onDateFilterChange(null)
                        } else {
                            onOpenNewOrder()
                        }
                    },
                    ctaTestTag = "orders_empty_cta"
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                groupedByDay.forEach { (dayKey, dayOrders) ->
                    val parsedDate = JalaliCalendar.parseDayKey(dayKey)
                    val dateTitle = parsedDate?.formatFullWithWeekday() ?: PersianFormat.toPersianDigits(dayKey)
                    val dayWork = dayOrders.filter { !it.isCancelled }.sumOf { it.effectiveTotal }

                    item(key = "header_$dayKey") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dateTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "${PersianFormat.toPersianDigits(dayOrders.size.toString())} سرویس • ${PersianFormat.formatCompactToman(dayWork)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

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
    }

    if (showDatePicker) {
        JalaliDatePickerSheet(
            initialDate = uiState.ordersDateFilter ?: JalaliCalendar.today(),
            activeDayKeys = uiState.activeDayKeys,
            title = "فیلتر بر اساس آرشیو روز",
            showClearButton = true,
            onClear = { onDateFilterChange(null) },
            onSelectDate = { onDateFilterChange(it) },
            onDismiss = { showDatePicker = false }
        )
    }
}
