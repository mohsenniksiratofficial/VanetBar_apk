package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerEntity
import com.example.data.local.OrderEntity
import com.example.data.model.PaymentMethod
import com.example.ui.components.JalaliDatePickerSheet
import com.example.ui.components.RouteTimelineView
import com.example.ui.components.VantCard
import com.example.ui.components.VantDarkHeader
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.PersianFormat
import java.util.Calendar

private val FORM_STEPS = listOf("مشتری و زمان", "مسیر", "شرح بار", "کرایه و پرداخت")

/**
 * Full-screen 4-step Order Form (Create / Edit) with customer memory autofill,
 * Jalali calendar, keyboard-safe insets, and BackHandler navigation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderFormScreen(
    existingOrder: OrderEntity?,
    prefillCustomer: CustomerEntity?,
    defaultDate: JalaliDate,
    defaultReminderMinutes: Int,
    customers: List<CustomerEntity>,
    activeDayKeys: Set<String>,
    onSave: (OrderEntity) -> Unit,
    onClose: () -> Unit
) {
    val isEditing = existingOrder != null
    var step by remember { mutableIntStateOf(0) }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Initial date & time
    val initialDate = remember(existingOrder, defaultDate) {
        existingOrder?.let { JalaliCalendar.parseDayKey(it.dayKey) } ?: defaultDate
    }
    val initialHourMin = remember(existingOrder) {
        if (existingOrder != null) {
            JalaliCalendar.getHourMinute(existingOrder.scheduledAtMillis)
        } else {
            val cal = Calendar.getInstance()
            val nextHour = (cal.get(Calendar.HOUR_OF_DAY) + 1).coerceAtMost(23)
            nextHour to 0
        }
    }

    // Step 1 state
    var customerName by remember {
        mutableStateOf(existingOrder?.customerName ?: prefillCustomer?.name ?: "")
    }
    var customerPhone by remember {
        mutableStateOf(existingOrder?.customerPhone ?: prefillCustomer?.phone ?: "")
    }
    var selectedCustomerMemory by remember { mutableStateOf(prefillCustomer) }
    var selectedDate by remember { mutableStateOf(initialDate) }
    var selectedHour by remember { mutableIntStateOf(initialHourMin.first) }
    var selectedMinute by remember { mutableIntStateOf(initialHourMin.second) }
    var reminderMinutes by remember {
        mutableIntStateOf(existingOrder?.reminderMinutesBefore ?: defaultReminderMinutes)
    }

    // Step 2 state
    var originAddress by remember {
        mutableStateOf(existingOrder?.originAddress ?: "")
    }
    var originNote by remember { mutableStateOf(existingOrder?.originNote ?: "") }
    var destinationAddress by remember {
        mutableStateOf(existingOrder?.destinationAddress ?: "")
    }
    var destinationNote by remember { mutableStateOf(existingOrder?.destinationNote ?: "") }

    // Step 3 state
    var cargoDescription by remember { mutableStateOf(existingOrder?.cargoDescription ?: "") }
    var workerCount by remember { mutableIntStateOf(existingOrder?.workerCount ?: 0) }
    var notes by remember { mutableStateOf(existingOrder?.notes ?: "") }

    // Step 4 state
    var fareText by remember {
        mutableStateOf(existingOrder?.fareAmount?.takeIf { it > 0L }?.toString() ?: "")
    }
    var extraText by remember {
        mutableStateOf(existingOrder?.extraAmount?.takeIf { it > 0L }?.toString() ?: "")
    }
    var paidText by remember {
        mutableStateOf(existingOrder?.paidAmount?.takeIf { it > 0L }?.toString() ?: "")
    }
    var paymentMethod by remember {
        mutableStateOf(existingOrder?.paymentType ?: PaymentMethod.CASH)
    }
    var paidManuallyEdited by remember { mutableStateOf(isEditing) }

    val fareAmount = PersianFormat.parseLongDigits(fareText)
    val extraAmount = PersianFormat.parseLongDigits(extraText)
    val totalAmount = fareAmount + extraAmount
    val paidAmount = if (!paidManuallyEdited && paymentMethod != PaymentMethod.CREDIT) {
        totalAmount
    } else if (!paidManuallyEdited && paymentMethod == PaymentMethod.CREDIT) {
        0L
    } else {
        PersianFormat.parseLongDigits(paidText).coerceAtMost(totalAmount)
    }
    val remainingDebt = (totalAmount - paidAmount).coerceAtLeast(0L)

    // Matching saved customers for autofill
    val suggestedCustomers = remember(customerName, customerPhone, customers) {
        val qName = customerName.trim()
        val qPhone = PersianFormat.toLatinDigits(customerPhone.trim())
        if (qName.isBlank() && qPhone.isBlank()) {
            customers.take(4)
        } else {
            customers.filter { c ->
                (qName.isNotBlank() && c.name.contains(qName, ignoreCase = true)) ||
                    (qPhone.isNotBlank() && c.phone.contains(qPhone))
            }.take(4)
        }
    }

    BackHandler {
        if (step > 0) {
            step -= 1
            validationError = null
        } else {
            onClose()
        }
    }

    fun validateStep(currentStep: Int): Boolean {
        validationError = null
        return when (currentStep) {
            0 -> {
                if (customerName.trim().isBlank()) {
                    validationError = "نام مشتری را وارد کنید"
                    false
                } else true
            }
            1 -> {
                if (originAddress.trim().isBlank() || destinationAddress.trim().isBlank()) {
                    validationError = "آدرس مبدا و مقصد هر دو الزامی هستند"
                    false
                } else true
            }
            2 -> true
            3 -> {
                if (fareAmount <= 0L) {
                    validationError = "مبلغ کرایه باید بیشتر از صفر باشد"
                    false
                } else true
            }
            else -> true
        }
    }

    fun submitOrder() {
        if (!validateStep(0)) { step = 0; return }
        if (!validateStep(1)) { step = 1; return }
        if (!validateStep(3)) { step = 3; return }

        val scheduledMillis = JalaliCalendar.toEpochMillis(
            date = selectedDate,
            hour = selectedHour,
            minute = selectedMinute
        )
        val finalPaid = if (paymentMethod == PaymentMethod.CREDIT && !paidManuallyEdited) {
            0L
        } else {
            paidAmount.coerceIn(0L, totalAmount)
        }

        val entity = if (existingOrder != null) {
            existingOrder.copy(
                dayKey = selectedDate.dayKey,
                scheduledAtMillis = scheduledMillis,
                customerName = customerName.trim(),
                customerPhone = PersianFormat.normalizePhone(customerPhone),
                originAddress = originAddress.trim(),
                originNote = originNote.trim(),
                destinationAddress = destinationAddress.trim(),
                destinationNote = destinationNote.trim(),
                cargoDescription = cargoDescription.trim(),
                workerCount = workerCount,
                fareAmount = fareAmount,
                extraAmount = extraAmount,
                paidAmount = finalPaid,
                paymentMethod = paymentMethod.name,
                notes = notes.trim(),
                reminderMinutesBefore = reminderMinutes
            )
        } else {
            OrderEntity(
                dayKey = selectedDate.dayKey,
                scheduledAtMillis = scheduledMillis,
                customerName = customerName.trim(),
                customerPhone = PersianFormat.normalizePhone(customerPhone),
                originAddress = originAddress.trim(),
                originNote = originNote.trim(),
                destinationAddress = destinationAddress.trim(),
                destinationNote = destinationNote.trim(),
                cargoDescription = cargoDescription.trim(),
                workerCount = workerCount,
                fareAmount = fareAmount,
                extraAmount = extraAmount,
                paidAmount = finalPaid,
                paymentMethod = paymentMethod.name,
                notes = notes.trim(),
                reminderMinutesBefore = reminderMinutes
            )
        }
        onSave(entity)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        VantDarkHeader(
            title = if (isEditing) "ویرایش سفارش" else "ثبت سفارش جدید",
            subtitle = "گام ${PersianFormat.toPersianDigits((step + 1).toString())} از ۴ • ${FORM_STEPS[step]}",
            onBack = {
                if (step > 0) {
                    step -= 1
                    validationError = null
                } else {
                    onClose()
                }
            },
            bottomContent = {
                // 4-step indicator bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FORM_STEPS.forEachIndexed { idx, label ->
                        val isCurrent = idx == step
                        val isDone = idx < step
                        Surface(
                            onClick = {
                                if (idx <= step || validateStep(step)) {
                                    step = idx
                                    validationError = null
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isCurrent -> MaterialTheme.colorScheme.primary
                                isDone -> MaterialTheme.colorScheme.secondary
                                else -> Color.White.copy(alpha = 0.12f)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (isDone) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    } else {
                                        Text(
                                            text = PersianFormat.toPersianDigits((idx + 1).toString()),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                                Text(
                                    text = label.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = if (isCurrent || isDone) 1f else 0.72f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        )

        // Scrollable form body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (validationError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "order_form_step"
            ) { currentStep ->
                when (currentStep) {
                    0 -> {
                        // STEP 1: Customer & Time
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            VantCard {
                                Text(
                                    text = "مشخصات مشتری",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = customerName,
                                    onValueChange = {
                                        customerName = it
                                        validationError = null
                                    },
                                    label = { Text("نام مشتری *") },
                                    placeholder = { Text("مثلاً آقای رضایی") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("form_customer_name")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = customerPhone,
                                    onValueChange = { customerPhone = it },
                                    label = { Text("شماره تماس") },
                                    placeholder = { Text("۰۹۱۲۳۴۵۶۷۸۹") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("form_customer_phone")
                                )

                                // Customer memory autofill suggestions
                                if (suggestedCustomers.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "انتخاب سریع از حافظه مشتریان:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        suggestedCustomers.forEach { c ->
                                            Surface(
                                                onClick = {
                                                    customerName = c.name
                                                    customerPhone = c.phone
                                                    selectedCustomerMemory = c
                                                    validationError = null
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                                                )
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Person,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Column {
                                                        Text(
                                                            text = c.name,
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                                        )
                                                        Text(
                                                            text = PersianFormat.toPersianDigits(c.phone),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            VantCard {
                                Text(
                                    text = "تاریخ و ساعت بارگیری",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    onClick = { showDatePicker = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.CalendarMonth,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = selectedDate.formatFullWithWeekday(),
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        }
                                        Text(
                                            text = "تغییر",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                // Hour & Minute stepper
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TimeStepperBox(
                                        label = "ساعت",
                                        value = PersianFormat.toPersianDigits(String.format("%02d", selectedHour)),
                                        onMinus = { selectedHour = (selectedHour + 23) % 24 },
                                        onPlus = { selectedHour = (selectedHour + 1) % 24 },
                                        modifier = Modifier.weight(1f)
                                    )
                                    TimeStepperBox(
                                        label = "دقیقه",
                                        value = PersianFormat.toPersianDigits(String.format("%02d", selectedMinute)),
                                        onMinus = { selectedMinute = (selectedMinute + 45) % 60 },
                                        onPlus = { selectedMinute = (selectedMinute + 15) % 60 },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "یادآور آفلاین قبل از بارگیری:",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        0 to "خاموش",
                                        15 to "۱۵ دقیقه قبل",
                                        30 to "۳۰ دقیقه قبل",
                                        60 to "۱ ساعت قبل"
                                    ).forEach { (mins, label) ->
                                        FilterChip(
                                            selected = reminderMinutes == mins,
                                            onClick = { reminderMinutes = mins },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // STEP 2: Origin & Destination
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            val mem = selectedCustomerMemory
                            if (mem != null && (mem.lastOriginAddress.isNotBlank() || mem.lastDestinationAddress.isNotBlank())) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "آدرس‌های قبلی ${mem.name}:",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (mem.lastOriginAddress.isNotBlank()) {
                                                FilterChip(
                                                    selected = originAddress == mem.lastOriginAddress,
                                                    onClick = { originAddress = mem.lastOriginAddress },
                                                    label = { Text("مبدا قبلی") }
                                                )
                                            }
                                            if (mem.lastDestinationAddress.isNotBlank()) {
                                                FilterChip(
                                                    selected = destinationAddress == mem.lastDestinationAddress,
                                                    onClick = { destinationAddress = mem.lastDestinationAddress },
                                                    label = { Text("مقصد قبلی") }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            VantCard {
                                Text(text = "نشانی مبدا (بارگیری)", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = originAddress,
                                    onValueChange = {
                                        originAddress = it
                                        validationError = null
                                    },
                                    label = { Text("آدرس مبدا *") },
                                    placeholder = { Text("مثلاً خیابان آزادی، پلاک ۴۲") },
                                    maxLines = 3,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("form_origin_address")
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = originNote,
                                    onValueChange = { originNote = it },
                                    label = { Text("جزئیات مبدا (طبقه، آسانسور، تحویل‌دهنده)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            VantCard {
                                Text(text = "نشانی مقصد (تخلیه)", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = destinationAddress,
                                    onValueChange = {
                                        destinationAddress = it
                                        validationError = null
                                    },
                                    label = { Text("آدرس مقصد *") },
                                    placeholder = { Text("مثلاً سعادت‌آباد، بلوار دریا") },
                                    maxLines = 3,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("form_destination_address")
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = destinationNote,
                                    onValueChange = { destinationNote = it },
                                    label = { Text("جزئیات مقصد (گیرنده، طبقه)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (originAddress.isNotBlank() || destinationAddress.isNotBlank()) {
                                VantCard {
                                    Text(
                                        text = "پیش‌نمایش مسیر",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    RouteTimelineView(
                                        origin = originAddress,
                                        destination = destinationAddress,
                                        originNote = originNote,
                                        destinationNote = destinationNote
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        // STEP 3: Cargo & Workers
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            VantCard {
                                Text(text = "شرح بار و محموله", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = cargoDescription,
                                    onValueChange = { cargoDescription = it },
                                    label = { Text("نوع بار") },
                                    placeholder = { Text("مثلاً یخچال، مبل، کارتن بسته") },
                                    maxLines = 2,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("form_cargo_description")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "اسباب‌کشی",
                                        "کارتن و بسته",
                                        "مبلمان",
                                        "لوازم خانگی",
                                        "مصالح ساختمانی",
                                        "قطعات و ابزار"
                                    ).forEach { preset ->
                                        FilterChip(
                                            selected = cargoDescription == preset,
                                            onClick = { cargoDescription = preset },
                                            label = { Text(preset) }
                                        )
                                    }
                                }
                            }

                            VantCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "کارگر کمکی",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "تعداد نیروی بارگیری همراه",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        IconButton(
                                            onClick = { workerCount = (workerCount - 1).coerceAtLeast(0) },
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Icon(Icons.Filled.Remove, contentDescription = "کاهش کارگر")
                                        }
                                        Text(
                                            text = PersianFormat.toPersianDigits(workerCount.toString()),
                                            style = MaterialTheme.typography.titleLarge,
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                        IconButton(
                                            onClick = { workerCount = (workerCount + 1).coerceAtMost(6) },
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                        ) {
                                            Icon(
                                                Icons.Filled.Add,
                                                contentDescription = "افزایش کارگر",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            VantCard {
                                OutlinedTextField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    label = { Text("یادداشت راننده (اختیاری)") },
                                    placeholder = { Text("نکات مهم، مسیر جایگزین، هماهنگی...") },
                                    maxLines = 3,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    else -> {
                        // STEP 4: Fare, Payment & Debt Calculation
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            VantCard {
                                Text(text = "مبلغ کرایه و اضافه‌کار", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = fareText,
                                    onValueChange = {
                                        fareText = it
                                        validationError = null
                                    },
                                    label = { Text("کرایه اصلی (تومان) *") },
                                    placeholder = { Text("مثلاً ۴۵۰۰۰۰") },
                                    supportingText = {
                                        if (fareAmount > 0L) Text(PersianFormat.formatToman(fareAmount))
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("form_fare_amount")
                                )

                                // Quick fare presets
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(250_000L, 400_000L, 600_000L, 850_000L, 1_200_000L).forEach { preset ->
                                        FilterChip(
                                            selected = fareAmount == preset,
                                            onClick = {
                                                fareText = preset.toString()
                                                validationError = null
                                            },
                                            label = { Text(PersianFormat.formatCompactToman(preset)) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = extraText,
                                    onValueChange = { extraText = it },
                                    label = { Text("هزینه اضافی / کارگر / توقف (تومان)") },
                                    placeholder = { Text("۰") },
                                    supportingText = {
                                        if (extraAmount > 0L) Text(PersianFormat.formatToman(extraAmount))
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            VantCard {
                                Text(text = "نحوه پرداخت و دریافتی", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PaymentMethod.entries.forEach { method ->
                                        FilterChip(
                                            selected = paymentMethod == method,
                                            onClick = {
                                                paymentMethod = method
                                                if (method == PaymentMethod.CREDIT) {
                                                    paidManuallyEdited = true
                                                    paidText = "0"
                                                } else if (!paidManuallyEdited) {
                                                    paidText = totalAmount.toString()
                                                }
                                            },
                                            label = { Text(method.labelFa) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = if (paidManuallyEdited) paidText else totalAmount.takeIf { it > 0L }?.toString() ?: "",
                                    onValueChange = {
                                        paidManuallyEdited = true
                                        paidText = it
                                    },
                                    label = { Text("مبلغ دریافت‌شده تا الان (تومان)") },
                                    supportingText = {
                                        Text(PersianFormat.formatToman(paidAmount))
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("form_paid_amount")
                                )

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = paidAmount == totalAmount && totalAmount > 0L,
                                        onClick = {
                                            paidManuallyEdited = true
                                            paidText = totalAmount.toString()
                                            if (paymentMethod == PaymentMethod.CREDIT) {
                                                paymentMethod = PaymentMethod.CASH
                                            }
                                        },
                                        label = { Text("پرداخت کامل") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = paidAmount == (totalAmount / 2) && totalAmount > 0L,
                                        onClick = {
                                            paidManuallyEdited = true
                                            paidText = (totalAmount / 2).toString()
                                        },
                                        label = { Text("بیعانه ۵۰٪") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = paidAmount == 0L && totalAmount > 0L,
                                        onClick = {
                                            paidManuallyEdited = true
                                            paidText = "0"
                                            paymentMethod = PaymentMethod.CREDIT
                                        },
                                        label = { Text("تماماً طلب") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Summary confirmation card
                            VantCard(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            ) {
                                SummaryLine("جمع کل سفارش", PersianFormat.formatToman(totalAmount), bold = true)
                                Spacer(modifier = Modifier.height(6.dp))
                                SummaryLine(
                                    "دریافتی ثبت‌شده",
                                    PersianFormat.formatToman(paidAmount),
                                    valueColor = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                Spacer(modifier = Modifier.height(6.dp))
                                SummaryLine(
                                    "مانده طلب از مشتری",
                                    PersianFormat.formatToman(remainingDebt),
                                    bold = true,
                                    valueColor = if (remainingDebt > 0L) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom Step Bar (respects navigationBars & keyboard)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = {
                            step -= 1
                            validationError = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.4f)
                            .heightIn(min = 52.dp)
                            .testTag("form_prev_step_button")
                    ) {
                        Text("قبلی", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Button(
                    onClick = {
                        if (step < FORM_STEPS.lastIndex) {
                            if (validateStep(step)) {
                                step += 1
                            }
                        } else {
                            submitOrder()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (step == FORM_STEPS.lastIndex) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(if (step > 0) 0.6f else 1f)
                        .heightIn(min = 52.dp)
                        .testTag(if (step == FORM_STEPS.lastIndex) "form_submit_button" else "form_next_step_button")
                ) {
                    Text(
                        text = if (step < FORM_STEPS.lastIndex) "مرحله بعد"
                        else if (isEditing) "ذخیره تغییرات" else "ثبت نهایی سفارش",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        JalaliDatePickerSheet(
            initialDate = selectedDate,
            activeDayKeys = activeDayKeys,
            title = "انتخاب تاریخ بارگیری",
            onSelectDate = { selectedDate = it },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun TimeStepperBox(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onMinus,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "کاهش $label")
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                IconButton(
                    onClick = onPlus,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "افزایش $label")
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = valueColor
        )
    }
}
