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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
    val averageText: String = "",
    val count: Int = 0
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
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
    val mp = LocalMoneyPalColors.current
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
        color = if (mp.isDark) mp.bar.copy(alpha = 0.45f) else Color(0xFFF8FAFC),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(sliceColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = slice.icon.ifBlank { "📦" }, fontSize = 17.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slice.label,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mp.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (slice.averageText.isNotBlank()) {
                        Text(
                            text = slice.averageText,
                            fontSize = 12.sp,
                            color = mp.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = slice.amountText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = mp.text,
                        maxLines = 1,
                    )
                    Text(
                        text = percentText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = mp.textSecondary,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Full-width progress bar extending across the entire section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(mp.divider),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((slice.percentage / 100f).coerceIn(0.02f, 1f))
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(sliceColor),
                )
            }
        }
    }
}

/**
 * Smooth Spending Over Time (in Days / Months) Line Chart with optional Prediction overlay
 * (dashed line projecting average daily spending across remaining days of the current month).
 */
@Composable
fun SpendingOverTimeLineChart(
    labels: List<String>,
    actualData: List<Double>,
    predictionData: List<Double>? = null,
    actualLastIndex: Int = actualData.lastIndex,
    lineColor: Color,
    predictionColor: Color = Color(0xFFFF9800),
    actualLabel: String = "Actual",
    predictionLabel: String = "Prediction",
    modifier: Modifier = Modifier
) {
    val mp = LocalMoneyPalColors.current
    val gridColor = mp.divider
    val labelColor = mp.textSecondary

    var played by remember(actualData, predictionData) { mutableStateOf(false) }
    LaunchedEffect(actualData, predictionData) { played = true }
    val progress by animateFloatAsState(
        targetValue = if (played) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "lineChartProgress"
    )

    val maxValue = remember(actualData, predictionData) {
        val m1 = actualData.maxOrNull() ?: 0.0
        val m2 = predictionData?.maxOrNull() ?: 0.0
        val raw = max(m1, m2)
        if (raw <= 0.0) 10.0 else raw * 1.15
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendChip(color = lineColor, label = actualLabel)
            if (predictionData != null) {
                Spacer(modifier = Modifier.width(14.dp))
                LegendChip(color = predictionColor, label = predictionLabel)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (actualData.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No data yet", color = labelColor, fontSize = 14.sp)
            }
            return@Column
        }

        val yTicks = remember(maxValue) {
            listOf(maxValue, maxValue * 2.0 / 3.0, maxValue / 3.0, 0.0)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .height(175.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                yTicks.forEach { tick ->
                    Text(
                        text = formatCompactAxisValue(tick),
                        fontSize = 10.sp,
                        color = labelColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(166.dp)
            ) {
                val w = size.width
                val h = size.height
                val count = actualData.size.coerceAtLeast(2)
                val stepX = w / (count - 1).coerceAtLeast(1).toFloat()

                // Horizontal grid lines
                for (i in 0..3) {
                    val y = h * (i / 3f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = if (i == 3) 1.5.dp.toPx() else 1.dp.toPx()
                    )
                }

                fun yFor(value: Double): Float {
                    val ratio = (value.coerceAtLeast(0.0) / maxValue).toFloat().coerceIn(0f, 1f)
                    return h - (h * ratio * progress)
                }

                // Draw prediction dashed line first (from actualLastIndex to end)
                if (predictionData != null && predictionData.size == actualData.size && actualLastIndex in 0 until count - 1) {
                    val predPath = Path()
                    val startIdx = actualLastIndex.coerceAtLeast(0)
                    predPath.moveTo(startIdx * stepX, yFor(predictionData[startIdx]))
                    for (i in (startIdx + 1) until count) {
                        predPath.lineTo(i * stepX, yFor(predictionData[i]))
                    }
                    drawPath(
                        path = predPath,
                        color = predictionColor,
                        style = Stroke(
                            width = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    )
                    // Subtle end dot on prediction
                    val lastX = (count - 1) * stepX
                    val lastY = yFor(predictionData.last())
                    drawCircle(color = predictionColor, radius = 4.dp.toPx(), center = Offset(lastX, lastY))
                }

                // Draw actual line + soft gradient fill up to actualLastIndex
                val endIdx = actualLastIndex.coerceIn(0, actualData.lastIndex)
                if (endIdx >= 0) {
                    val linePath = Path()
                    val fillPath = Path()
                    val firstY = yFor(actualData[0])
                    linePath.moveTo(0f, firstY)
                    fillPath.moveTo(0f, h)
                    fillPath.lineTo(0f, firstY)

                    for (i in 1..endIdx) {
                        val x = i * stepX
                        val y = yFor(actualData[i])
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    fillPath.lineTo(endIdx * stepX, h)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent),
                            startY = 0f,
                            endY = h
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Highlight non-zero points & current-day endpoint
                    for (i in 0..endIdx) {
                        if (actualData[i] > 0.0 || i == endIdx) {
                            drawCircle(
                                color = lineColor,
                                radius = if (i == endIdx) 4.5.dp.toPx() else 3.dp.toPx(),
                                center = Offset(i * stepX, yFor(actualData[i]))
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Clean sampled X-axis labels (avoid crowding 31 day numbers)
        val sampledIndices = remember(labels.size) {
            if (labels.size <= 7) labels.indices.toList()
            else {
                val step = max(1, labels.size / 6)
                buildList {
                    var idx = 0
                    while (idx < labels.size) {
                        add(idx)
                        idx += step
                    }
                    if (last() != labels.lastIndex) add(labels.lastIndex)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 50.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            sampledIndices.forEach { idx ->
                Text(
                    text = labels.getOrElse(idx) { "" },
                    fontSize = 10.sp,
                    color = labelColor,
                    maxLines = 1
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
                Text(text = "—", style = MaterialTheme.typography.bodyMedium, color = labelColor)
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
                val barWidth = ((groupWidth * 0.64f - pairGap) / 2f).coerceIn(3.dp.toPx(), maxBarWidth)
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
