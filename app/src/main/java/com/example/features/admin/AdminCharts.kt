package com.example.features.admin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.widgets.GlassCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceMuted

@Composable
fun AdminGrowthBarChart(
    title: String,
    subtitle: String,
    points: List<Pair<String, Float>>,
    barColor: Color = ElectricBlue,
    emptyMessage: String = "No records in selected date range.",
    valueFormatter: (Float) -> String = { it.toInt().toString() },
    modifier: Modifier = Modifier
) {
    val maxVal = points.maxOfOrNull { it.second } ?: 0f

    GlassCard(modifier = modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
        Spacer(modifier = Modifier.height(14.dp))

        if (points.isEmpty() || maxVal <= 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceMuted),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emptyMessage, style = MaterialTheme.typography.bodySmall, color = SubtleText)
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
            ) {
                val count = points.size
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.56f).coerceAtMost(36.dp.toPx())
                val chartHeight = size.height - 6.dp.toPx()

                // Baseline
                drawLine(
                    color = HairlineBorder,
                    start = Offset(0f, chartHeight),
                    end = Offset(size.width, chartHeight),
                    strokeWidth = 1.dp.toPx()
                )

                points.forEachIndexed { index, (_, rawValue) ->
                    val ratio = (rawValue / maxVal).coerceIn(0f, 1f)
                    val barHeight = if (rawValue > 0f) (chartHeight * ratio).coerceAtLeast(8.dp.toPx()) else 0f
                    val x = slotWidth * index + (slotWidth - barWidth) / 2f
                    val y = chartHeight - barHeight
                    if (barHeight > 0f) {
                        drawRoundRect(
                            color = barColor,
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
                points.forEach { (label, value) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = valueFormatter(value),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = PrimaryNavy,
                            maxLines = 1
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

data class DonutSegment(
    val label: String,
    val count: Int,
    val color: Color
)

@Composable
fun AdminDonutBreakdownCard(
    title: String,
    subtitle: String,
    segments: List<DonutSegment>,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.count }

    GlassCard(modifier = modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier.size(104.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(96.dp)) {
                    val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Butt)
                    if (total == 0) {
                        drawArc(
                            color = HairlineBorder,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = stroke
                        )
                    } else {
                        var startAngle = -90f
                        segments.filter { it.count > 0 }.forEach { seg ->
                            val sweep = (seg.count.toFloat() / total) * 360f
                            drawArc(
                                color = seg.color,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = stroke
                            )
                            startAngle += sweep
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = total.toString(),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = PrimaryNavy
                    )
                    Text(
                        text = "Total",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                segments.forEach { seg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(seg.color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = seg.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MainText
                            )
                        }
                        Text(
                            text = seg.count.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = PrimaryNavy
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdminHorizontalDistributionCard(
    title: String,
    subtitle: String,
    items: List<Pair<String, Int>>,
    barColor: Color = PrimaryNavy,
    emptyMessage: String = "No subscriptions assigned yet.",
    modifier: Modifier = Modifier
) {
    val maxVal = items.maxOfOrNull { it.second } ?: 0

    GlassCard(modifier = modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
        Spacer(modifier = Modifier.height(12.dp))

        if (items.isEmpty() || maxVal == 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceMuted),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emptyMessage, style = MaterialTheme.typography.bodySmall, color = SubtleText)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.forEach { (label, count) ->
                    val fraction = (count.toFloat() / maxVal).coerceIn(0.05f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = label, style = MaterialTheme.typography.bodySmall, color = MainText)
                            Text(
                                text = "$count subscriber${if (count == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = PrimaryNavy
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(SurfaceMuted)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }
    }
}
