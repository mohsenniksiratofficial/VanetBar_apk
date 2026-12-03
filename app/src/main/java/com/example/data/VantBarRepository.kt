package com.example.data

import androidx.room.withTransaction
import com.example.data.local.CustomerEntity
import com.example.data.local.DebtPaymentEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.OrderEntity
import com.example.data.local.VantBarDatabase
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.util.JalaliCalendar
import com.example.util.PersianFormat
import kotlinx.coroutines.flow.Flow

class VantBarRepository(private val db: VantBarDatabase) {

    val ordersFlow: Flow<List<OrderEntity>> = db.orderDao().observeAllOrders()
    val customersFlow: Flow<List<CustomerEntity>> = db.customerDao().observeAllCustomers()
    val expensesFlow: Flow<List<ExpenseEntity>> = db.expenseDao().observeAllExpenses()
    val debtPaymentsFlow: Flow<List<DebtPaymentEntity>> = db.debtPaymentDao().observeAllPayments()

    suspend fun saveOrder(order: OrderEntity): Long {
        return db.withTransaction {
            val isNew = order.id == 0L
            val savedId = if (isNew) {
                db.orderDao().insertOrder(order)
            } else {
                db.orderDao().updateOrder(order)
                order.id
            }

            // Upsert into customer memory if phone is present
            val normalizedPhone = PersianFormat.normalizePhone(order.customerPhone)
            if (normalizedPhone.isNotBlank() && order.customerName.isNotBlank()) {
                val existing = db.customerDao().getByPhone(normalizedPhone)
                val updatedCustomer = if (existing != null) {
                    existing.copy(
                        name = order.customerName.trim(),
                        lastOriginAddress = order.originAddress.ifBlank { existing.lastOriginAddress },
                        lastDestinationAddress = order.destinationAddress.ifBlank { existing.lastDestinationAddress },
                        orderCount = if (isNew) existing.orderCount + 1 else existing.orderCount,
                        lastOrderAtMillis = System.currentTimeMillis()
                    )
                } else {
                    CustomerEntity(
                        phone = normalizedPhone,
                        name = order.customerName.trim(),
                        lastOriginAddress = order.originAddress,
                        lastDestinationAddress = order.destinationAddress,
                        orderCount = 1,
                        lastOrderAtMillis = System.currentTimeMillis()
                    )
                }
                db.customerDao().upsert(updatedCustomer)
            }
            savedId
        }
    }

    suspend fun updateOrderStatus(orderId: Long, newStatus: OrderStatus) {
        db.withTransaction {
            val existing = db.orderDao().getOrderById(orderId) ?: return@withTransaction
            val now = System.currentTimeMillis()
            val updated = when (newStatus) {
                OrderStatus.PENDING -> existing.copy(
                    status = OrderStatus.PENDING.name,
                    cancelledAtMillis = null
                )
                OrderStatus.EN_ROUTE_PICKUP -> existing.copy(
                    status = OrderStatus.EN_ROUTE_PICKUP.name,
                    enRouteAtMillis = existing.enRouteAtMillis ?: now,
                    cancelledAtMillis = null
                )
                OrderStatus.LOADED -> existing.copy(
                    status = OrderStatus.LOADED.name,
                    enRouteAtMillis = existing.enRouteAtMillis ?: now,
                    loadedAtMillis = existing.loadedAtMillis ?: now,
                    cancelledAtMillis = null
                )
                OrderStatus.DELIVERED -> existing.copy(
                    status = OrderStatus.DELIVERED.name,
                    enRouteAtMillis = existing.enRouteAtMillis ?: now,
                    loadedAtMillis = existing.loadedAtMillis ?: now,
                    deliveredAtMillis = now,
                    cancelledAtMillis = null
                )
                OrderStatus.CANCELLED -> existing.copy(
                    status = OrderStatus.CANCELLED.name,
                    cancelledAtMillis = now
                )
            }
            db.orderDao().updateOrder(updated)
        }
    }

    suspend fun deleteOrder(orderId: Long) {
        db.withTransaction {
            db.debtPaymentDao().deleteForOrder(orderId)
            db.orderDao().deleteOrderById(orderId)
        }
    }

