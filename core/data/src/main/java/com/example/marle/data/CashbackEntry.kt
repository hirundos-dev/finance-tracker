package com.example.marle.data

import androidx.compose.runtime.Stable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Запись кешбэка: какой процент даёт банк по категории в конкретный месяц.
 * Уникальность (банк, категория, год, месяц) гарантирует, что повторная правка
 * обновляет строку, а не создаёт вторую.
 */
@Stable
@Entity(
    tableName = "cashback_entries",
    foreignKeys = [
        ForeignKey(
            entity = Bank::class,
            parentColumns = ["id"],
            childColumns = ["bankId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CashbackCategory::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["bankId", "categoryId", "year", "month"], unique = true),
        Index(value = ["year", "month"]),
        Index(value = ["categoryId"])
    ]
)
data class CashbackEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bankId: Long,
    val categoryId: Long,
    val percent: Double,
    val year: Int,
    val month: Int
)
