package com.anonymous.MoneyPal.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anonymous.MoneyPal.ui.theme.LocalMoneyPalColors
import com.anonymous.MoneyPal.ui.theme.parseHexColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

data class DonutSliceUi(
    val id: String,
    val label: String,
    val icon: String,
    val colorHex: String,
    val amountText: String,
    val percentage: Float,
)

@Composable
fun CategoryDonutChart(
    slices: List<DonutSliceUi>,
    centerTitle: String,
    centerValue: String,
    onSliceClick: (DonutSliceUi) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var animationPlayed by remember(slices) { mutableStateOf(false) }
    LaunchedEffect(slices) {
        animationPlayed = true
    }

    val sweepProgress by animateFloatAsState(
        targetValue = if (animationPlayed) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "donutSweepProgress",
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    val totalPercentage = remember(slices) {
        slices.sumOf { it.percentage.coerceAtLeast(0f).toDouble() }.toFloat()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(204.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidthPx = 26.dp.toPx()
                val inset = strokeWidthPx / 2f + 4.dp.toPx()
                val arcSize = Size(
                    width = (size.width - inset * 2f).coerceAtLeast(1f),
                    height = (size.height - inset * 2f).coerceAtLeast(1f),
                )
                val topLeft = Offset(inset, inset)

                // Background ring
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt),
                )

                if (slices.isNotEmpty() && totalPercentage > 0f) {
                    val gapDegrees = if (slices.size > 1) 2.2f else 0f
                    var currentStartAngle = -90f

                    slices.forEach { slice ->
                        val fraction = (slice.percentage.coerceAtLeast(0f) / totalPercentage)
                        val rawSweep = fraction * 360f * sweepProgress
                        val effectiveSweep = (rawSweep - gapDegrees).coerceAtLeast(
                            if (rawSweep > 0.5f) 0.5f else 0f
                        )

                        if (effectiveSweep > 0f) {
                            drawArc(
                                color = parseHexColor(slice.colorHex),
                                startAngle = currentStartAngle + gapDegrees / 2f,
                                sweepAngle = effectiveSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt),
                            )
                        }
                        currentStartAngle += rawSweep
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = centerTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = centerValue,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (slices.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                slices.forEach { slice ->
                    DonutLegendRow(
                        slice = slice,
                        onClick = { onSliceClick(slice) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DonutLegendRow(
    slice: DonutSliceUi,
    onClick: () -> Unit,
) {
    val sliceColor = remember(slice.colorHex) { parseHexColor(slice.colorHex) }
    val percentText = remember(slice.percentage) {
        val clamped = slice.percentage.coerceIn(0f, 100f)
        if (clamped < 0.1f && clamped > 0f) "<0.1%"
        else String.format(Locale.US, "%.1f%%", clamped)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(sliceColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                if (slice.icon.isNotBlank()) {
                    Text(
                        text = slice.icon,
                        fontSize = 16.sp,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(sliceColor),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(sliceColor),
                    )
                    Text(
                        text = slice.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((slice.percentage / 100f).coerceIn(0.02f, 1f))
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(sliceColor),
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = slice.amountText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = percentText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

data class TrendBarUi(
    val label: String,
    val income: Double,
    val expense: Double,
)

@Composable
fun IncomeExpenseBarChart(
    points: List<TrendBarUi>,
    incomeLabel: String = "Income",
    expenseLabel: String = "Expense",
    modifier: Modifier = Modifier,
) {
    val extendedColors = LocalMoneyPalColors.current
    val incomeColor = extendedColors.income
    val expenseColor = extendedColors.expense
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    var animationPlayed by remember(points) { mutableStateOf(false) }
    LaunchedEffect(points) {
        animationPlayed = true
    }

    val barProgress by animateFloatAsState(
        targetValue = if (animationPlayed) 1f else 0f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "barChartProgress",
    )

    val maxValue = remember(points) {
        val rawMax = points.maxOfOrNull { max(it.income, it.expense) } ?: 0.0
        if (rawMax <= 0.0) 1.0 else rawMax * 1.12
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Legend row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendChip(color = incomeColor, label = incomeLabel)
            Spacer(modifier = Modifier.width(16.dp))
            LegendChip(color = expenseColor, label = expenseLabel)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "—",
                    style = MaterialTheme.typography.bodyMedium,
                    color = labelColor,
                )
            }
            return@Column
        }

        val yTicks = remember(maxValue) {
            listOf(maxValue, maxValue * 2.0 / 3.0, maxValue / 3.0, 0.0)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            // Y-axis compact labels
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .height(172.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                yTicks.forEach { tick ->
                    Text(
                        text = formatCompactAxisValue(tick),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = labelColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Bars + Grid Canvas
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(164.dp),
            ) {
                val chartWidth = size.width
                val chartHeight = size.height
                val gridLevels = 3

                for (i in 0..gridLevels) {
                    val y = chartHeight * (i.toFloat() / gridLevels.toFloat())
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(chartWidth, y),
                        strokeWidth = if (i == gridLevels) 1.5.dp.toPx() else 1.dp.toPx(),
                    )
                }

                val groupCount = points.size
                val groupWidth = chartWidth / groupCount.toFloat()
                val pairGap = 3.dp.toPx()
                val maxBarWidth = 14.dp.toPx()
                val barWidth = ((groupWidth * 0.64f - pairGap) / 2f).coerceIn(4.dp.toPx(), maxBarWidth)
                val cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                points.forEachIndexed { index, point ->
                    val groupCenterX = groupWidth * index + groupWidth / 2f
                    val totalPairWidth = barWidth * 2f + pairGap
                    val leftBarX = groupCenterX - totalPairWidth / 2f
                    val rightBarX = leftBarX + barWidth + pairGap

                    val incomeRatio = (point.income.coerceAtLeast(0.0) / maxValue).toFloat().coerceIn(0f, 1f)
                    val expenseRatio = (point.expense.coerceAtLeast(0.0) / maxValue).toFloat().coerceIn(0f, 1f)

                    val incomeHeight = chartHeight * incomeRatio * barProgress
                    val expenseHeight = chartHeight * expenseRatio * barProgress

                    if (incomeHeight > 0.5f) {
                        drawRoundRect(
                            color = incomeColor,
                            topLeft = Offset(leftBarX, chartHeight - incomeHeight),
                            size = Size(barWidth, incomeHeight),
                            cornerRadius = cornerRadius,
                        )
                    }

                    if (expenseHeight > 0.5f) {
                        drawRoundRect(
                            color = expenseColor,
                            topLeft = Offset(rightBarX, chartHeight - expenseHeight),
                            size = Size(barWidth, expenseHeight),
                            cornerRadius = cornerRadius,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // X-axis labels aligned with bars
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 50.dp),
        ) {
            points.forEach { point ->
                Text(
                    text = point.label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LegendChip(
    color: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

private fun formatCompactAxisValue(value: Double): String {
    val absVal = abs(value)
    return when {
        absVal < 0.5 -> "0"
        absVal < 1_000.0 -> String.format(Locale.US, "%.0f", absVal)
        absVal < 1_000_000.0 -> {
            val k = absVal / 1_000.0
            if (k >= 100.0) String.format(Locale.US, "%.0fK", k)
            else String.format(Locale.US, "%.1fK", k).removeSuffix(".0K").let {
                if (it.endsWith("K")) it else "${it}K"
            }
        }
        absVal < 1_000_000_000.0 -> {
            val m = absVal / 1_000_000.0
            String.format(Locale.US, "%.1fM", m).replace(".0M", "M")
        }
        else -> {
            val b = absVal / 1_000_000_000.0
            String.format(Locale.US, "%.1fB", b).replace(".0B", "B")
        }
    }
}
