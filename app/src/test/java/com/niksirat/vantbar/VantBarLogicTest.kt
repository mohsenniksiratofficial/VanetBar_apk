package com.niksirat.vantbar

import com.niksirat.vantbar.data.VantBarRepository
import com.niksirat.vantbar.data.local.DebtPaymentEntity
import com.niksirat.vantbar.data.local.ExpenseEntity
import com.niksirat.vantbar.data.local.OrderEntity
import com.niksirat.vantbar.data.model.ExpenseCategory
import com.niksirat.vantbar.data.model.OrderStatus
import com.niksirat.vantbar.domain.AnalyticsCalculator
import com.niksirat.vantbar.util.JalaliCalendar
import com.niksirat.vantbar.util.JalaliDate
import com.niksirat.vantbar.util.PersianFormat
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
                customerPhone = "+989121112233",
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
                customerPhone = "0098 912-111-2233", // International format should normalize to same customer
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
        assertEquals("p:09121112233", debtGroups.first().groupKey)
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
    fun normalizePhoneUnifiesIranianFormatsAndIsIdempotent() {
        val variants = listOf(
            "09121112233",
            "+989121112233",
            "00989121112233",
            "989121112233",
            "۰۹۱۲۱۱۱۲۲۳۳",
            "+۹۸ ۹۱۲-۱۱۱ ۲۲۳۳",
            "0098 (912) 111-2233"
        )
        for (raw in variants) {
            val normalized = PersianFormat.normalizePhone(raw)
            assertEquals("Failed for input: $raw", "09121112233", normalized)
            assertEquals("Must be idempotent for: $raw", normalized, PersianFormat.normalizePhone(normalized))
        }

        // Non-Iranian and short numbers stay untouched
        assertEquals("+14155550199", PersianFormat.normalizePhone("+1 415-555-0199"))
        assertEquals("981234", PersianFormat.normalizePhone("981234"))
        assertEquals("02188776655", PersianFormat.normalizePhone("+982188776655"))
    }

    @Test
    fun remapPaymentsForMergeRemapsKnownOrdersAndSkipsOrphans() {
        val payments = listOf(
            DebtPaymentEntity(
                id = 10L,
                orderId = 1L,
                customerPhone = "09121112233",
                customerName = "علی",
                amount = 200_000L,
                method = "CARD",
                dayKey = "1405-09-12"
            ),
            DebtPaymentEntity(
                id = 11L,
                orderId = 999L, // Not in backup's order map -> must be skipped
                customerPhone = "09120000000",
                customerName = "ناموجود",
                amount = 100_000L,
                method = "CASH",
                dayKey = "1405-09-12"
            )
        )

        val remapped = VantBarRepository.remapPaymentsForMerge(
            payments = payments,
            orderIdMap = mapOf(1L to 42L)
        )

        assertEquals(1, remapped.size)
        assertEquals(0L, remapped.first().id)
        assertEquals(42L, remapped.first().orderId)
        assertEquals(200_000L, remapped.first().amount)
    }

    @Test
    fun persianFormattingAndDigitParsingWorks() {
        assertEquals("۴۵۰٬۰۰۰ تومان", PersianFormat.formatToman(450_000L))
        assertEquals(450_000L, PersianFormat.parseLongDigits("۴۵۰٬۰۰۰"))
        assertEquals("09121234567", PersianFormat.normalizePhone("۰۹۱۲-۱۲۳ ۴۵۶۷"))
    }
}
