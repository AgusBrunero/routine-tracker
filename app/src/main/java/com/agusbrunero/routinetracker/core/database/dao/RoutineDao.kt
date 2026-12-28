package com.agusbrunero.routinetracker.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.agusbrunero.routinetracker.core.database.entity.BannerPhotoEntity
import com.agusbrunero.routinetracker.core.database.entity.RoutineEntity
import com.agusbrunero.routinetracker.core.model.RoutineBanner
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {

    @Query("SELECT * FROM routines WHERE is_archived = 0 ORDER BY created_at DESC")
    fun getActiveRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines WHERE is_archived = 1 ORDER BY created_at DESC")
    fun getArchivedRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines WHERE id = :id")
    fun getRoutineById(id: Long): Flow<RoutineEntity?>

    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun getRoutineByIdOneShot(id: Long): RoutineEntity?

    @Query("SELECT * FROM routines WHERE is_archived = 0")
    suspend fun getAllActiveRoutinesOneShot(): List<RoutineEntity>

    @Query("SELECT * FROM routines WHERE is_archived = 0 AND reminder_time IS NOT NULL")
    suspend fun getActiveReminders(): List<RoutineEntity>

    @Upsert
    suspend fun upsertRoutine(routine: RoutineEntity): Long

    @Query("SELECT jpeg FROM banner_photos WHERE routine_id = :id")
    suspend fun getBannerPhoto(id: Long): ByteArray?

    @Query("SELECT EXISTS(SELECT 1 FROM banner_photos WHERE routine_id = :id)")
    suspend fun hasBannerPhoto(id: Long): Boolean

    @Upsert
    suspend fun upsertPhoto(photo: BannerPhotoEntity)

    @Query("DELETE FROM banner_photos WHERE routine_id = :id")
    suspend fun deletePhoto(id: Long)

    @Transaction
    suspend fun saveRoutine(routine: RoutineEntity, newPhoto: ByteArray?): Long {
        val result = upsertRoutine(routine)
        // Room returns -1 on updates. Restoring a routine must retain its existing photo.
        val id = routine.id.takeIf { it > 0 } ?: result
        when {
            routine.banner != RoutineBanner.PHOTO -> if (routine.id > 0) deletePhoto(id)
            newPhoto != null -> upsertPhoto(BannerPhotoEntity(id, newPhoto))
            else -> check(hasBannerPhoto(id)) { "Photo banner requires an image" }
        }
        return id
    }

    @Query("UPDATE routines SET is_archived = 1 WHERE id = :id")
    suspend fun archiveRoutine(id: Long)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutine(id: Long)
}
