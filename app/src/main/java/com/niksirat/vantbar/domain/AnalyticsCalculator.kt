package com.niksirat.vantbar.domain

import com.niksirat.vantbar.data.local.DebtPaymentEntity
import com.niksirat.vantbar.data.local.ExpenseEntity
import com.niksirat.vantbar.data.local.OrderEntity
import com.niksirat.vantbar.data.model.ExpenseCategory
import com.niksirat.vantbar.data.model.OrderStatus
import com.niksirat.vantbar.util.JalaliCalendar
import com.niksirat.vantbar.util.JalaliDate
import com.niksirat.vantbar.util.PersianFormat

data class DaySummary(
    val date: JalaliDate,
    val totalWork: Long,
    val totalReceived: Long,
    val totalDebt: Long,
    val totalExpenses: Long,
    val netCashProfit: Long,
    val orderCount: Int,
    val activeCount: Int,
    val deliveredCount: Int
)

data class CustomerDebtGroup(
    val groupKey: String,
    val customerName: String,
    val customerPhone: String,
    val totalDebt: Long,
    val unpaidOrders: List<OrderEntity>,
    val recentPayments: List<DebtPaymentEntity>
)

data class ChartBucket(
    val label: String,
    val revenue: Long,
    val expenses: Long,
    val orderCount: Int
)

data class CategorySlice(
    val category: ExpenseCategory,
    val amount: Long,
    val fraction: Float
)

data class FinancialReport(
    val title: String,
    val totalWork: Long,
    val totalReceived: Long,
    val totalDebt: Long,
    val totalExpenses: Long,
    val netCashProfit: Long,
    val netWorkProfit: Long,
    val totalOrders: Int,
    val deliveredOrders: Int,
    val cancelledOrders: Int,
    val buckets: List<ChartBucket>,
    val expenseSlices: List<CategorySlice>,
    val filteredExpenses: List<ExpenseEntity>
)

object AnalyticsCalculator {

    fun calculateDaySummary(
        date: JalaliDate,
        allOrders: List<OrderEntity>,
        allExpenses: List<ExpenseEntity>
    ): DaySummary {
        val key = date.dayKey
        val dayOrders = allOrders.filter { it.dayKey == key }
        val validOrders = dayOrders.filter { !it.isCancelled }
        val dayExpenses = allExpenses.filter { it.dayKey == key }

        val totalWork = validOrders.sumOf { it.effectiveTotal }
        val totalReceived = validOrders.sumOf { it.effectivePaid }
        val totalDebt = validOrders.sumOf { it.remainingDebt }
        val totalExpenses = dayExpenses.sumOf { it.amount }
        val activeCount = validOrders.count {
            it.orderStatus == OrderStatus.PENDING ||
                it.orderStatus == OrderStatus.EN_ROUTE_PICKUP ||
                it.orderStatus == OrderStatus.LOADED
        }
        val deliveredCount = validOrders.count { it.orderStatus == OrderStatus.DELIVERED }

        return DaySummary(
            date = date,
            totalWork = totalWork,
            totalReceived = totalReceived,
            totalDebt = totalDebt,
            totalExpenses = totalExpenses,
            netCashProfit = totalReceived - totalExpenses,
            orderCount = validOrders.size,
            activeCount = activeCount,
            deliveredCount = deliveredCount
        )
    }

    fun calculateCustomerDebts(
        allOrders: List<OrderEntity>,
        allPayments: List<DebtPaymentEntity>
    ): List<CustomerDebtGroup> {
        val unpaid = allOrders.filter { !it.isCancelled && it.remainingDebt > 0L }
        val grouped = unpaid.groupBy { it.customerGroupKey }

        return grouped.map { (groupKey, orders) ->
            val sortedOrders = orders.sortedWith(
                compareByDescending<OrderEntity> { it.dayKey }.thenByDescending { it.scheduledAtMillis }
            )
            val representative = sortedOrders.first()
            val normPhone = representative.normalizedPhone
            val matchingPayments = allPayments.filter { p ->
                if (normPhone.isNotBlank()) PersianFormat.normalizePhone(p.customerPhone) == normPhone
                else p.customerName.trim().equals(representative.customerName.trim(), ignoreCase = true)
            }.take(10)

            CustomerDebtGroup(
                groupKey = groupKey,
                customerName = representative.customerName.ifBlank { "مشتری بدون نام" },
                customerPhone = representative.customerPhone,
                totalDebt = sortedOrders.sumOf { it.remainingDebt },
                unpaidOrders = sortedOrders,
                recentPayments = matchingPayments
            )
        }.sortedByDescending { it.totalDebt }
    }

