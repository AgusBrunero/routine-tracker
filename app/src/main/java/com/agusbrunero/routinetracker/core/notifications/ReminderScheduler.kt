package com.agusbrunero.routinetracker.core.notifications

import android.util.Log
import com.agusbrunero.routinetracker.core.database.dao.RoutineCompletionDao
import com.agusbrunero.routinetracker.core.database.dao.RoutineDao
import com.agusbrunero.routinetracker.core.database.entity.toExternalModel
import com.agusbrunero.routinetracker.core.datastore.UserPreferencesRepository
import com.agusbrunero.routinetracker.core.util.IoDispatcher
import com.agusbrunero.routinetracker.domain.evaluator.ReminderEvaluator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    private val routines: RoutineDao,
    private val completions: RoutineCompletionDao,
    private val preferences: UserPreferencesRepository,
    private val platform: AndroidReminders,
    @IoDispatcher private val dispatcher: CoroutineDispatcher
) {
    private val mutex = Mutex()

    /** Serialize reads and alarm replacement so an older snapshot cannot win a race with an edit. */
    suspend fun refresh(changedId: Long? = null, alarmMillis: Long? = null): Boolean = withContext(dispatcher) {
        mutex.withLock {
            try {
                changedId?.let(platform::dismiss)
                val prefs = preferences.userPreferencesFlow.first()
                if (!prefs.notificationsEnabled || platform.access() != ReminderAccess.READY) {
                    platform.schedule(null)
                    platform.dismissAll()
                    return@withLock true
                }

                val active = routines.getActiveReminders().map { it.toExternalModel() }
                if (active.isNotEmpty()) platform.createChannel(prefs.language)
                val now = ZonedDateTime.now()
                val next = active.asSequence().mapNotNull { ReminderEvaluator.nextAfter(it, now) }.minOrNull()
                platform.schedule(next?.toInstant()?.toEpochMilli())

                if (alarmMillis != null) {
                    for (routine in active) {
                        if (!ReminderEvaluator.isDue(routine, alarmMillis, now)) continue
                        val log = completions.getCompletionForRoutineAndDate(routine.id, now.toLocalDate())
                        if (log?.isCompleted != true) platform.post(routine, prefs.language, now)
                    }
                }
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // A denied alarm or unavailable system service must not turn a saved edit into a failed write.
                Log.w("RoutineReminders", "Could not refresh reminders", e)
                false
            }
        }
    }
}
