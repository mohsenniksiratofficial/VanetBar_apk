package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.OrderEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.prefs.UserPreferences
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.RouteTimelineView
import com.example.ui.components.VantCard
import com.example.ui.components.VantDarkHeader
import com.example.util.ExternalIntents
import com.example.util.JalaliCalendar
import com.example.util.NavigationLeg
import com.example.util.PersianFormat

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OrderDetailScreen(
    order: OrderEntity,
    preferences: UserPreferences,
    onUpdateStatus: (OrderStatus) -> Unit,
    onSettleDebt: (amount: Long, method: PaymentMethod, note: String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenMapChooser: (NavigationLeg) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSettleSheet by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val parsedDate = remember(order.dayKey) { JalaliCalendar.parseDayKey(order.dayKey) }
    val dateLabel = parsedDate?.formatFullWithWeekday() ?: PersianFormat.toPersianDigits(order.dayKey)
    val timeLabel = JalaliCalendar.formatTime(order.scheduledAtMillis)
    val nextStatus = order.orderStatus.nextStatus()
    val nextActionLabel = order.orderStatus.nextActionLabel()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        VantDarkHeader(
            title = "جزئیات سفارش #${PersianFormat.toPersianDigits(order.id.toString())}",
            subtitle = "$dateLabel • ساعت $timeLabel",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = {
                        val receipt = ExternalIntents.buildOrderReceiptText(
                            order = order,
                            driverName = preferences.driverName,
                            vehiclePlate = preferences.vehiclePlate
                        )
                        ExternalIntents.shareText(context, "رسید سفارش وانت‌بار", receipt)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("detail_share_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "اشتراک‌گذاری رسید", tint = Color.White)
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("detail_edit_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "ویرایش سفارش", tint = Color.White)
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("detail_delete_button")
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف سفارش", tint = Color(0xFFFFA5A5))
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Order Lifecycle & Timestamps Card
            VantCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "وضعیت و زمان‌بندی سرویس",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OrderStatusBadge(status = order.orderStatus)
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4-stage visual lifecycle timeline with timestamps
                val stages = listOf(
                    Triple(OrderStatus.PENDING, "ثبت سفارش", order.createdAtMillis),
                    Triple(OrderStatus.EN_ROUTE_PICKUP, "حرکت به مبدا", order.enRouteAtMillis),
                    Triple(OrderStatus.LOADED, "بارگیری انجام شد", order.loadedAtMillis),
                    Triple(OrderStatus.DELIVERED, "تحویل نهایی بار", order.deliveredAtMillis)
                )

                stages.forEachIndexed { idx, (stageStatus, label, ts) ->
                    val reached = !order.isCancelled && order.orderStatus.stepIndex >= stageStatus.stepIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (reached) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (reached) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    Text(
                                        text = PersianFormat.toPersianDigits((idx + 1).toString()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (reached) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (reached) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (ts != null) JalaliCalendar.formatTime(ts) else "—",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (order.isCancelled && order.cancelledAtMillis != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "زمان لغو: ساعت ${JalaliCalendar.formatTime(order.cancelledAtMillis)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Primary lifecycle action button + cancel/reopen
                if (nextStatus != null && nextActionLabel != null) {
                    Button(
                        onClick = { onUpdateStatus(nextStatus) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("detail_advance_status_button")
                    ) {
                        Text(nextActionLabel, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("detail_cancel_order_button")
                    ) {
                        Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("لغو سفارش", style = MaterialTheme.typography.labelLarge)
                    }
                } else if (order.isCancelled) {
                    OutlinedButton(
                        onClick = { onUpdateStatus(OrderStatus.PENDING) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("بازگردانی سفارش به حالت در انتظار", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Route + Two-Leg Navigation Card
            VantCard {
                Text(text = "مسیر و مسیریابی دو مرحله‌ای", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))
                RouteTimelineView(
                    origin = order.originAddress,
                    destination = order.destinationAddress,
                    originNote = order.originNote,
                    destinationNote = order.destinationNote
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onOpenMapChooser(NavigationLeg.ORIGIN) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("detail_nav_origin")
                    ) {
                        Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مسیریابی مبدا", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { onOpenMapChooser(NavigationLeg.DESTINATION) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("detail_nav_destination")
                    ) {
                        Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مسیریابی مقصد", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Customer & Cargo Card
            VantCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مشتری",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = order.customerName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (order.customerPhone.isNotBlank()) {
                            Text(
                                text = PersianFormat.toPersianDigits(order.customerPhone),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (order.customerPhone.isNotBlank()) {
                        Button(
                            onClick = { ExternalIntents.dialPhone(context, order.customerPhone) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("detail_call_button")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تماس")
                        }
                    }
                }

                if (order.cargoDescription.isNotBlank() || order.workerCount > 0 || order.notes.isNotBlank() || order.reminderMinutesBefore > 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(10.dp))
                    if (order.cargoDescription.isNotBlank()) {
                        DetailInfoRow("شرح بار", order.cargoDescription)
                    }
                    if (order.workerCount > 0) {
                        DetailInfoRow("کارگر کمکی", "${PersianFormat.toPersianDigits(order.workerCount.toString())} نفر")
                    }
                    if (order.reminderMinutesBefore > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "یادآور ${PersianFormat.toPersianDigits(order.reminderMinutesBefore.toString())} دقیقه قبل از بارگیری",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (order.notes.isNotBlank()) {
                        DetailInfoRow("یادداشت", order.notes)
                    }
                }
            }

            // Financial Breakdown & Direct Settlement Card
            VantCard {
                Text(text = "حساب مالی سفارش", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                DetailInfoRow("کرایه پایه", PersianFormat.formatToman(order.fareAmount))
                if (order.extraAmount > 0L) {
                    DetailInfoRow("اضافه‌بار / کارگر", PersianFormat.formatToman(order.extraAmount))
                }
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                Spacer(modifier = Modifier.height(6.dp))
                DetailInfoRow("جمع کل", PersianFormat.formatToman(order.totalAmount), bold = true)
                DetailInfoRow(
                    "دریافت‌شده (${order.paymentType.labelFa})",
                    PersianFormat.formatToman(order.effectivePaid),
                    valueColor = MaterialTheme.colorScheme.secondary
                )
                DetailInfoRow(
                    "مانده طلب",
                    PersianFormat.formatToman(order.remainingDebt),
                    bold = true,
                    valueColor = if (order.remainingDebt > 0L) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.secondary
                )

                if (!order.isCancelled && order.remainingDebt > 0L) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { showSettleSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("detail_settle_debt_button")
                    ) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ثبت دریافتی / تسویه طلب", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف سفارش") },
            text = { Text("آیا از حذف کامل این سفارش مطمئن هستید؟ این عمل قابل بازگشت نیست.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    if (showSettleSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var amountText by remember { mutableStateOf(order.remainingDebt.toString()) }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var note by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { showSettleSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("ثبت دریافتی برای این سفارش", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "مانده طلب فعلی: ${PersianFormat.formatToman(order.remainingDebt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("مبلغ دریافتی (تومان)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PaymentMethod.CASH, PaymentMethod.CARD, PaymentMethod.TRANSFER).forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.labelFa) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("توضیحات (اختیاری)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val parsed = PersianFormat.parseLongDigits(amountText)
                        if (parsed > 0L) {
                            onSettleDebt(parsed, method, note)
                            showSettleSheet = false
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    Text("تأیید و ثبت تسویه", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
            ),
            color = valueColor
        )
    }
}
