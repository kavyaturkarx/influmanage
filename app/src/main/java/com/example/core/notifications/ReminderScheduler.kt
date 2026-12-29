package com.example.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.models.PlannerDateUtils
import com.example.data.models.PlannerItem
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    const val CHANNEL_ID = "influmanage_reminders"
    private const val CHANNEL_NAME = "Content & Task Reminders"
    private const val CHANNEL_DESC = "Local reminders for scheduled content deadlines and publishing times."

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = CHANNEL_DESC
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun syncReminder(context: Context, item: PlannerItem, globalEnabled: Boolean) {
        if (item.id.isBlank()) return
        val appContext = context.applicationContext
        val workName = workNameFor(item.id)
        val workManager = WorkManager.getInstance(appContext)

        val shouldSchedule = globalEnabled &&
            item.reminderEnabled &&
            item.status != "Published" &&
            item.scheduledDate.isNotBlank()

        if (!shouldSchedule) {
            workManager.cancelUniqueWork(workName)
            return
        }

        val triggerAt = PlannerDateUtils.computeTriggerMillis(
            scheduledDate = item.scheduledDate,
            scheduledTime = item.scheduledTime,
            minutesBefore = item.reminderMinutesBefore
        ) ?: run {
            workManager.cancelUniqueWork(workName)
            return
        }

        val delayMs = triggerAt - System.currentTimeMillis()
        if (delayMs <= 0L) {
            workManager.cancelUniqueWork(workName)
            return
        }

        ensureChannel(appContext)
        val displayTime = PlannerDateUtils.formatDisplayTime(item.scheduledTime)
        val data = Data.Builder()
            .putString(ContentReminderWorker.KEY_ITEM_ID, item.id)
            .putString(ContentReminderWorker.KEY_TITLE, item.title)
            .putString(
                ContentReminderWorker.KEY_BODY,
                "${item.platform} • ${item.status} • Scheduled for $displayTime (${item.scheduledDate})"
            )
            .build()

        val request = OneTimeWorkRequestBuilder<ContentReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag("planner_reminder")
            .build()

        workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelReminder(context: Context, itemId: String) {
        if (itemId.isBlank()) return
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(workNameFor(itemId))
    }

    fun cancelAllReminders(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelAllWorkByTag("planner_reminder")
    }

    private fun workNameFor(itemId: String): String = "planner_reminder_$itemId"
}
