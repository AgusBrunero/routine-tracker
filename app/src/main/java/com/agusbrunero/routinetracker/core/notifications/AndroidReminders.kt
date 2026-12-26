package com.agusbrunero.routinetracker.core.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import com.agusbrunero.routinetracker.MainActivity
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.model.Routine
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.ZonedDateTime
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class ReminderAccess { NOTIFICATIONS, CHANNEL, ALARMS, READY, PAUSED }

@Singleton
class AndroidReminders @Inject constructor(@ApplicationContext private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)

    fun access(): ReminderAccess = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
            ReminderAccess.NOTIFICATIONS
        !notifications.areNotificationsEnabled() -> ReminderAccess.NOTIFICATIONS
        notifications.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE ->
            ReminderAccess.CHANNEL
        !alarms.canScheduleExactAlarms() -> ReminderAccess.ALARMS
        else -> ReminderAccess.READY
    }

    private fun localizedContext(language: String): Context {
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale.forLanguageTag(language))
        return context.createConfigurationContext(config)
    }

    fun createChannel(language: String) {
        val name = localizedContext(language).getString(R.string.reminder_channel)
        notifications.createNotificationChannel(NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_DEFAULT))
    }

    /** One stable identity replaces the previous alarm, including after process death. */
    fun schedule(triggerMillis: Long?) {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ACTION_FIRE)
        if (triggerMillis == null) {
            PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE)
                ?.let { alarms.cancel(it) }
            return
        }
        val operation = PendingIntent.getBroadcast(
            context, 0, intent.putExtra(EXTRA_TRIGGER, triggerMillis),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        if (alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
        }
    }

    fun post(routine: Routine, language: String, now: ZonedDateTime) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val openAgenda = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_reminder)
            .setContentTitle(routine.title)
            .setContentText(localizedContext(language).getString(R.string.reminder_body))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setContentIntent(openAgenda)
            .setAutoCancel(true)
            .setTimeoutAfter(Duration.between(now, midnight).toMillis().coerceAtLeast(1))
            .build()
        notifications.notify(routine.id.toString(), NOTIFICATION_ID, notification)
    }

    fun dismiss(id: Long) = notifications.cancel(id.toString(), NOTIFICATION_ID)

    fun dismissAll() {
        notifications.activeNotifications.filter { it.notification.channelId == CHANNEL }
            .forEach { notifications.cancel(it.tag, it.id) }
    }

    companion object {
        const val CHANNEL = "routine_reminders"
        const val ACTION_FIRE = "com.agusbrunero.routinetracker.REMIND"
        const val EXTRA_TRIGGER = "trigger_millis"
        private const val NOTIFICATION_ID = 1
    }
}
