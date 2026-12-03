package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.PaymentMethod
import com.example.domain.CustomerDebtGroup
import com.example.ui.VantBarUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VantCard
import com.example.ui.components.VantDarkHeader
import com.example.util.ExternalIntents
import com.example.util.JalaliCalendar
import com.example.util.PersianFormat

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DebtsScreen(
    uiState: VantBarUiState,
    onSettleCustomer: (groupKey: String, amount: Long, method: PaymentMethod, note: String) -> Unit,
    onOpenOrderDetail: (Long) -> Unit,
    onGoToOrders: () -> Unit
) {
    val context = LocalContext.current
    val debtGroups = uiState.customerDebtGroups
    val totalDebt = uiState.totalOutstandingDebt
    var selectedCustomerGroup by remember { mutableStateOf<CustomerDebtGroup?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        VantDarkHeader(
            title = "طلب‌ها و حساب مشتریان",
            subtitle = "${PersianFormat.toPersianDigits(debtGroups.size.toString())} مشتری با مانده حساب",
            bottomContent = {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.11f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "جمع کل طلب‌های وصول‌نشده",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFB7C9C0)
                            )
                            Text(
                                text = PersianFormat.formatToman(totalDebt),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (totalDebt > 0L) Color(0xFFFFB285) else Color(0xFF9EE6D8)
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        )

        if (debtGroups.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Filled.CheckCircle,
                    title = "همه حساب‌ها صاف است!",
                    description = "هیچ طلب تسویه‌نشده‌ای از مشتریان باقی نمانده است. سفارش‌های نسیه یا پرداخت ناقص به صورت خودکار اینجا گروه‌بندی می‌شوند.",
                    ctaLabel = "مشاهده سفارش‌ها",
                    onCtaClick = onGoToOrders,
                    ctaTestTag = "debts_empty_cta"
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(debtGroups, key = { it.groupKey }) { group ->
                    VantCard(
                        onClick = { selectedCustomerGroup = group },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("debt_group_${group.groupKey}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = group.customerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (group.customerPhone.isNotBlank()) {
                                    Text(
                                        text = PersianFormat.toPersianDigits(group.customerPhone),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${PersianFormat.toPersianDigits(group.unpaidOrders.size.toString())} سفارش تسویه‌نشده",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = PersianFormat.formatToman(group.totalDebt),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (group.customerPhone.isNotBlank()) {
                                IconButton(
                                    onClick = { ExternalIntents.dialPhone(context, group.customerPhone) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Call,
                                        contentDescription = "تماس با مشتری",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            Button(
                                onClick = { selectedCustomerGroup = group },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ثبت تسویه و جزئیات حساب", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }

    // Customer grouped debt detail & settlement bottom sheet
    selectedCustomerGroup?.let { group ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var amountText by remember(group.groupKey) { mutableStateOf(group.totalDebt.toString()) }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var note by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { selectedCustomerGroup = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(group.customerName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "جمع طلب: ${PersianFormat.formatToman(group.totalDebt)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (group.customerPhone.isNotBlank()) {
                        IconButton(onClick = { ExternalIntents.dialPhone(context, group.customerPhone) }) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "تماس",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // Settlement Form
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("مبلغ تسویه (تومان)") },
                    supportingText = {
                        val parsed = PersianFormat.parseLongDigits(amountText)
                        if (parsed > 0L) Text(PersianFormat.formatToman(parsed))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settle_amount_input")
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
                    label = { Text("یادداشت پرداخت (اختیاری)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val parsed = PersianFormat.parseLongDigits(amountText)
                        if (parsed > 0L) {
                            onSettleCustomer(group.groupKey, parsed, method, note)
                            selectedCustomerGroup = null
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("confirm_settle_button")
                ) {
                    Text("تأیید تسویه (از قدیمی‌ترین سفارش)", style = MaterialTheme.typography.labelLarge)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Text(
                    text = "سفارش‌های دارای مانده (${PersianFormat.toPersianDigits(group.unpaidOrders.size.toString())}):",
                    style = MaterialTheme.typography.titleSmall
                )
                group.unpaidOrders.forEach { order ->
                    val d = JalaliCalendar.parseDayKey(order.dayKey)?.formatShort()
                        ?: PersianFormat.toPersianDigits(order.dayKey)
                    Surface(
                        onClick = {
                            selectedCustomerGroup = null
                            onOpenOrderDetail(order.id)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$d • ${order.originAddress}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1
                                )
                                Text(
                                    text = "کل: ${PersianFormat.formatCompactToman(order.totalAmount)} | پرداختی: ${PersianFormat.formatCompactToman(order.effectivePaid)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = PersianFormat.formatToman(order.remainingDebt),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                if (group.recentPayments.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Text("سوابق پرداخت اخیر:", style = MaterialTheme.typography.titleSmall)
                    group.recentPayments.take(5).forEach { pay ->
                        val payDate = JalaliCalendar.parseDayKey(pay.dayKey)?.formatShort()
                            ?: PersianFormat.toPersianDigits(pay.dayKey)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$payDate (${pay.paymentMethod.labelFa})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "+${PersianFormat.formatToman(pay.amount)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
