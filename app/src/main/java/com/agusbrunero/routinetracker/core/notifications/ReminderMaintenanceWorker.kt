package com.agusbrunero.routinetracker.core.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

@HiltWorker
class ReminderMaintenanceWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val scheduler: ReminderScheduler
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        if (scheduler.refresh()) Result.success() else Result.retry()

    companion object {
        fun enqueue(context: Context) {
            val now = ZonedDateTime.now()
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            val request = PeriodicWorkRequestBuilder<ReminderMaintenanceWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(Duration.between(now, midnight))
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "daily-reminder-maintenance", ExistingPeriodicWorkPolicy.KEEP, request
            )
        }
    }
}
