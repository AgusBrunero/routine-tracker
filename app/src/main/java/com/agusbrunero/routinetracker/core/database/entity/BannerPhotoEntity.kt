package com.agusbrunero.routinetracker.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

// Keep image bytes out of routine lists, agenda flows and reminder queries.
@Entity(
    tableName = "banner_photos",
    foreignKeys = [ForeignKey(
        entity = RoutineEntity::class,
        parentColumns = ["id"],
        childColumns = ["routine_id"],
        onDelete = ForeignKey.CASCADE
    )]
)
class BannerPhotoEntity(
    @PrimaryKey @ColumnInfo(name = "routine_id") val routineId: Long,
    @ColumnInfo(name = "jpeg") val jpeg: ByteArray
)
