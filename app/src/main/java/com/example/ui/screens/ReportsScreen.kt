package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.ReportPeriod
import com.example.ui.VantBarUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpenseDonutChart
import com.example.ui.components.RevenueExpenseBarChart
import com.example.ui.components.VantCard
import com.example.ui.components.VantDarkHeader
import com.example.util.JalaliCalendar
import com.example.util.PersianFormat

@Composable
fun ReportsScreen(
    uiState: VantBarUiState,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onOpenAddExpense: () -> Unit,
    onDeleteExpense: (Long) -> Unit
) {
    val report = uiState.currentReport

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        VantDarkHeader(
            title = "گزارش‌های مالی",
            subtitle = report.title,
            actions = {
                Surface(
                    onClick = onOpenAddExpense,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("reports_add_expense_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ثبت هزینه",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            },
            bottomContent = {
                // Weekly / Monthly Segmented Control
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReportPeriod.entries.forEach { period ->
                        val selected = uiState.reportPeriod == period
                        Surface(
                            onClick = { onSelectPeriod(period) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else Color.White.copy(alpha = 0.12f),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("report_period_${period.name}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (period == ReportPeriod.WEEKLY) "هفتگی (۷ روز اخیر)" else "ماهانه (شمسی)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                if (uiState.reportPeriod == ReportPeriod.MONTHLY) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onShiftMonth(-1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "ماه قبل", tint = Color.White)
                        }
                        Text(
                            text = report.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        IconButton(
                            onClick = { onShiftMonth(1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "ماه بعد", tint = Color.White)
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
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Net Profit & KPI Breakdown Card
            item(key = "report_summary") {
                VantCard {
                    Text(
                        text = "سود خالص نقدی بازه (دریافتی − هزینه)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = PersianFormat.formatToman(report.netCashProfit),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (report.netCashProfit >= 0L) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "سود کل بر مبنای کارکرد: ${PersianFormat.formatToman(report.netWorkProfit)} • ${PersianFormat.toPersianDigits(report.totalOrders.toString())} سرویس",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReportMetricTile(
                            label = "کل کارکرد",
                            value = PersianFormat.formatCompactToman(report.totalWork),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        ReportMetricTile(
                            label = "دریافتی واقعی",
                            value = PersianFormat.formatCompactToman(report.totalReceived),
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReportMetricTile(
                            label = "طلب مانده بازه",
                            value = PersianFormat.formatCompactToman(report.totalDebt),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        ReportMetricTile(
                            label = "کل هزینه‌ها",
                            value = PersianFormat.formatCompactToman(report.totalExpenses),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Revenue vs Expenses Canvas Bar Chart
            item(key = "bar_chart") {
                VantCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "نمودار کارکرد در برابر هزینه",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    RevenueExpenseBarChart(buckets = report.buckets)
                }
            }

            // Expense Category Donut Chart
            if (report.expenseSlices.isNotEmpty()) {
                item(key = "donut_chart") {
                    VantCard {
                        Text(
                            text = "تفکیک هزینه‌ها بر اساس دسته",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        ExpenseDonutChart(
                            slices = report.expenseSlices,
                            totalExpenses = report.totalExpenses
                        )
                    }
                }
            }

            // Expenses List Section
            item(key = "expenses_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "هزینه‌های ثبت‌شده این بازه",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${PersianFormat.toPersianDigits(report.filteredExpenses.size.toString())} مورد",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (report.filteredExpenses.isEmpty()) {
                item(key = "expenses_empty") {
                    EmptyStateCard(
                        icon = Icons.Filled.ReceiptLong,
                        title = "هزینه‌ای در این بازه ثبت نشده",
                        description = "هزینه‌های سوخت، تعمیر، عوارض یا کارگر را ثبت کنید تا سود خالص واقعی شما محاسبه شود.",
                        ctaLabel = "ثبت اولین هزینه",
                        onCtaClick = onOpenAddExpense,
                        ctaTestTag = "reports_empty_expense_cta"
                    )
                }
            } else {
                items(report.filteredExpenses, key = { it.id }) { exp ->
                    val d = JalaliCalendar.parseDayKey(exp.dayKey)?.formatShort()
                        ?: PersianFormat.toPersianDigits(exp.dayKey)
                    VantCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(exp.expenseCategory.colorHex))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = exp.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "${exp.expenseCategory.labelFa} • $d",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (exp.note.isNotBlank()) {
                                        Text(
                                            text = exp.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = PersianFormat.formatToman(exp.amount),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = { onDeleteExpense(exp.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "حذف هزینه",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun ReportMetricTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }
    }
}
