package com.example.feature.business

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.core.design.InflumanageThemeTokens
import com.example.data.models.GrowthSnapshot
import com.example.data.models.MonthlyCashflow

/**
 * Minimalist follower trend line chart rendered in muted champagne gold over neutral grid lines.
 */
@Composable
fun GrowthTrendLineChart(
    snapshotsAscending: List<GrowthSnapshot>,
    modifier: Modifier = Modifier
) {
    val ext = InflumanageThemeTokens.colors
    if (snapshotsAscending.isEmpty()) return

    val minVal = snapshotsAscending.minOf { it.followers }.toFloat()
    val maxVal = snapshotsAscending.maxOf { it.followers }.toFloat()
    val span = (maxVal - minVal).takeIf { it > 0f } ?: 1f

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            val topPad = 14.dp.toPx()
            val bottomPad = 14.dp.toPx()
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(10f)
            val leftPad = 8.dp.toPx()
            val rightPad = 8.dp.toPx()
            val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(10f)

            // Subtle neutral horizontal gridlines
            repeat(3) { idx ->
                val y = topPad + chartHeight * (idx / 2f)
                drawLine(
                    color = ext.border,
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (snapshotsAscending.size == 1) {
                val center = Offset(size.width / 2f, topPad + chartHeight / 2f)
                drawCircle(color = ext.champagneGold, radius = 6.dp.toPx(), center = center)
                return@Canvas
            }

            val stepX = chartWidth / (snapshotsAscending.size - 1).coerceAtLeast(1)
            val path = Path()
            val points = snapshotsAscending.mapIndexed { i, snap ->
                val normY = (snap.followers.toFloat() - minVal) / span
                val x = leftPad + stepX * i
                val y = topPad + chartHeight * (1f - normY)
                Offset(x, y)
            }

            points.forEachIndexed { idx, pt ->
                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }

            drawPath(
                path = path,
                color = ext.champagneGold,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
            points.forEach { pt ->
                drawCircle(color = ext.champagneGold, radius = 4.5.dp.toPx(), center = pt)
                drawCircle(color = ext.secondarySurface, radius = 2.dp.toPx(), center = pt)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                snapshotsAscending.first().snapshotDate,
                style = MaterialTheme.typography.labelSmall,
                color = ext.mutedText
            )
            if (snapshotsAscending.size > 1) {
                Text(
                    snapshotsAscending.last().snapshotDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText
                )
            }
        }
    }
}

/**
 * Neutral warm-charcoal vs muted champagne-gold monthly cashflow bar chart.
 */
@Composable
fun MonthlyCashflowBarChart(
    months: List<MonthlyCashflow>,
    modifier: Modifier = Modifier
) {
    val ext = InflumanageThemeTokens.colors
    if (months.isEmpty()) return

    val maxAmount = months.maxOf { maxOf(it.income, it.expense) }.toFloat().takeIf { it > 0f } ?: 1f

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = ext.champagneGold, label = "Income")
            LegendDot(color = ext.mutedText, label = "Expense")
        }
        Spacer(modifier = Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val topPad = 8.dp.toPx()
            val bottomPad = 4.dp.toPx()
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(10f)
            val groupWidth = size.width / months.size.coerceAtLeast(1)
            val barWidth = (groupWidth * 0.28f).coerceIn(6.dp.toPx(), 24.dp.toPx())
            val gap = 4.dp.toPx()

            drawLine(
                color = ext.border,
                start = Offset(0f, topPad + chartHeight),
                end = Offset(size.width, topPad + chartHeight),
                strokeWidth = 1.dp.toPx()
            )

            months.forEachIndexed { idx, month ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val incHeight = ((month.income.toFloat() / maxAmount) * chartHeight).coerceAtLeast(
                    if (month.income > 0.0) 3.dp.toPx() else 0f
                )
                val expHeight = ((month.expense.toFloat() / maxAmount) * chartHeight).coerceAtLeast(
                    if (month.expense > 0.0) 3.dp.toPx() else 0f
                )
                if (incHeight > 0f) {
                    drawRoundRect(
                        color = ext.champagneGold,
                        topLeft = Offset(centerX - barWidth - gap / 2f, topPad + chartHeight - incHeight),
                        size = Size(barWidth, incHeight),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
                if (expHeight > 0f) {
                    drawRoundRect(
                        color = ext.mutedText,
                        topLeft = Offset(centerX + gap / 2f, topPad + chartHeight - expHeight),
                        size = Size(barWidth, expHeight),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            months.forEach { m ->
                Text(
                    text = m.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    val ext = InflumanageThemeTokens.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
    }
}
