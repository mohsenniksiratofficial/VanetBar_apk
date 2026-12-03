package com.niksirat.vantbar.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.niksirat.vantbar.MainActivity
import com.niksirat.vantbar.R
import com.niksirat.vantbar.data.local.OrderEntity
import com.niksirat.vantbar.data.local.VantBarDatabase
import com.niksirat.vantbar.data.model.OrderStatus
import com.niksirat.vantbar.util.JalaliCalendar
import com.niksirat.vantbar.util.PersianFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object PickupReminderScheduler {

    const val CHANNEL_ID = "vantbar_pickup_reminders"
    const val EXTRA_ORDER_ID = "extra_order_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_pickup),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_pickup_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun rescheduleAllUpcoming(
        context: Context,
        orders: List<OrderEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        ensureChannel(context)
        var scheduledCount = 0
        for (order in orders) {
            if (order.id <= 0L) continue
            if (order.reminderMinutesBefore <= 0) continue
            if (order.orderStatus == OrderStatus.DELIVERED || order.orderStatus == OrderStatus.CANCELLED) {
                continue
            }
            val triggerAt = order.scheduledAtMillis - (order.reminderMinutesBefore * 60_000L)
            if (triggerAt > nowMillis) {
                scheduleForOrder(context, order)
                scheduledCount++
            }
        }
        return scheduledCount
    }

    fun scheduleForOrder(context: Context, order: OrderEntity) {
        ensureChannel(context)
        if (order.id <= 0L) return
        if (order.reminderMinutesBefore <= 0 ||
            order.orderStatus == OrderStatus.DELIVERED ||
            order.orderStatus == OrderStatus.CANCELLED
        ) {
            cancelForOrder(context, order.id)
            return
        }

        val triggerAt = order.scheduledAtMillis - (order.reminderMinutesBefore * 60_000L)
        if (triggerAt <= System.currentTimeMillis()) {
            cancelForOrder(context, order.id)
            return
        }

        val timeStr = JalaliCalendar.formatTime(order.scheduledAtMillis)
        val title = "یادآور بارگیری • ساعت $timeStr"
        val body = "${order.customerName} — مبدا: ${order.originAddress}"

        val intent = Intent(context, PickupReminderReceiver::class.java).apply {
            putExtra(EXTRA_ORDER_ID, order.id)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            order.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    fun cancelForOrder(context: Context, orderId: Long) {
        val intent = Intent(context, PickupReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            orderId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun showTestNotification(context: Context): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            9999,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("یادآور وانت‌بار فعال است")
            .setContentText("هشدارهای آفلاین زمان بارگیری روی این گوشی با موفقیت کار می‌کنند.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(9999, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}

class PickupReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PickupReminderScheduler.ensureChannel(context)
        if (!PickupReminderScheduler.hasNotificationPermission(context)) return

        val orderId = intent.getLongExtra(PickupReminderScheduler.EXTRA_ORDER_ID, 0L)
        val title = intent.getStringExtra(PickupReminderScheduler.EXTRA_TITLE)
            ?: "یادآور بارگیری وانت‌بار"
        val body = intent.getStringExtra(PickupReminderScheduler.EXTRA_BODY)
            ?: "زمان حرکت برای بارگیری سفارش نزدیک است."

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(PickupReminderScheduler.EXTRA_ORDER_ID, orderId)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            orderId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, PickupReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(PersianFormat.toPersianDigits(title))
            .setContentText(PersianFormat.toPersianDigits(body))
            .setStyle(NotificationCompat.BigTextStyle().bigText(PersianFormat.toPersianDigits(body)))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(orderId.toInt().coerceAtLeast(1), notification)
        } catch (_: SecurityException) {
            // Ignored when permission revoked between scheduling and firing
        }
    }
}

class PickupReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val orders = VantBarDatabase.getInstance(appContext).orderDao().getAllOrdersSnapshot()
                PickupReminderScheduler.rescheduleAllUpcoming(appContext, orders)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
