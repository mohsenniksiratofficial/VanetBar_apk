package com.example

import com.example.data.local.ExpenseEntity
import com.example.data.local.OrderEntity
import com.example.data.model.ExpenseCategory
import com.example.data.model.OrderStatus
import com.example.domain.AnalyticsCalculator
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.PersianFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VantBarLogicTest {

    @Test
    fun jalaliConversionMatchesKnownDatesAndRoundTrips() {
        // Nowruz 1404 = 2025-03-21
        assertEquals(JalaliDate(1404, 1, 1), JalaliCalendar.gregorianToJalali(2025, 3, 21))
        assertEquals(Triple(2025, 3, 21), JalaliCalendar.jalaliToGregorian(JalaliDate(1404, 1, 1)))

        // 1403 is a Jalali leap year (Esfand has 30 days = 2025-03-20)
        assertTrue(JalaliCalendar.isLeapJalaliYear(1403))
        assertEquals(30, JalaliCalendar.daysInJalaliMonth(1403, 12))
        assertEquals(JalaliDate(1403, 12, 30), JalaliCalendar.gregorianToJalali(2025, 3, 20))

        // 2026-12-03 = 1405-09-12
        assertEquals(JalaliDate(1405, 9, 12), JalaliCalendar.gregorianToJalali(2026, 12, 3))
        assertEquals(Triple(2026, 12, 3), JalaliCalendar.jalaliToGregorian(JalaliDate(1405, 9, 12)))

        // Day stepping
        val next = JalaliCalendar.addDays(JalaliDate(1404, 12, 29), 1)
        assertEquals(JalaliDate(1405, 1, 1), next)
    }

    @Test
    fun debtsAndReportTotalsExcludeCancelledOrdersAndGroupByCustomer() {
        val today = JalaliDate(1405, 9, 12)
        val orders = listOf(
            OrderEntity(
                id = 1L,
                dayKey = today.dayKey,
                scheduledAtMillis = 1000L,
                status = OrderStatus.DELIVERED.name,
                customerName = "علی رضایی",
                customerPhone = "09121112233",
                originAddress = "آزادی",
                destinationAddress = "ونک",
                fareAmount = 500_000L,
                extraAmount = 100_000L,
                paidAmount = 400_000L // debt = 200_000
            ),
            OrderEntity(
                id = 2L,
                dayKey = JalaliCalendar.addDays(today, -1).dayKey,
                scheduledAtMillis = 2000L,
                status = OrderStatus.DELIVERED.name,
                customerName = "علی رضایی",
                customerPhone = "۰۹۱۲۱۱۱۲۲۳۳", // Persian digits should normalize to same customer!
                originAddress = "تهرانپارس",
                destinationAddress = "تجریش",
                fareAmount = 300_000L,
                extraAmount = 0L,
                paidAmount = 0L // debt = 300_000
            ),
            OrderEntity(
                id = 3L,
                dayKey = today.dayKey,
                scheduledAtMillis = 3000L,
                status = OrderStatus.CANCELLED.name,
                customerName = "لغوشده",
                customerPhone = "09129998877",
                originAddress = "مبدا",
                destinationAddress = "مقصد",
                fareAmount = 900_000L,
                paidAmount = 0L // must NOT count as debt or revenue
            )
        )
        val expenses = listOf(
            ExpenseEntity(
                id = 1L,
                dayKey = today.dayKey,
                category = ExpenseCategory.FUEL.name,
                amount = 150_000L,
                title = "بنزین"
            )
        )

        // Grouped debts
        val debtGroups = AnalyticsCalculator.calculateCustomerDebts(orders, emptyList())
        assertEquals(1, debtGroups.size)
        assertEquals(500_000L, debtGroups.first().totalDebt)
        assertEquals(2, debtGroups.first().unpaidOrders.size)

        // Weekly report totals
        val weekly = AnalyticsCalculator.calculateWeeklyReport(today, orders, expenses)
        assertEquals(900_000L, weekly.totalWork)
        assertEquals(400_000L, weekly.totalReceived)
        assertEquals(500_000L, weekly.totalDebt)
        assertEquals(150_000L, weekly.totalExpenses)
        assertEquals(250_000L, weekly.netCashProfit)
        assertEquals(750_000L, weekly.netWorkProfit)
        assertEquals(2, weekly.totalOrders)
        assertEquals(1, weekly.cancelledOrders)
    }

    @Test
    fun persianFormattingAndDigitParsingWorks() {
        assertEquals("۴۵۰٬۰۰۰ تومان", PersianFormat.formatToman(450_000L))
        assertEquals(450_000L, PersianFormat.parseLongDigits("۴۵۰٬۰۰۰"))
        assertEquals("09121234567", PersianFormat.normalizePhone("۰۹۱۲-۱۲۳ ۴۵۶۷"))
    }
}
