package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.OrderEntity
import com.example.data.model.ExpenseCategory
import com.example.data.model.MapAppPreference
import com.example.util.ExternalIntents
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.NavigationLeg
import com.example.util.PersianFormat
import java.util.Calendar

/**
 * Two-leg Map App Chooser sheet (Balad, Google Maps, Waze, Other) for Origin & Destination.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapChooserBottomSheet(
    order: OrderEntity,
    initialLeg: NavigationLeg = NavigationLeg.ORIGIN,
    preferredMapApp: MapAppPreference,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedLeg by remember { mutableStateOf(initialLeg) }

    val address = when (selectedLeg) {
        NavigationLeg.ORIGIN -> order.originAddress
        NavigationLeg.DESTINATION -> order.destinationAddress
    }

    val baladInstalled = remember { ExternalIntents.isPackageInstalled(context, "ir.balad") }
    val gmapsInstalled = remember { ExternalIntents.isPackageInstalled(context, "com.google.android.apps.maps") }
    val wazeInstalled = remember { ExternalIntents.isPackageInstalled(context, "com.waze") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "مسیریابی سفارش",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Two-leg segmented selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LegSelectCard(
                    title = "مرحله ۱: مبدا",
                    address = order.originAddress,
                    selected = selectedLeg == NavigationLeg.ORIGIN,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    onClick = { selectedLeg = NavigationLeg.ORIGIN },
                    modifier = Modifier.weight(1f)
                )
                LegSelectCard(
                    title = "مرحله ۲: مقصد",
                    address = order.destinationAddress,
                    selected = selectedLeg == NavigationLeg.DESTINATION,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { selectedLeg = NavigationLeg.DESTINATION },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "انتخاب مسیریاب برای ${selectedLeg.labelFa}:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            MapOptionRow(
                name = "مسیریاب بلد (Balad)",
                subtitle = if (baladInstalled) "نصب‌شده روی گوشی" else "باز کردن با انتخابگر سیستم",
                isPreferred = preferredMapApp == MapAppPreference.BALAD,
                onClick = {
                    onDismiss()
                    ExternalIntents.launchNavigation(context, address, MapAppPreference.BALAD)
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            MapOptionRow(
                name = "گوگل مپ (Google Maps)",
                subtitle = if (gmapsInstalled) "نصب‌شده روی گوشی" else "باز کردن با انتخابگر سیستم",
                isPreferred = preferredMapApp == MapAppPreference.GOOGLE_MAPS,
                onClick = {
                    onDismiss()
                    ExternalIntents.launchNavigation(context, address, MapAppPreference.GOOGLE_MAPS)
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            MapOptionRow(
                name = "ویز (Waze)",
                subtitle = if (wazeInstalled) "نصب‌شده روی گوشی" else "باز کردن با انتخابگر سیستم",
                isPreferred = preferredMapApp == MapAppPreference.WAZE,
                onClick = {
                    onDismiss()
                    ExternalIntents.launchNavigation(context, address, MapAppPreference.WAZE)
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            MapOptionRow(
                name = "سایر برنامه‌های نقشه",
                subtitle = "انتخاب از میان نقشه‌های نصب‌شده",
                isPreferred = false,
                onClick = {
                    onDismiss()
                    ExternalIntents.launchNavigation(context, address, MapAppPreference.ASK)
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun LegSelectCard(
    title: String,
    address: String,
    selected: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = address.ifBlank { "بدون آدرس" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MapOptionRow(
    name: String,
    subtitle: String,
    isPreferred: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Filled.Map,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isPreferred) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "پیش‌فرض",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Filled.Navigation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Full Offline Jalali (Shamsi) Calendar Date Picker & Day Archive Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JalaliDatePickerSheet(
    initialDate: JalaliDate,
    activeDayKeys: Set<String> = emptySet(),
    title: String = "انتخاب تاریخ شمسی (آرشیو روزها)",
    showClearButton: Boolean = false,
    onClear: (() -> Unit)? = null,
    onSelectDate: (JalaliDate) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { JalaliCalendar.today() }
    var displayYear by remember { mutableIntStateOf(initialDate.year) }
    var displayMonth by remember { mutableIntStateOf(initialDate.month) }

    val daysInMonth = JalaliCalendar.daysInJalaliMonth(displayYear, displayMonth)
    val firstDayGregorian = JalaliCalendar.jalaliToGregorian(JalaliDate(displayYear, displayMonth, 1))
    val startOffset = remember(displayYear, displayMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, firstDayGregorian.first)
            set(Calendar.MONTH, firstDayGregorian.second - 1)
            set(Calendar.DAY_OF_MONTH, firstDayGregorian.third)
        }
        // Saturday = 0, Sunday = 1, ..., Friday = 6
        when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (showClearButton && onClear != null) {
                    TextButton(onClick = {
                        onClear()
                        onDismiss()
                    }) {
                        Text("همه روزها")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick shortcuts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "دیروز" to JalaliCalendar.addDays(today, -1),
                    "امروز" to today,
                    "فردا" to JalaliCalendar.addDays(today, 1)
                ).forEach { (label, d) ->
                    FilterChip(
                        selected = d == initialDate,
                        onClick = {
                            onSelectDate(d)
                            onDismiss()
                        },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Month navigation row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (displayMonth == 1) {
                            displayMonth = 12
                            displayYear -= 1
                        } else {
                            displayMonth -= 1
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "ماه قبل")
                }
                Text(
                    text = "${JalaliCalendar.monthName(displayMonth)} ${PersianFormat.toPersianDigits(displayYear.toString())}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = {
                        if (displayMonth == 12) {
                            displayMonth = 1
                            displayYear += 1
                        } else {
                            displayMonth += 1
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "ماه بعد")
                }
            }

            // Weekday headers
            val weekLabels = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
            Row(modifier = Modifier.fillMaxWidth()) {
                weekLabels.forEach { w ->
                    Text(
                        text = w,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Calendar grid (6 rows max)
            val totalCells = startOffset + daysInMonth
            val rows = (totalCells + 6) / 7
            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - startOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val cellDate = JalaliDate(displayYear, displayMonth, dayNum)
                            val isSelected = cellDate == initialDate
                            val isToday = cellDate == today
                            val hasOrders = cellDate.dayKey in activeDayKeys
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.secondaryContainer
                                            else -> androidx.compose.ui.graphics.Color.Transparent
                                        }
                                    )
                                    .clickable {
                                        onSelectDate(cellDate)
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = PersianFormat.toPersianDigits(dayNum.toString()),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            isToday -> MaterialTheme.colorScheme.onSecondaryContainer
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (hasOrders) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.secondary
                                                )
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Bottom sheet to quickly log a driver expense (fuel, maintenance, toll, worker, food, other).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddExpenseSheet(
    defaultDate: JalaliDate = JalaliCalendar.today(),
    onSave: (dayKey: String, category: ExpenseCategory, amount: Long, title: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf(ExpenseCategory.FUEL) }
    var amountText by remember { mutableStateOf("") }
    var titleText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "ثبت هزینه جدید",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "تاریخ: ${defaultDate.formatFullWithWeekday()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "دسته‌بندی هزینه",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExpenseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.labelFa) }
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    errorText = null
                },
                label = { Text("مبلغ (تومان)") },
                placeholder = { Text("مثلاً ۱۵۰۰۰۰") },
                supportingText = {
                    val parsed = PersianFormat.parseLongDigits(amountText)
                    if (parsed > 0L) {
                        Text(PersianFormat.formatToman(parsed))
                    }
                },
                isError = errorText != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            OutlinedTextField(
                value = titleText,
                onValueChange = { titleText = it },
                label = { Text("عنوان (اختیاری)") },
                placeholder = { Text("مثلاً بنزین جایگاه آزادی") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_title_input")
            )

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("توضیحات (اختیاری)") },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val parsed = PersianFormat.parseLongDigits(amountText)
                    if (parsed <= 0L) {
                        errorText = "لطفاً مبلغ معتبر وارد کنید"
                    } else {
                        onSave(defaultDate.dayKey, category, parsed, titleText, noteText)
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("save_expense_button")
            ) {
                Text("ذخیره هزینه", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
