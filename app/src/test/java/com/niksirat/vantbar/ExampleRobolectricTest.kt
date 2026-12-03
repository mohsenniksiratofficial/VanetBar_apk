package com.niksirat.vantbar

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.niksirat.vantbar.data.BackupSerializer
import com.niksirat.vantbar.data.BackupSnapshot
import com.niksirat.vantbar.data.VantBarRepository
import com.niksirat.vantbar.data.local.DebtPaymentEntity
import com.niksirat.vantbar.data.local.OrderEntity
import com.niksirat.vantbar.data.local.VantBarDatabase
import com.niksirat.vantbar.data.model.OrderStatus
import com.niksirat.vantbar.data.model.PaymentMethod
import com.niksirat.vantbar.domain.AnalyticsCalculator
import com.niksirat.vantbar.notifications.PickupReminderBootReceiver
import com.niksirat.vantbar.notifications.PickupReminderScheduler
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun appNameAndApplicationIdMatchFinalIdentity() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("وانت‌بار", context.getString(R.string.app_name))
        assertEquals("com.niksirat.vantbar", context.packageName)
    }

    @Test
    fun backupSerializerRejectsInvalidHeadersAndAcceptsValidSnapshot() {
        assertTrue(BackupSerializer.fromJson("{}").isFailure)
        assertTrue(BackupSerializer.fromJson("""{"foo":"bar"}""").isFailure)
        assertTrue(BackupSerializer.fromJson("""{"app":"other","schemaVersion":1}""").isFailure)
        assertTrue(BackupSerializer.fromJson("""{"app":"vantbar","schemaVersion":99}""").isFailure)
        assertTrue(BackupSerializer.fromJson("""{"app":"vantbar"}""").isFailure)

        val snapshot = BackupSnapshot(
            orders = listOf(
                OrderEntity(
                    id = 5L,
                    dayKey = "1405-09-12",
                    scheduledAtMillis = 10_000L,
                    customerName = "رضا",
                    customerPhone = "09121112233",
                    originAddress = "مبدا",
                    destinationAddress = "مقصد",
                    fareAmount = 500_000L,
                    paidAmount = 200_000L
                )
            ),
            customers = emptyList(),
            expenses = emptyList(),
            debtPayments = listOf(
                DebtPaymentEntity(
                    id = 9L,
                    orderId = 5L,
                    customerPhone = "09121112233",
                    customerName = "رضا",
                    amount = 200_000L,
                    method = PaymentMethod.CARD.name,
                    dayKey = "1405-09-12"
                )
            )
        )

        val parsed = BackupSerializer.fromJson(BackupSerializer.toJson(snapshot)).getOrThrow()
        assertEquals(1, parsed.orders.size)
        assertEquals(5L, parsed.orders.first().id)
        assertEquals(1, parsed.debtPayments.size)
        assertEquals(5L, parsed.debtPayments.first().orderId)
    }

    @Test
    fun mergeRestoreRemapsPaymentOrderIdsAndSkipsOrphansInRoom() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, VantBarDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = VantBarRepository(db)

            // Existing order occupies id = 1
            val existingId = repo.saveOrder(
                OrderEntity(
                    dayKey = "1405-09-10",
                    scheduledAtMillis = 1000L,
                    status = OrderStatus.DELIVERED.name,
                    customerName = "مشتری قبلی",
                    customerPhone = "09120001111",
                    originAddress = "تهران",
                    destinationAddress = "کرج",
                    fareAmount = 300_000L,
                    paidAmount = 300_000L
                )
            )
            assertEquals(1L, existingId)

            // Backup snapshot exported from another device also had order id = 1 with partial payment
            val importedOrder = OrderEntity(
                id = 1L,
                dayKey = "1405-09-12",
                scheduledAtMillis = 2000L,
                status = OrderStatus.DELIVERED.name,
                customerName = "مشتری بکاپ",
                customerPhone = "+989121112233",
                originAddress = "آزادی",
                destinationAddress = "ونک",
                fareAmount = 600_000L,
                paidAmount = 200_000L
            )
            val snapshot = BackupSnapshot(
                orders = listOf(importedOrder),
                customers = emptyList(),
                expenses = emptyList(),
                debtPayments = listOf(
                    DebtPaymentEntity(
                        id = 7L,
                        orderId = 1L, // matches importedOrder.id
                        customerPhone = "09121112233",
                        customerName = "مشتری بکاپ",
                        amount = 200_000L,
                        method = PaymentMethod.CARD.name,
                        dayKey = "1405-09-12"
                    ),
                    DebtPaymentEntity(
                        id = 8L,
                        orderId = 777L, // orphan: order not in backup -> must be skipped
                        customerPhone = "09129999999",
                        customerName = "ناموجود",
                        amount = 50_000L,
                        method = PaymentMethod.CASH.name,
                        dayKey = "1405-09-12"
                    )
                )
            )

            // Debt before restore on backup snapshot
            val expectedDebtBefore = AnalyticsCalculator.calculateCustomerDebts(
                snapshot.orders,
                snapshot.debtPayments
            ).sumOf { it.totalDebt }
            assertEquals(400_000L, expectedDebtBefore)

            // Merge restore
            repo.restoreSnapshot(snapshot, replaceExisting = false)

            val allOrders = db.orderDao().getAllOrdersSnapshot()
            val allPayments = db.debtPaymentDao().getAllPaymentsSnapshot()
            assertEquals(2, allOrders.size)
            assertEquals(1, allPayments.size) // orphan skipped

            val mergedImportedOrder = allOrders.first { it.customerName == "مشتری بکاپ" }
            assertNotEquals(1L, mergedImportedOrder.id)
            assertEquals(mergedImportedOrder.id, allPayments.first().orderId)
            assertEquals(200_000L, allPayments.first().amount)

            // Debt total after merge matches expected
            val totalDebtAfter = AnalyticsCalculator.calculateCustomerDebts(allOrders, allPayments)
                .sumOf { it.totalDebt }
            assertEquals(expectedDebtBefore, totalDebtAfter)
        } finally {
            db.close()
        }
    }

    @Test
    fun rescheduleAllUpcomingSchedulesOnlyFutureActiveOrdersAndBootReceiverIsNotExported() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = Shadows.shadowOf(alarmManager)

        val now = System.currentTimeMillis()
        val orders = listOf(
            // Should be scheduled (PENDING, trigger = now + 90m)
            OrderEntity(
                id = 101L,
                dayKey = "1405-09-12",
                scheduledAtMillis = now + 2 * 60 * 60_000L,
                status = OrderStatus.PENDING.name,
                customerName = "آینده فعال",
                customerPhone = "09121112233",
                originAddress = "مبدا ۱",
                destinationAddress = "مقصد ۱",
                reminderMinutesBefore = 30
            ),
            // Should NOT be scheduled (DELIVERED)
            OrderEntity(
                id = 102L,
                dayKey = "1405-09-12",
                scheduledAtMillis = now + 2 * 60 * 60_000L,
                status = OrderStatus.DELIVERED.name,
                customerName = "تحویل‌شده",
                customerPhone = "09121112234",
                originAddress = "مبدا ۲",
                destinationAddress = "مقصد ۲",
                reminderMinutesBefore = 30
            ),
            // Should NOT be scheduled (CANCELLED)
            OrderEntity(
                id = 103L,
                dayKey = "1405-09-12",
                scheduledAtMillis = now + 2 * 60 * 60_000L,
                status = OrderStatus.CANCELLED.name,
                customerName = "لغوشده",
                customerPhone = "09121112235",
                originAddress = "مبدا ۳",
                destinationAddress = "مقصد ۳",
                reminderMinutesBefore = 30
            ),
            // Should NOT be scheduled (trigger already in the past)
            OrderEntity(
                id = 104L,
                dayKey = "1405-09-12",
                scheduledAtMillis = now + 10 * 60_000L,
                status = OrderStatus.PENDING.name,
                customerName = "گذشته",
                customerPhone = "09121112236",
                originAddress = "مبدا ۴",
                destinationAddress = "مقصد ۴",
                reminderMinutesBefore = 30
            )
        )

        val count = PickupReminderScheduler.rescheduleAllUpcoming(context, orders, nowMillis = now)
        assertEquals(1, count)
        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)

        // Verify BootReceiver registration in manifest
        val pm = context.packageManager
        val bootReceivers = pm.queryBroadcastReceivers(Intent(Intent.ACTION_BOOT_COMPLETED), 0)
        val matchingBoot = bootReceivers.firstOrNull {
            it.activityInfo.name == PickupReminderBootReceiver::class.java.name
        }
        assertTrue("PickupReminderBootReceiver should handle BOOT_COMPLETED", matchingBoot != null)
        assertFalse("PickupReminderBootReceiver must be exported=false", matchingBoot!!.activityInfo.exported)

        val updateReceivers = pm.queryBroadcastReceivers(Intent(Intent.ACTION_MY_PACKAGE_REPLACED), 0)
        val matchingUpdate = updateReceivers.firstOrNull {
            it.activityInfo.name == PickupReminderBootReceiver::class.java.name
        }
        assertTrue("PickupReminderBootReceiver should handle MY_PACKAGE_REPLACED", matchingUpdate != null)
    }
}
