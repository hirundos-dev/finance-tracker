package com.example.marle.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Вид работы в записи: замена, проверка или своя работа. */
enum class CarWorkKind { REPLACE, CHECK, CUSTOM }

/**
 * Работа внутри записи журнала. Интервалы хранятся снимком на момент записи:
 * если регламент в приложении поменяют, история не пересчитается задним числом.
 */
@Entity(
    tableName = "car_record_works",
    foreignKeys = [
        ForeignKey(
            entity = CarRecord::class,
            parentColumns = ["id"],
            childColumns = ["recordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recordId"), Index("workKey")]
)
data class CarRecordWork(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val recordId: Long,
    /** Ключ работы из каталога регламента; null у своей работы. */
    val workKey: String? = null,
    val title: String,
    val kind: CarWorkKind,
    /** Интервал по пробегу, км; null — по пробегу не напоминаем. */
    val intervalKm: Int? = null,
    /** Интервал по времени, мес; null — по времени не напоминаем. */
    val intervalMonths: Int? = null,
    /** Официальный интервал VW по пробегу, км — для справки. */
    val officialKm: Int? = null,
    /** Официальный интервал VW по времени, мес — для справки. */
    val officialMonths: Int? = null
)
