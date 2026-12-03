package com.niksirat.vantbar.data.model

enum class OrderStatus(val labelFa: String, val stepIndex: Int) {
    PENDING("در انتظار", 0),
    EN_ROUTE_PICKUP("در مسیر مبدا", 1),
    LOADED("بارگیری شد", 2),
    DELIVERED("تحویل شد", 3),
    CANCELLED("لغو شد", -1);

    fun nextStatus(): OrderStatus? = when (this) {
        PENDING -> EN_ROUTE_PICKUP
        EN_ROUTE_PICKUP -> LOADED
        LOADED -> DELIVERED
        DELIVERED, CANCELLED -> null
    }

    fun nextActionLabel(): String? = when (this) {
        PENDING -> "شروع حرکت به مبدا"
        EN_ROUTE_PICKUP -> "ثبت بارگیری"
        LOADED -> "ثبت تحویل بار"
        DELIVERED, CANCELLED -> null
    }

    companion object {
        fun fromName(name: String): OrderStatus =
            entries.find { it.name == name } ?: PENDING
    }
}

enum class PaymentMethod(val labelFa: String) {
    CASH("نقدی"),
    CARD("کارت‌خوان"),
    TRANSFER("کارت‌به‌کارت"),
    CREDIT("نسیه / طلب");

    companion object {
        fun fromName(name: String): PaymentMethod =
            entries.find { it.name == name } ?: CASH
    }
}

enum class ExpenseCategory(val labelFa: String, val colorHex: Long) {
    FUEL("سوخت و گاز", 0xFFD9550A),
    MAINTENANCE("تعمیر و سرویس", 0xFF0E6B5C),
    TOLL("عوارض و پارکینگ", 0xFF2E6F9E),
    WORKER("دستمزد کارگر", 0xFF8C4A9E),
    FOOD("غذا و چای", 0xFFC88A12),
    OTHER("سایر هزینه‌ها", 0xFF5D6D65);

    companion object {
        fun fromName(name: String): ExpenseCategory =
            entries.find { it.name == name } ?: OTHER
    }
}

enum class ThemeMode(val labelFa: String) {
    SYSTEM("هماهنگ با گوشی"),
    LIGHT("روشن"),
    DARK("تاریک");

    companion object {
        fun fromName(name: String): ThemeMode =
            entries.find { it.name == name } ?: SYSTEM
    }
}

enum class MapAppPreference(val labelFa: String) {
    ASK("همیشه بپرس"),
    BALAD("بلد"),
    GOOGLE_MAPS("گوگل‌مپ"),
    WAZE("ویز");

    companion object {
        fun fromName(name: String): MapAppPreference =
            entries.find { it.name == name } ?: ASK
    }
}
