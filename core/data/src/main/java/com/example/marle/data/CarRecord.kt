package com.example.marle.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Запись журнала: работы, сделанные в одну дату на одном пробеге
 * (например, «масло + масляный фильтр + воздушный»).
 */
@Entity(
    tableName = "car_records",
    foreignKeys = [
        ForeignKey(
            entity = Car::class,
            parentColumns = ["id"],
            childColumns = ["carId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("carId")]
)
data class CarRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val carId: Long,
    /** Дата работы без времени: `LocalDate.toEpochDay()`. */
    val dateEpochDay: Long,
    /** Пробег на момент работы, км. */
    val odometerKm: Int,
    /** Заметка: что делали, где, какие детали. */
    val note: String? = null,
    /** Путь к фото в приватном хранилище приложения; null — фото нет. */
    val photoPath: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)
