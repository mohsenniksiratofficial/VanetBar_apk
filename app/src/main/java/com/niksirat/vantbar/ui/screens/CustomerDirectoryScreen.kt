package com.niksirat.vantbar.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.niksirat.vantbar.data.local.CustomerEntity
import com.niksirat.vantbar.ui.components.EmptyStateCard
import com.niksirat.vantbar.ui.components.VantCard
import com.niksirat.vantbar.ui.components.VantDarkHeader
import com.niksirat.vantbar.util.ExternalIntents
import com.niksirat.vantbar.util.PersianFormat

@Composable
fun CustomerDirectoryScreen(
    customers: List<CustomerEntity>,
    onStartOrderForCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    BackHandler(onBack = onBack)

    val filtered = remember(customers, query) {
        val q = query.trim()
        val qPhone = PersianFormat.normalizePhone(q)
        if (q.isBlank()) customers
        else customers.filter {
            it.name.contains(q, ignoreCase = true) ||
                (qPhone.isNotBlank() && it.phone.contains(qPhone)) ||
                it.lastOriginAddress.contains(q, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        VantDarkHeader(
            title = "حافظه مشتریان",
            subtitle = "${PersianFormat.toPersianDigits(customers.size.toString())} مشتری ثابت",
            onBack = onBack,
            bottomContent = {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text("جستجوی نام یا شماره تماس...", color = Color.White.copy(alpha = 0.65f))
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFFB285),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                        cursorColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Filled.People,
                    title = "مشتری ذخیره‌شده‌ای یافت نشد",
                    description = "با ثبت هر سفارش دارای شماره تماس، اطلاعات مشتری و آخرین آدرس‌هایش خودکار در حافظه ذخیره می‌شود.",
                    ctaLabel = "بازگشت",
                    onCtaClick = onBack
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.phone }) { customer ->
                    VantCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = customer.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${PersianFormat.toPersianDigits(customer.phone)} • ${PersianFormat.toPersianDigits(customer.orderCount.toString())} سرویس",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (customer.lastOriginAddress.isNotBlank()) {
                                    Text(
                                        text = "آخرین مبدا: ${customer.lastOriginAddress}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = { ExternalIntents.dialPhone(context, customer.phone) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Filled.Call,
                                        contentDescription = "تماس",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteCustomer(customer.phone) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "حذف مشتری",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onStartOrderForCustomer(customer) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ثبت سفارش جدید برای این مشتری")
                        }
                    }
                }
            }
        }
    }
}
