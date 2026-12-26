package com.agusbrunero.routinetracker.core.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.agusbrunero.routinetracker.core.util.IoDispatcher
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject @IoDispatcher lateinit var dispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        val trigger = when (intent.action) {
            AndroidReminders.ACTION_FIRE -> intent.getLongExtra(AndroidReminders.EXTRA_TRIGGER, -1L)
                .takeIf { it > 0 } ?: return
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> null
            else -> return
        }
        val pending = goAsync()
        CoroutineScope(dispatcher).launch {
            try {
                scheduler.refresh(alarmMillis = trigger)
            } finally {
                pending.finish()
            }
        }
    }
}
