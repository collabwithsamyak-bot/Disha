package com.disha.app.ui.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale

data class ChartBarEntry(
    val label: String,
    val valuePercent: Double,
    val detail: String,
)

data class TrendPoint(
    val label: String,
    val value: Double,
    val maxValue: Double,
)

@Composable
fun SketchAccuracyBarChart(
    entries: List<ChartBarEntry>,
    modifier: Modifier = Modifier,
) {
    val colors = DishaTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        entries.forEachIndexed { idx, entry ->
            val barColor = when {
                entry.valuePercent >= 75.0 -> colors.successGreen
                entry.valuePercent >= 50.0 -> colors.amberHighlight
                else -> colors.correctionRed
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = entry.label,
                        style = DishaTheme.typography.label,
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", entry.valuePercent)}%  (${entry.detail})",
                        style = DishaTheme.typography.badge,
                        color = colors.inkSecondary,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                SketchProgressBar(
                    progress = (entry.valuePercent / 100.0).toFloat(),
                    fillColor = barColor,
                    height = 11.dp,
                    seed = 200 + idx * 13,
                )
            }
        }
    }
}

@Composable
fun SketchScoreTrendChart(
    points: List<TrendPoint>,
    modifier: Modifier = Modifier,
) {
    val colors = DishaTheme.colors
    if (points.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            val leftPad = 10.dp.toPx()
            val rightPad = 10.dp.toPx()
            val topPad = 12.dp.toPx()
            val bottomPad = 14.dp.toPx()
            val usableW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            // Ruled horizontal notebook guides
            for (step in 0..3) {
                val y = topPad + usableH * (step / 3f)
                drawLine(
                    color = colors.inkStrokeSubtle.copy(alpha = 0.65f),
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            // Axis lines
            drawLine(
                color = colors.inkStroke,
                start = Offset(leftPad, topPad),
                end = Offset(leftPad, size.height - bottomPad),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = colors.inkStroke,
                start = Offset(leftPad, size.height - bottomPad),
                end = Offset(size.width - rightPad, size.height - bottomPad),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )

            val coords = points.mapIndexed { index, pt ->
                val ratio = if (pt.maxValue <= 0.0) 0f else (pt.value / pt.maxValue).toFloat().coerceIn(0f, 1f)
                val x = if (points.size == 1) {
                    leftPad + usableW / 2f
                } else {
                    leftPad + usableW * (index.toFloat() / (points.size - 1).toFloat())
                }
                val y = (size.height - bottomPad) - usableH * ratio
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val midX = (prev.x + curr.x) / 2f
                        quadraticTo(midX, prev.y, curr.x, curr.y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = colors.blueInk,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            coords.forEach { offset ->
                drawCircle(color = colors.paperSurface, radius = 5.dp.toPx(), center = offset)
                drawCircle(
                    color = colors.blueInk,
                    radius = 5.dp.toPx(),
                    center = offset,
                    style = Stroke(width = 2.2.dp.toPx()),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(Locale.US, "%.1f", pt.value),
                        style = DishaTheme.typography.badge,
                        color = colors.blueInk,
                    )
                    Text(
                        text = pt.label,
                        style = DishaTheme.typography.badge,
                        color = colors.inkTertiary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
