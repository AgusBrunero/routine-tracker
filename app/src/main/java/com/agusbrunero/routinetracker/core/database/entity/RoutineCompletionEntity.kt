package com.agusbrunero.routinetracker.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.agusbrunero.routinetracker.core.model.RatingLevel
import com.agusbrunero.routinetracker.core.model.RoutineCompletion
import java.time.LocalDate

@Entity(
    tableName = "routine_completions",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routine_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["routine_id", "date"], unique = true)]
)
data class RoutineCompletionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "routine_id")
    val routineId: Long,
    @ColumnInfo(name = "date")
    val date: LocalDate,
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean,
    @ColumnInfo(name = "numeric_value")
    val numericValue: Float?,
    @ColumnInfo(name = "rating_value")
    val ratingValue: RatingLevel?,
    @ColumnInfo(name = "completed_at")
    val completedAt: Long?,
    @ColumnInfo(name = "is_carried_over")
    val isCarriedOver: Boolean = false
)

fun RoutineCompletionEntity.toExternalModel(): RoutineCompletion = RoutineCompletion(
    id = id,
    routineId = routineId,
    date = date,
    isCompleted = isCompleted,
    numericValue = numericValue,
    ratingValue = ratingValue,
    completedAt = completedAt,
    isCarriedOver = isCarriedOver
)

fun RoutineCompletion.toEntity(): RoutineCompletionEntity = RoutineCompletionEntity(
    id = id,
    routineId = routineId,
    date = date,
    isCompleted = isCompleted,
    numericValue = numericValue,
    ratingValue = ratingValue,
    completedAt = completedAt,
    isCarriedOver = isCarriedOver
)