    fun calculateWeeklyReport(
        endDate: JalaliDate,
        allOrders: List<OrderEntity>,
        allExpenses: List<ExpenseEntity>
    ): FinancialReport {
        val days = (6 downTo 0).map { offset -> JalaliCalendar.addDays(endDate, -offset) }
        val keySet = days.map { it.dayKey }.toSet()

        val rangeOrders = allOrders.filter { it.dayKey in keySet }
        val validOrders = rangeOrders.filter { !it.isCancelled }
        val rangeExpenses = allExpenses.filter { it.dayKey in keySet }

        val buckets = days.map { d ->
            val dOrders = validOrders.filter { it.dayKey == d.dayKey }
            val dExpenses = rangeExpenses.filter { it.dayKey == d.dayKey }
            ChartBucket(
                label = JalaliCalendar.shortWeekdayName(d),
                revenue = dOrders.sumOf { it.effectiveTotal },
                expenses = dExpenses.sumOf { it.amount },
                orderCount = dOrders.size
            )
        }

        val startLabel = days.first().formatDayMonth()
        val endLabel = days.last().formatDayMonth()
        return buildReport(
            title = "$startLabel تا $endLabel",
            rangeOrders = rangeOrders,
            rangeExpenses = rangeExpenses,
            buckets = buckets
        )
    }

    fun calculateMonthlyReport(
        year: Int,
        month: Int,
        allOrders: List<OrderEntity>,
        allExpenses: List<ExpenseEntity>
    ): FinancialReport {
        val prefix = JalaliDate(year, month, 1).monthKey
        val daysInMonth = JalaliCalendar.daysInJalaliMonth(year, month)

        val rangeOrders = allOrders.filter { it.dayKey.startsWith(prefix) }
        val validOrders = rangeOrders.filter { !it.isCancelled }
        val rangeExpenses = allExpenses.filter { it.dayKey.startsWith(prefix) }

        val weekRanges = listOf(
            1..7 to "هفته ۱",
            8..14 to "هفته ۲",
            15..21 to "هفته ۳",
            22..daysInMonth to "هفته ۴"
        )

        val buckets = weekRanges.map { (range, label) ->
            val keys = range.map { day -> JalaliDate(year, month, day).dayKey }.toSet()
            val wOrders = validOrders.filter { it.dayKey in keys }
            val wExpenses = rangeExpenses.filter { it.dayKey in keys }
            ChartBucket(
                label = label,
                revenue = wOrders.sumOf { it.effectiveTotal },
                expenses = wExpenses.sumOf { it.amount },
                orderCount = wOrders.size
            )
        }

        val title = "${JalaliCalendar.monthName(month)} ${PersianFormat.toPersianDigits(year.toString())}"
        return buildReport(
            title = title,
            rangeOrders = rangeOrders,
            rangeExpenses = rangeExpenses,
            buckets = buckets
        )
    }

    private fun buildReport(
        title: String,
        rangeOrders: List<OrderEntity>,
        rangeExpenses: List<ExpenseEntity>,
        buckets: List<ChartBucket>
    ): FinancialReport {
        val validOrders = rangeOrders.filter { !it.isCancelled }
        val totalWork = validOrders.sumOf { it.effectiveTotal }
        val totalReceived = validOrders.sumOf { it.effectivePaid }
        val totalDebt = validOrders.sumOf { it.remainingDebt }
        val totalExpenses = rangeExpenses.sumOf { it.amount }

        val expenseSlices = if (totalExpenses > 0L) {
            rangeExpenses
                .groupBy { it.expenseCategory }
                .map { (cat, list) ->
                    val sum = list.sumOf { it.amount }
                    CategorySlice(
                        category = cat,
                        amount = sum,
                        fraction = (sum.toFloat() / totalExpenses.toFloat()).coerceIn(0f, 1f)
                    )
                }
                .sortedByDescending { it.amount }
        } else {
            emptyList()
        }

        return FinancialReport(
            title = title,
            totalWork = totalWork,
            totalReceived = totalReceived,
            totalDebt = totalDebt,
            totalExpenses = totalExpenses,
            netCashProfit = totalReceived - totalExpenses,
            netWorkProfit = totalWork - totalExpenses,
            totalOrders = validOrders.size,
            deliveredOrders = validOrders.count { it.orderStatus == OrderStatus.DELIVERED },
            cancelledOrders = rangeOrders.count { it.isCancelled },
            buckets = buckets,
            expenseSlices = expenseSlices,
            filteredExpenses = rangeExpenses.sortedByDescending { it.timestampMillis }
        )
    }
}
