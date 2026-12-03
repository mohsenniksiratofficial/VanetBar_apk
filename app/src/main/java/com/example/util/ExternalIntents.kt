package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.local.OrderEntity
import com.example.data.model.MapAppPreference
import com.example.domain.DaySummary

enum class NavigationLeg(val labelFa: String) {
    ORIGIN("مبدا (بارگیری)"),
    DESTINATION("مقصد (تخلیه)")
}

object ExternalIntents {

    fun dialPhone(context: Context, rawPhone: String) {
        val cleaned = PersianFormat.normalizePhone(rawPhone)
        if (cleaned.isBlank()) {
            Toast.makeText(context, "شماره تماس ثبت نشده است", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "برنامه تماس روی گوشی یافت نشد", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchNavigation(
        context: Context,
        address: String,
        targetApp: MapAppPreference
    ) {
        val cleanAddress = address.trim()
        if (cleanAddress.isBlank()) {
            Toast.makeText(context, "آدرس برای مسیریابی خالی است", Toast.LENGTH_SHORT).show()
            return
        }
        val encoded = Uri.encode(cleanAddress)
        val geoUri = Uri.parse("geo:0,0?q=$encoded")

        val primaryIntent = when (targetApp) {
            MapAppPreference.BALAD -> Intent(Intent.ACTION_VIEW, geoUri).apply {
                setPackage("ir.balad")
            }
            MapAppPreference.GOOGLE_MAPS -> Intent(
                Intent.ACTION_VIEW,
                Uri.parse("google.navigation:q=$encoded")
            ).apply {
                setPackage("com.google.android.apps.maps")
            }
            MapAppPreference.WAZE -> Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://waze.com/ul?q=$encoded&navigate=yes")
            ).apply {
                setPackage("com.waze")
            }
            MapAppPreference.ASK -> Intent(Intent.ACTION_VIEW, geoUri)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(primaryIntent)
        } catch (_: ActivityNotFoundException) {
            // Fallback to generic geo chooser so user always gets an installed navigation app
            val fallback = Intent(Intent.ACTION_VIEW, geoUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(Intent.createChooser(fallback, "انتخاب برنامه مسیریابی"))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(
                    context,
                    "برنامه نقشه (${targetApp.labelFa}) روی گوشی نصب نیست",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareText(context: Context, title: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(intent, "اشتراک‌گذاری").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "برنامه‌ای برای اشتراک‌گذاری یافت نشد", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildOrderReceiptText(
        order: OrderEntity,
        driverName: String,
        vehiclePlate: String
    ): String {
        val dateText = JalaliCalendar.parseDayKey(order.dayKey)?.formatFullWithWeekday()
            ?: PersianFormat.toPersianDigits(order.dayKey)
        val timeText = JalaliCalendar.formatTime(order.scheduledAtMillis)
        return buildString {
            appendLine("🚛 رسید سفارش وانت‌بار")
            appendLine("━━━━━━━━━━━━━━")
            appendLine("تاریخ: $dateText — ساعت $timeText")
            appendLine("وضعیت: ${order.orderStatus.labelFa}")
            appendLine("مشتری: ${order.customerName}")
            if (order.customerPhone.isNotBlank()) {
                appendLine("تلفن: ${PersianFormat.toPersianDigits(order.customerPhone)}")
            }
            appendLine("مبدا: ${order.originAddress}")
            appendLine("مقصد: ${order.destinationAddress}")
            if (order.cargoDescription.isNotBlank()) {
                appendLine("شرح بار: ${order.cargoDescription}")
            }
            if (order.workerCount > 0) {
                appendLine("کارگر کمکی: ${PersianFormat.toPersianDigits(order.workerCount.toString())} نفر")
            }
            appendLine("━━━━━━━━━━━━━━")
            appendLine("کرایه: ${PersianFormat.formatToman(order.fareAmount)}")
            if (order.extraAmount > 0L) {
                appendLine("اضافه‌بار / کارگر: ${PersianFormat.formatToman(order.extraAmount)}")
            }
            appendLine("جمع کل: ${PersianFormat.formatToman(order.totalAmount)}")
            appendLine("پرداخت‌شده: ${PersianFormat.formatToman(order.effectivePaid)} (${order.paymentType.labelFa})")
            if (order.remainingDebt > 0L) {
                appendLine("مانده طلب: ${PersianFormat.formatToman(order.remainingDebt)}")
            }
            if (driverName.isNotBlank() || vehiclePlate.isNotBlank()) {
                appendLine("━━━━━━━━━━━━━━")
                if (driverName.isNotBlank()) appendLine("راننده: $driverName")
                if (vehiclePlate.isNotBlank()) appendLine("پلاک: ${PersianFormat.toPersianDigits(vehiclePlate)}")
            }
        }.trim()
    }

    fun buildDaySummaryText(summary: DaySummary, driverName: String): String {
        return buildString {
            appendLine("📊 خلاصه عملکرد روزانه وانت‌بار")
            appendLine("تاریخ: ${summary.date.formatFullWithWeekday()}")
            if (driverName.isNotBlank()) appendLine("راننده: $driverName")
            appendLine("━━━━━━━━━━━━━━")
            appendLine("تعداد سرویس: ${PersianFormat.toPersianDigits(summary.orderCount.toString())} (تحویل‌شده: ${PersianFormat.toPersianDigits(summary.deliveredCount.toString())})")
            appendLine("کل کارکرد: ${PersianFormat.formatToman(summary.totalWork)}")
            appendLine("دریافتی واقعی: ${PersianFormat.formatToman(summary.totalReceived)}")
            appendLine("طلب مانده امروز: ${PersianFormat.formatToman(summary.totalDebt)}")
            appendLine("هزینه‌های امروز: ${PersianFormat.formatToman(summary.totalExpenses)}")
            appendLine("سود خالص نقدی: ${PersianFormat.formatToman(summary.netCashProfit)}")
        }.trim()
    }
}
