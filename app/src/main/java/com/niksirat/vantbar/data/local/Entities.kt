package com.niksirat.vantbar.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.niksirat.vantbar.data.model.ExpenseCategory
import com.niksirat.vantbar.data.model.OrderStatus
import com.niksirat.vantbar.data.model.PaymentMethod
import com.niksirat.vantbar.util.PersianFormat

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dayKey: String,
    val scheduledAtMillis: Long,
    val status: String = OrderStatus.PENDING.name,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val enRouteAtMillis: Long? = null,
    val loadedAtMillis: Long? = null,
    val deliveredAtMillis: Long? = null,
    val cancelledAtMillis: Long? = null,
    val customerName: String,
    val customerPhone: String,
    val originAddress: String,
    val originNote: String = "",
    val destinationAddress: String,
    val destinationNote: String = "",
    val cargoDescription: String = "",
    val workerCount: Int = 0,
    val fareAmount: Long = 0L,
    val extraAmount: Long = 0L,
    val paidAmount: Long = 0L,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val notes: String = "",
    val reminderMinutesBefore: Int = 30
) {
    val orderStatus: OrderStatus get() = OrderStatus.fromName(status)
    val paymentType: PaymentMethod get() = PaymentMethod.fromName(paymentMethod)
    val isCancelled: Boolean get() = orderStatus == OrderStatus.CANCELLED
    val totalAmount: Long get() = (fareAmount + extraAmount).coerceAtLeast(0L)
    val effectiveTotal: Long get() = if (isCancelled) 0L else totalAmount
    val effectivePaid: Long get() = if (isCancelled) 0L else paidAmount.coerceIn(0L, totalAmount)
    val remainingDebt: Long get() = if (isCancelled) 0L else (totalAmount - effectivePaid).coerceAtLeast(0L)
    val normalizedPhone: String get() = PersianFormat.normalizePhone(customerPhone)
    val customerGroupKey: String
        get() = if (normalizedPhone.isNotBlank()) "p:$normalizedPhone"
        else "n:${customerName.trim().lowercase()}"
}

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val phone: String,
    val name: String,
    val lastOriginAddress: String = "",
    val lastDestinationAddress: String = "",
    val orderCount: Int = 1,
    val lastOrderAtMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dayKey: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val category: String = ExpenseCategory.FUEL.name,
    val amount: Long,
    val title: String,
    val note: String = ""
) {
    val expenseCategory: ExpenseCategory get() = ExpenseCategory.fromName(category)
}

@Entity(tableName = "debt_payments")
data class DebtPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderId: Long,
    val customerPhone: String,
    val customerName: String,
    val amount: Long,
    val method: String = PaymentMethod.CASH.name,
    val paidAtMillis: Long = System.currentTimeMillis(),
    val dayKey: String,
    val note: String = ""
) {
    val paymentMethod: PaymentMethod get() = PaymentMethod.fromName(method)
}
