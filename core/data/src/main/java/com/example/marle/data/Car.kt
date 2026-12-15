package com.example.marle.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Машина в гараже: модель, двигатель и текущий пробег.
 *
 * Схема готова к нескольким машинам, но интерфейс пока работает с одной —
 * журнал всегда открывает первую.
 */
@Entity(tableName = "cars")
data class Car(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** Марка, например «Volkswagen». */
    val brand: String,
    /** Модель, например «Golf V». */
    val model: String,
    /** Код двигателя, например «BCA». */
    val engineCode: String,
    /** Название двигателя для интерфейса, например «1.4, 75 л.с.». */
    val engineTitle: String,
    /** Коробка передач, например «MQ200». */
    val gearbox: String,
    /** Текущий пробег, км. Только растёт: меньшие значения не применяются. */
    val odometerKm: Int,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
