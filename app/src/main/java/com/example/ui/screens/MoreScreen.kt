package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.MapAppPreference
import com.example.data.model.ThemeMode
import com.example.notifications.PickupReminderScheduler
import com.example.ui.VantBarUiState
import com.example.ui.components.VantCard
import com.example.ui.components.VantDarkHeader
import com.example.util.ExternalIntents
import com.example.util.JalaliCalendar
import com.example.util.PersianFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    uiState: VantBarUiState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetPreferredMapApp: (MapAppPreference) -> Unit,
    onSetDefaultReminder: (Int) -> Unit,
    onSaveDriverProfile: (name: String, plate: String) -> Unit,
    onOpenCustomerDirectory: () -> Unit,
    onExportBackup: (android.net.Uri) -> Unit,
    onImportBackup: (android.net.Uri) -> Unit,
    onEmitMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = uiState.preferences

    var driverName by remember(prefs.driverName) { mutableStateOf(prefs.driverName) }
    var vehiclePlate by remember(prefs.vehiclePlate) { mutableStateOf(prefs.vehiclePlate) }
    var hasNotifPermission by remember {
        mutableStateOf(PickupReminderScheduler.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            PickupReminderScheduler.showTestNotification(context)
            onEmitMessage("مجوز یادآور فعال شد")
        } else {
            onEmitMessage("مجوز اعلان رد شد؛ از تنظیمات گوشی قابل فعال‌سازی است")
        }
    }

    // Zero-permission Storage Access Framework backup export
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    // Zero-permission Storage Access Framework backup import
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        VantDarkHeader(
            title = "تنظیمات و امکانات",
            subtitle = "ذخیره‌سازی ۱۰۰٪ آفلاین روی حافظه گوشی"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Customer Memory Directory shortcut
            item(key = "customers_directory") {
                VantCard(
                    onClick = onOpenCustomerDirectory,
                    modifier = Modifier.testTag("more_customers_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.People,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "حافظه مشتریان",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${PersianFormat.toPersianDigits(uiState.customers.size.toString())} مشتری ذخیره‌شده برای تکمیل خودکار",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "مشاهده",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Offline Backup & Restore (SAF JSON)
            item(key = "backup_restore") {
                VantCard {
                    Text("پشتیبان‌گیری و بازیابی آفلاین", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "تمام سفارش‌ها، مشتریان، طلب‌ها و هزینه‌ها را در یک فایل JSON روی گوشی ذخیره یا بازیابی کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val todayKey = JalaliCalendar.today().dayKey
                                exportLauncher.launch("vantbar-backup-$todayKey.json")
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("backup_export_button")
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("خروجی پشتیبان", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("backup_import_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("بازیابی فایل", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val text = ExternalIntents.buildDaySummaryText(
                                summary = uiState.selectedDaySummary,
                                driverName = prefs.driverName
                            )
                            ExternalIntents.shareText(context, "گزارش روزانه وانت‌بار", text)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("اشتراک‌گذاری خلاصه عملکرد امروز")
                    }
                }
            }

            // Appearance & Map Preferences
            item(key = "appearance_and_maps") {
                VantCard {
                    Text("ظاهر برنامه (حالت تاریک / روشن)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.labelFa) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Text("مسیریاب پیش‌فرض", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MapAppPreference.entries.forEach { mapPref ->
                            FilterChip(
                                selected = prefs.preferredMapApp == mapPref,
                                onClick = { onSetPreferredMapApp(mapPref) },
                                label = { Text(mapPref.labelFa) }
                            )
                        }
                    }
                }
            }

            // Local Pickup Notifications
            item(key = "notifications") {
                VantCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("یادآور آفلاین بارگیری", style = MaterialTheme.typography.titleMedium)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (hasNotifPermission) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = if (hasNotifPermission) "فعال" else "نیاز به مجوز",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasNotifPermission) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "زمان پیش‌فرض یادآوری قبل از ساعت بارگیری:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            0 to "خاموش",
                            15 to "۱۵ دقیقه قبل",
                            30 to "۳۰ دقیقه قبل",
                            60 to "۱ ساعت قبل"
                        ).forEach { (mins, label) ->
                            FilterChip(
                                selected = prefs.defaultReminderMinutes == mins,
                                onClick = { onSetDefaultReminder(mins) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val sent = PickupReminderScheduler.showTestNotification(context)
                                onEmitMessage(
                                    if (sent) "اعلان آزمایشی ارسال شد"
                                    else "دسترسی اعلان در تنظیمات گوشی غیرفعال است"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("test_notification_button")
                    ) {
                        Text(
                            text = if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                                "فعال‌سازی مجوز اعلان"
                            else "ارسال اعلان آزمایشی"
                        )
                    }
                }
            }

            // Driver profile for shared receipts
            item(key = "driver_profile") {
                VantCard {
                    Text("مشخصات راننده (برای درج در رسید اشتراکی)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = driverName,
                        onValueChange = { driverName = it },
                        label = { Text("نام راننده") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = vehiclePlate,
                        onValueChange = { vehiclePlate = it },
                        label = { Text("شماره پلاک یا نوع خودرو") },
                        placeholder = { Text("مثلاً نیسان آبی — ۱۲ الف ۳۴۵ ایران ۶۶") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onSaveDriverProfile(driverName, vehiclePlate) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_driver_profile_button")
                    ) {
                        Text("ذخیره مشخصات")
                    }
                }
            }

            // App Offline Info Card
            item(key = "app_info") {
                VantCard(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "وانت‌بار — نسخه ${PersianFormat.toPersianDigits(BuildConfig.VERSION_NAME)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "بدون نیاز به اینترنت • بدون سرور خارجی • تمام اطلاعات روی حافظه داخلی گوشی نگهداری می‌شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "آمار حافظه: ${PersianFormat.toPersianDigits(uiState.orders.size.toString())} سفارش • ${PersianFormat.toPersianDigits(uiState.customers.size.toString())} مشتری • ${PersianFormat.toPersianDigits(uiState.expenses.size.toString())} هزینه",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}