    /**
     * Settles an amount against a single order and logs a DebtPaymentEntity.
     */
    suspend fun settleSingleOrderDebt(
        orderId: Long,
        amount: Long,
        method: PaymentMethod,
        note: String = ""
    ) {
        if (amount <= 0L) return
        db.withTransaction {
            val order = db.orderDao().getOrderById(orderId) ?: return@withTransaction
            if (order.isCancelled) return@withTransaction
            val remaining = order.remainingDebt
            if (remaining <= 0L) return@withTransaction
            val applied = amount.coerceAtMost(remaining)
            val newPaid = order.effectivePaid + applied
            val updatedMethod = if (order.paymentType == PaymentMethod.CREDIT && newPaid >= order.totalAmount) {
                method.name
            } else {
                order.paymentMethod
            }
            db.orderDao().updateOrder(
                order.copy(
                    paidAmount = newPaid,
                    paymentMethod = updatedMethod
                )
            )
            db.debtPaymentDao().insertPayment(
                DebtPaymentEntity(
                    orderId = order.id,
                    customerPhone = order.normalizedPhone,
                    customerName = order.customerName,
                    amount = applied,
                    method = method.name,
                    paidAtMillis = System.currentTimeMillis(),
                    dayKey = JalaliCalendar.today().dayKey,
                    note = note.trim()
                )
            )
        }
    }

    /**
     * Settles an amount across a customer's unpaid orders (oldest first) atomically.
     */
    suspend fun settleCustomerDebts(
        customerGroupKey: String,
        amount: Long,
        method: PaymentMethod,
        note: String = ""
    ) {
        if (amount <= 0L) return
        db.withTransaction {
            val unpaidOrders = db.orderDao().getAllOrdersSnapshot()
                .filter { !it.isCancelled && it.remainingDebt > 0L && it.customerGroupKey == customerGroupKey }
                .sortedWith(compareBy<OrderEntity> { it.dayKey }.thenBy { it.scheduledAtMillis })

            var leftover = amount
            val todayKey = JalaliCalendar.today().dayKey
            val now = System.currentTimeMillis()
            for (order in unpaidOrders) {
                if (leftover <= 0L) break
                val applied = leftover.coerceAtMost(order.remainingDebt)
                if (applied > 0L) {
                    val newPaid = order.effectivePaid + applied
                    val updatedMethod = if (order.paymentType == PaymentMethod.CREDIT && newPaid >= order.totalAmount) {
                        method.name
                    } else {
                        order.paymentMethod
                    }
                    db.orderDao().updateOrder(
                        order.copy(paidAmount = newPaid, paymentMethod = updatedMethod)
                    )
                    db.debtPaymentDao().insertPayment(
                        DebtPaymentEntity(
                            orderId = order.id,
                            customerPhone = order.normalizedPhone,
                            customerName = order.customerName,
                            amount = applied,
                            method = method.name,
                            paidAtMillis = now,
                            dayKey = todayKey,
                            note = note.trim()
                        )
                    )
                    leftover -= applied
                }
            }
        }
    }

    suspend fun addExpense(expense: ExpenseEntity): Long =
        db.expenseDao().insertExpense(expense)

    suspend fun deleteExpense(id: Long) =
        db.expenseDao().deleteExpenseById(id)

    suspend fun deleteCustomer(phone: String) =
        db.customerDao().deleteByPhone(phone)

    suspend fun getSnapshot(): BackupSnapshot {
        return BackupSnapshot(
            orders = db.orderDao().getAllOrdersSnapshot(),
            customers = db.customerDao().getAllCustomersSnapshot(),
            expenses = db.expenseDao().getAllExpensesSnapshot(),
            debtPayments = db.debtPaymentDao().getAllPaymentsSnapshot()
        )
    }

    suspend fun restoreSnapshot(snapshot: BackupSnapshot, replaceExisting: Boolean) {
        db.withTransaction {
            if (replaceExisting) {
                db.debtPaymentDao().clearAll()
                db.orderDao().clearAll()
                db.expenseDao().clearAll()
                db.customerDao().clearAll()
            }
            if (snapshot.customers.isNotEmpty()) {
                db.customerDao().upsertAll(snapshot.customers)
            }
            if (snapshot.orders.isNotEmpty()) {
                val ordersToInsert = if (replaceExisting) snapshot.orders else snapshot.orders.map { it.copy(id = 0L) }
                db.orderDao().insertOrders(ordersToInsert)
            }
            if (snapshot.expenses.isNotEmpty()) {
                val expensesToInsert = if (replaceExisting) snapshot.expenses else snapshot.expenses.map { it.copy(id = 0L) }
                db.expenseDao().insertExpenses(expensesToInsert)
            }
            if (snapshot.debtPayments.isNotEmpty()) {
                val paymentsToInsert = if (replaceExisting) snapshot.debtPayments else snapshot.debtPayments.map { it.copy(id = 0L) }
                db.debtPaymentDao().insertPayments(paymentsToInsert)
            }
        }
    }
}

data class BackupSnapshot(
    val orders: List<OrderEntity>,
    val customers: List<CustomerEntity>,
    val expenses: List<ExpenseEntity>,
    val debtPayments: List<DebtPaymentEntity>
)
