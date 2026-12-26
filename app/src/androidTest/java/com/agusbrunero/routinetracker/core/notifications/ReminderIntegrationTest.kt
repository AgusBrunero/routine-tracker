package com.agusbrunero.routinetracker.core.notifications

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderIntegrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun recoveryBroadcastsReachPrivateReceiver() {
        val actions = listOf(
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        for (action in actions) {
            val handlers = context.packageManager.queryBroadcastReceivers(
                Intent(action).setPackage(context.packageName), 0
            )
            val receiver = handlers.single { it.activityInfo.name == ReminderReceiver::class.java.name }
            assertFalse(receiver.activityInfo.exported)
        }
    }

    @Test fun hiltFactoryRunsMaintenanceAndPeriodicWorkIsUnique() = runBlocking {
        val manager = WorkManager.getInstance(context)
        ReminderMaintenanceWorker.enqueue(context)
        val request = OneTimeWorkRequestBuilder<ReminderMaintenanceWorker>().build()
        manager.enqueue(request)
        val result = withTimeout(30_000) {
            manager.getWorkInfoByIdFlow(request.id).first { it?.state?.isFinished == true }
        }
        assertEquals(WorkInfo.State.SUCCEEDED, result?.state)
        val jobs = manager.getWorkInfosForUniqueWork("daily-reminder-maintenance").get()
        assertTrue(jobs.count { !it.state.isFinished } == 1)
    }
}
