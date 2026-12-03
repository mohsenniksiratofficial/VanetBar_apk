package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.CategorySlice
import com.example.domain.ChartBucket
import com.example.util.PersianFormat

/**
 * Custom hand-rolled Compose Canvas dual-bar chart for Revenue vs Expenses.
 * Responsive to DrawScope size, Persian RTL labels, and tappable bucket inspector.
 */
@Composable
fun RevenueExpenseBarChart(
    buckets: List<ChartBucket>,
    modifier: Modifier = Modifier
) {
    if (buckets.isEmpty()) return

    val revenueColor = MaterialTheme.colorScheme.secondary
    val expenseColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val selectedBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)

    var selectedIdx by remember(buckets) {
        mutableIntStateOf(buckets.indexOfLast { it.revenue > 0L || it.expenses > 0L }.coerceAtLeast(0))
    }

    val maxVal = buckets.maxOf { maxOf(it.revenue, it.expenses) }.coerceAtLeast(1L)

    Column(modifier = modifier.fillMaxWidth()) {
        // Legend + Selected bucket detail strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LegendDot(color = revenueColor, label = "کارکرد")
                LegendDot(color = expenseColor, label = "هزینه")
            }
            Text(
                text = "حداکثر: ${PersianFormat.formatCompactToman(maxVal)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Selected bucket callout
        val activeBucket = buckets.getOrNull(selectedIdx)
        if (activeBucket != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = selectedBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${activeBucket.label} (${PersianFormat.toPersianDigits(activeBucket.orderCount.toString())} سرویس)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = PersianFormat.formatCompactToman(activeBucket.revenue),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = revenueColor
                        )
                        Text(
                            text = PersianFormat.formatCompactToman(activeBucket.expenses),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = expenseColor
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Vector Canvas bars
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp)
        ) {
            val topPad = 8.dp.toPx()
            val bottomPad = 6.dp.toPx()
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            // 3 horizontal guide lines
            for (i in 0..3) {
                val y = topPad + chartHeight * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val count = buckets.size
            val groupWidth = size.width / count.toFloat()
            val barWidth = (groupWidth * 0.28f).coerceIn(8.dp.toPx(), 18.dp.toPx())
            val gap = 4.dp.toPx()
            val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

            buckets.forEachIndexed { idx, bucket ->
                // Draw from right-to-left visually for Persian chronological reading (oldest on right, newest on left)
                val visualIndex = (count - 1) - idx
                val groupCenterX = visualIndex * groupWidth + groupWidth / 2f

                if (idx == selectedIdx) {
                    drawRoundRect(
                        color = selectedBg,
                        topLeft = Offset(visualIndex * groupWidth + 3.dp.toPx(), topPad),
                        size = Size(groupWidth - 6.dp.toPx(), chartHeight),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }

                val revRatio = (bucket.revenue.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val expRatio = (bucket.expenses.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)

                val revH = if (bucket.revenue > 0L) (chartHeight * revRatio).coerceAtLeast(6.dp.toPx()) else 2.dp.toPx()
                val expH = if (bucket.expenses > 0L) (chartHeight * expRatio).coerceAtLeast(6.dp.toPx()) else 2.dp.toPx()

                val baseY = topPad + chartHeight

                // Revenue bar
                drawRoundRect(
                    color = revenueColor.copy(alpha = if (bucket.revenue > 0L) 1f else 0.2f),
                    topLeft = Offset(groupCenterX - barWidth - gap / 2f, baseY - revH),
                    size = Size(barWidth, revH),
                    cornerRadius = radius
                )
                // Expense bar
                drawRoundRect(
                    color = expenseColor.copy(alpha = if (bucket.expenses > 0L) 1f else 0.2f),
                    topLeft = Offset(groupCenterX + gap / 2f, baseY - expH),
                    size = Size(barWidth, expH),
                    cornerRadius = radius
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Tappable X-axis labels matching RTL order
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            buckets.forEachIndexed { idx, bucket ->
                val isSelected = idx == selectedIdx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            else Color.Transparent
                        )
                        .clickable { selectedIdx = idx }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Custom hand-rolled Compose Canvas Donut Chart for Expense categories.
 */
@Composable
fun ExpenseDonutChart(
    slices: List<CategorySlice>,
    totalExpenses: Long,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(126.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(126.dp)) {
                val strokeWidth = 18.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                var startAngle = -90f
                slices.forEach { slice ->
                    val sweep = (slice.fraction * 360f).coerceAtLeast(2f)
                    drawArc(
                        color = Color(slice.category.colorHex),
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "جمع هزینه",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = PersianFormat.formatCompactToman(totalExpenses),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.forEach { slice ->
                val pct = PersianFormat.toPersianDigits("${(slice.fraction * 100).toInt()}٪")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(slice.category.colorHex))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = slice.category.labelFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "${PersianFormat.formatCompactToman(slice.amount)} ($pct)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
