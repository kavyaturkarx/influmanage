package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class PlannerItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val platform: String = "YouTube",
    val format: String = "YouTube long-form",
    val status: String = "Idea",
    val priority: String = "Medium",
    val scheduledDate: String = "",
    val scheduledTime: String = "10:00",
    val reminderEnabled: Boolean = false,
    val reminderMinutesBefore: Long = 60L,
    val sourceIdeaId: String? = null,
    val sourceScriptId: String? = null,
    val checklistNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val dueDate: String = "",
    val category: String = "Production",
    val priority: String = "Medium",
    val completed: Boolean = false,
    val linkedPlannerItemId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object PlannerOptions {
    val statuses = listOf("Idea", "Draft", "In Progress", "Ready", "Published")
    val priorities = listOf("Low", "Medium", "High")
    val taskCategories = listOf(
        "Research",
        "Scripting",
        "Filming",
        "Editing",
        "Publishing",
        "Production",
        "Admin"
    )
    val reminderLeadOptions: List<Pair<Long, String>> = listOf(
        0L to "At time",
        15L to "15 min before",
        30L to "30 min before",
        60L to "1 hour before",
        120L to "2 hours before",
        1440L to "1 day before"
    )

    fun nextStatus(current: String): String {
        val idx = statuses.indexOf(current)
        return if (idx in 0 until statuses.lastIndex) statuses[idx + 1] else statuses.first()
    }

    fun reminderLabel(minutes: Long): String =
        reminderLeadOptions.firstOrNull { it.first == minutes }?.second ?: "${minutes} min before"
}

/**
 * API 24-safe date & time formatting utilities backed by java.util.Calendar.
 * Avoids java.time which requires core library desugaring below API 26.
 */
object PlannerDateUtils {
    private val ISO_FORMAT = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    }
    private val MONTH_YEAR_FORMAT = ThreadLocal.withInitial {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    }
    private val SHORT_DATE_FORMAT = ThreadLocal.withInitial {
        SimpleDateFormat("EEE, d MMM", Locale.getDefault())
    }
    private val DAY_LABEL_FORMAT = ThreadLocal.withInitial {
        SimpleDateFormat("EEE", Locale.getDefault())
    }
    private val FULL_DATE_FORMAT = ThreadLocal.withInitial {
        SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())
    }
    private val MONTH_PREFIX_FORMAT = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM", Locale.US)
    }

    fun todayIso(): String = ISO_FORMAT.get()!!.format(Date())

    fun currentMonthPrefix(): String = MONTH_PREFIX_FORMAT.get()!!.format(Date())

    fun formatIso(calendar: Calendar): String = ISO_FORMAT.get()!!.format(calendar.time)

    fun formatIsoFromUtcMillis(utcMillis: Long): String {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val localCal = Calendar.getInstance().apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH)
            )
        }
        return formatIso(localCal)
    }

    fun parseIso(dateStr: String): Calendar? {
        if (dateStr.isBlank()) return null
        return try {
            val parsed = ISO_FORMAT.get()!!.parse(dateStr) ?: return null
            Calendar.getInstance().apply {
                time = parsed
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun toUtcDatePickerMillis(dateStr: String): Long? {
        val local = parseIso(dateStr) ?: return null
        return Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        return MONTH_YEAR_FORMAT.get()!!.format(cal.time)
    }

    fun formatShortDate(isoDate: String): String {
        val cal = parseIso(isoDate) ?: return "Unscheduled"
        return SHORT_DATE_FORMAT.get()!!.format(cal.time)
    }

    fun formatFullDate(isoDate: String): String {
        val cal = parseIso(isoDate) ?: return "Unscheduled"
        return FULL_DATE_FORMAT.get()!!.format(cal.time)
    }

    fun formatDayOfWeekShort(isoDate: String): String {
        val cal = parseIso(isoDate) ?: return ""
        return DAY_LABEL_FORMAT.get()!!.format(cal.time)
    }

    fun formatDisplayTime(hhMm: String): String {
        val parts = hhMm.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return hhMm
        val min = parts.getOrNull(1)?.toIntOrNull() ?: return hhMm
        val suffix = if (hour < 12) "AM" else "PM"
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.getDefault(), "%d:%02d %s", displayHour, min, suffix)
    }

    fun buildMonthCells(year: Int, monthZeroBased: Int): List<String?> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        val firstDayOffset = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<String?>()
        repeat(firstDayOffset) { cells.add(null) }
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            cells.add(formatIso(cal))
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }

    fun buildWeekDates(anchorIso: String): List<String> {
        val cal = parseIso(anchorIso) ?: Calendar.getInstance()
        val offsetFromMonday = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
        cal.add(Calendar.DAY_OF_MONTH, -offsetFromMonday)
        return (0..6).map { idx ->
            val copy = cal.clone() as Calendar
            copy.add(Calendar.DAY_OF_MONTH, idx)
            formatIso(copy)
        }
    }

    fun shiftDays(isoDate: String, deltaDays: Int): String {
        val cal = parseIso(isoDate) ?: Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return formatIso(cal)
    }

    fun computeTriggerMillis(scheduledDate: String, scheduledTime: String, minutesBefore: Long): Long? {
        val cal = parseIso(scheduledDate) ?: return null
        val parts = scheduledTime.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 10
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis - (minutesBefore.coerceAtLeast(0L) * 60_000L)
    }
}
