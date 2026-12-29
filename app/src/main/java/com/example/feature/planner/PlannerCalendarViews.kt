package com.example.feature.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.design.InflumanageCard
import com.example.core.design.InflumanageThemeTokens
import com.example.data.models.PlannerDateUtils
import com.example.data.models.PlannerItem

private val WEEKDAY_HEADERS = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
fun PlannerMonthCalendar(
    displayYear: Int,
    displayMonthZeroBased: Int,
    selectedDate: String,
    todayIso: String,
    itemsByDate: Map<String, List<PlannerItem>>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val cells = remember(displayYear, displayMonthZeroBased) {
        PlannerDateUtils.buildMonthCells(displayYear, displayMonthZeroBased)
    }
    val monthTitle = remember(displayYear, displayMonthZeroBased) {
        PlannerDateUtils.formatMonthYear(displayYear, displayMonthZeroBased)
    }

    InflumanageCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = "Previous month",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = monthTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onNextMonth) {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = "Next month",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            WEEKDAY_HEADERS.forEach { day ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        cells.chunked(7).forEach { week ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                week.forEach { iso ->
                    if (iso == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val dayNum = iso.substringAfterLast("-").toIntOrNull() ?: 1
                        val isSelected = iso == selectedDate
                        val isToday = iso == todayIso
                        val dayItems = itemsByDate[iso].orEmpty()
                        val hasPublishedOnly = dayItems.isNotEmpty() && dayItems.all { it.status == "Published" }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectDate(iso) },
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isSelected -> ext.charcoal
                                isToday -> ext.goldTint
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = if (isToday && !isSelected) {
                                BorderStroke(1.dp, ext.champagneGold)
                            } else null
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "$dayNum",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = when {
                                        isSelected -> ext.onCharcoal
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                if (dayItems.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        repeat(dayItems.size.coerceAtMost(3)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            isSelected -> ext.champagneGold
                                                            hasPublishedOnly -> ext.success
                                                            else -> ext.champagneGold
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlannerWeekStrip(
    selectedDate: String,
    todayIso: String,
    itemsByDate: Map<String, List<PlannerItem>>,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onSelectDate: (String) -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    val weekDates = remember(selectedDate) { PlannerDateUtils.buildWeekDates(selectedDate) }
    val rangeLabel = remember(weekDates) {
        val start = weekDates.firstOrNull()?.let { PlannerDateUtils.formatShortDate(it) }.orEmpty()
        val end = weekDates.lastOrNull()?.let { PlannerDateUtils.formatShortDate(it) }.orEmpty()
        "$start – $end"
    }

    InflumanageCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPreviousWeek) {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = "Previous week",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = rangeLabel,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onNextWeek) {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = "Next week",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekDates.forEach { iso ->
                val isSelected = iso == selectedDate
                val isToday = iso == todayIso
                val count = itemsByDate[iso]?.size ?: 0
                val dayShort = PlannerDateUtils.formatDayOfWeekShort(iso).take(2).uppercase()
                val dayNum = iso.substringAfterLast("-").toIntOrNull() ?: 1

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectDate(iso) },
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isSelected -> ext.charcoal
                        isToday -> ext.goldTint
                        else -> ext.secondarySurface.copy(alpha = 0.6f)
                    },
                    border = if (isToday && !isSelected) BorderStroke(1.dp, ext.champagneGold) else null
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = dayShort,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) ext.onCharcoal.copy(alpha = 0.7f) else ext.mutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$dayNum",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSelected) ext.onCharcoal else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (count > 0) ext.champagneGold else androidx.compose.ui.graphics.Color.Transparent
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlannerDayHeader(
    selectedDate: String,
    itemCount: Int,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit
) {
    val ext = InflumanageThemeTokens.colors
    InflumanageCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPreviousDay) {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = "Previous day",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = PlannerDateUtils.formatFullDate(selectedDate),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (itemCount == 1) "1 scheduled item" else "$itemCount scheduled items",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = onNextDay) {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = "Next day",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
