package com.cuevas.lexa.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.cuevas.lexa.MainActivity
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

class AgendaReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val eventId = inputData.getString(KEY_EVENT_ID) ?: return Result.failure()
        val title = inputData.getString(KEY_TITLE) ?: "Pendiente de tu agenda"
        val caseTitle = inputData.getString(KEY_CASE_TITLE).orEmpty()
        val dueLabel = inputData.getString(KEY_DUE_LABEL).orEmpty()

        AgendaNotifications.createChannel(context)
        val openAppIntent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            eventId.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val formattedDue = runCatching {
            Instant.parse(dueLabel)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale("es", "MX")))
        }.getOrDefault(dueLabel)
        val detail = listOf(caseTitle, formattedDue).filter { it.isNotBlank() }.joinToString(" · ")
        val notification = NotificationCompat.Builder(context, AgendaNotifications.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Recordatorio de LEXA")
            .setContentText(title)
            .setStyle(NotificationCompat.BigTextStyle().bigText(if (detail.isBlank()) title else "$title\n$detail"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            runCatching {
                NotificationManagerCompat.from(context).notify(eventId.hashCode(), notification)
            }.onFailure { if (it !is SecurityException) throw it }
        }
        return Result.success()
    }

    companion object {
        const val KEY_EVENT_ID = "agenda_event_id"
        const val KEY_TITLE = "agenda_title"
        const val KEY_CASE_TITLE = "agenda_case_title"
        const val KEY_DUE_LABEL = "agenda_due_label"
    }
}

object AgendaNotifications {
    const val CHANNEL_ID = "lexa_agenda_reminders"
    private const val TAG = "lexa_agenda_reminder"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Recordatorios de Agenda",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisos de audiencias, citas y pendientes de LEXA."
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun schedule(
        context: Context,
        eventId: String,
        title: String,
        caseTitle: String?,
        dueAt: String,
        reminderAt: String?
    ) {
        val workManager = WorkManager.getInstance(context)
        val workName = "lexa-agenda-$eventId"
        if (reminderAt.isNullOrBlank()) {
            workManager.cancelUniqueWork(workName)
            return
        }

        val now = Instant.now()
        val dueInstant = runCatching { Instant.parse(dueAt) }.getOrNull()
        val requestedReminder = runCatching { Instant.parse(reminderAt) }.getOrNull()
        if (dueInstant == null || requestedReminder == null || !dueInstant.isAfter(now)) {
            workManager.cancelUniqueWork(workName)
            return
        }

        // If the selected lead time has already passed, notify as soon as WorkManager can run it.
        val triggerAt = if (requestedReminder.isBefore(now)) now else requestedReminder
        val delayMillis = Duration.between(now, triggerAt).toMillis().coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<AgendaReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    AgendaReminderWorker.KEY_EVENT_ID to eventId,
                    AgendaReminderWorker.KEY_TITLE to title,
                    AgendaReminderWorker.KEY_CASE_TITLE to (caseTitle ?: ""),
                    AgendaReminderWorker.KEY_DUE_LABEL to dueAt
                )
            )
            .addTag(TAG)
            .build()

        workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context, eventId: String) {
        WorkManager.getInstance(context).cancelUniqueWork("lexa-agenda-$eventId")
    }
}
