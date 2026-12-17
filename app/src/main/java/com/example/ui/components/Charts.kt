package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.BtcFormatter
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.MonoTypography
import com.example.ui.viewmodel.ChartSlice
import com.example.ui.viewmodel.MonthlyActivityPoint
import kotlin.math.roundToInt

@Composable
fun DonutAllocationChart(
    slices: List<ChartSlice>,
    centerLabel: String,
    centerValue: String,
    btcPrecision: Int,
    chartSize: Dp = 156.dp,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val palette = ext.chartColors
    val emptyTrack = ext.elevatedSurface
    val progress = remember(slices) { Animatable(0f) }

    LaunchedEffect(slices) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }

    if (slices.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No allocations recorded yet",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(chartSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(chartSize)) {
                val strokePx = 20.dp.toPx()
                val diameter = size.minDimension - strokePx
                val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                val arcSize = Size(diameter, diameter)

                drawArc(
                    color = emptyTrack,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx)
                )

                val gapDegrees = if (slices.size > 1) 3.5f else 0f
                var startAngle = -90f
                slices.forEachIndexed { index, slice ->
                    val rawSweep = slice.percentage * 360f * progress.value
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(1.5f)
                    drawArc(
                        color = palette[index % palette.size],
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                    startAngle += slice.percentage * 360f
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = centerValue,
                    style = MonoTypography.RowAmount.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.take(5).forEachIndexed { index, slice ->
                val color = palette[index % palette.size]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = slice.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${(slice.percentage * 100f).roundToInt()}%",
                            style = MonoTypography.CaptionMono.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = BtcFormatter.formatBtc(slice.valueSats, precision = btcPrecision.coerceAtMost(4)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MonthlyBarChart(
    points: List<MonthlyActivityPoint>,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val gridColor = ext.subtleBorder
    val barColor = ext.goldAccent
    val barHighlight = ext.goldSubtle
    val animProgress = remember(points) { Animatable(0f) }

    LaunchedEffect(points) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing))
    }

    val maxSats = points.maxOfOrNull { it.distributedSats }?.coerceAtLeast(1L) ?: 1L

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val chartHeight = size.height - 12.dp.toPx()
            val topPadding = 8.dp.toPx()
            val usableHeight = chartHeight - topPadding

            // Horizontal subtle grid lines
            for (step in 0..3) {
                val y = topPadding + (usableHeight * step / 3f)
                drawLine(
                    color = gridColor.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (points.isNotEmpty()) {
                val slotWidth = size.width / points.size
                val barWidth = (slotWidth * 0.46f).coerceAtMost(28.dp.toPx())
                points.forEachIndexed { idx, pt ->
                    val ratio = (pt.distributedSats.toFloat() / maxSats.toFloat()).coerceIn(0f, 1f)
                    val barHeight = (usableHeight * ratio * animProgress.value).coerceAtLeast(
                        if (pt.distributedSats > 0L) 6.dp.toPx() else 2.dp.toPx()
                    )
                    val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                    val y = topPadding + (usableHeight - barHeight)

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (pt.distributedSats > 0L) {
                                listOf(barHighlight, barColor)
                            } else {
                                listOf(gridColor, gridColor)
                            }
                        ),
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            points.forEach { pt ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = pt.monthLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (pt.distributedSats > 0L) {
                            BtcFormatter.formatBtc(pt.distributedSats, precision = 2, includeSuffix = false)
                        } else "0.00",
                        style = MonoTypography.CaptionMono,
                        color = if (pt.distributedSats > 0L) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun CumulativeTrendLineChart(
    points: List<MonthlyActivityPoint>,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val lineColor = ext.success
    val gridColor = ext.subtleBorder
    val animProgress = remember(points) { Animatable(0f) }

    LaunchedEffect(points) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing))
    }

    val maxCumulative = points.maxOfOrNull { it.cumulativeSats }?.coerceAtLeast(1L) ?: 1L

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val padX = 12.dp.toPx()
            val padTop = 12.dp.toPx()
            val padBottom = 10.dp.toPx()
            val usableW = size.width - padX * 2f
            val usableH = size.height - padTop - padBottom

            for (step in 0..2) {
                val y = padTop + (usableH * step / 2f)
                drawLine(
                    color = gridColor.copy(alpha = 0.5f),
                    start = Offset(padX, y),
                    end = Offset(size.width - padX, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (points.size >= 2) {
                val coords = points.mapIndexed { idx, pt ->
                    val x = padX + (usableW * idx / (points.size - 1).toFloat())
                    val ratio = (pt.cumulativeSats.toFloat() / maxCumulative.toFloat()).coerceIn(0f, 1f)
                    val y = padTop + usableH * (1f - ratio * animProgress.value)
                    Offset(x, y)
                }

                val fillPath = Path().apply {
                    moveTo(coords.first().x, padTop + usableH)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, padTop + usableH)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                        startY = padTop,
                        endY = padTop + usableH
                    )
                )

                val strokePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                coords.forEach { center ->
                    drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = center)
                    drawCircle(color = Color(0xFF0C0E12), radius = 2.dp.toPx(), center = center)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.monthLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
