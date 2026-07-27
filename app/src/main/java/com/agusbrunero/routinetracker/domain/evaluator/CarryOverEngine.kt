package com.agusbrunero.routinetracker.domain.evaluator

import com.agusbrunero.routinetracker.core.model.AgendaItem
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.RoutineCompletion
import java.time.LocalDate

object CarryOverEngine {

    private const val MAX_CARRY_OVER_LOOKBACK_DAYS = 30L

    /**
     * Evaluates the daily agenda items for a target date, including scheduled items
     * and carried-over uncompleted items from previous days.
     */
    fun evaluateAgendaForDate(
        targetDate: LocalDate,
        routines: List<Routine>,
        completions: List<RoutineCompletion>
    ): List<AgendaItem> {
        val completionMap = completions.associateBy { it.routineId to it.date }
        val agendaItems = mutableListOf<AgendaItem>()

        for (routine in routines) {
            // 1. Check if routine is scheduled directly on targetDate
            val isDueToday = RecurrenceEvaluator.isRoutineDueOnDate(routine, targetDate)
            val todayCompletion = completionMap[routine.id to targetDate]

            if (isDueToday) {
                agendaItems.add(
                    AgendaItem(
                        routine = routine,
                        completion = todayCompletion,
                        targetDate = targetDate,
                        isCarriedOver = false,
                        originalDate = targetDate
                    )
                )
            }

            if (routine.carryOverEnabled) {
                // 2. Check if there are uncompleted past instances requiring carry-over
                val carriedOverDate = findUncompletedCarryOverDate(routine, targetDate, completionMap)
                if (carriedOverDate != null) {
                    val pastCompletion = completionMap[routine.id to carriedOverDate]
                    agendaItems.add(
                        AgendaItem(
                            routine = routine,
                            completion = pastCompletion,
                            targetDate = targetDate,
                            isCarriedOver = true,
                            originalDate = carriedOverDate
                        )
                    )
                }
            }
        }

        return agendaItems
    }

    private fun findUncompletedCarryOverDate(
        routine: Routine,
        targetDate: LocalDate,
        completionMap: Map<Pair<Long, LocalDate>, RoutineCompletion>
    ): LocalDate? {
        val startDate = routine.startDate
        var checkDate = targetDate.minusDays(1)
        val earliestDate = targetDate.minusDays(MAX_CARRY_OVER_LOOKBACK_DAYS)
            .let { if (it.isBefore(startDate)) startDate else it }

        while (!checkDate.isBefore(earliestDate)) {
            if (RecurrenceEvaluator.isRoutineDueOnDate(routine, checkDate)) {
                val completion = completionMap[routine.id to checkDate]
                if (completion == null || !completion.isCompleted) {
                    return checkDate
                }
            }
            checkDate = checkDate.minusDays(1)
        }

        return null
    }
}
