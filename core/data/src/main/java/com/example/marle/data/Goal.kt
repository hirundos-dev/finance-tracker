package com.example.marle.data

import androidx.compose.runtime.Stable
import androidx.room.Entity
import androidx.room.PrimaryKey

@Stable
@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    /** Ключевое слово для совпадения с комментарием операции; пустое — взносы не попадают в цель. */
    val keyword: String = "",
    /** Целевая сумма в минорных единицах (копейках). */
    val targetAmountMinor: Long,
    /** Уже накопленная сумма до первой транзакции по цели. Отображение = это + расходы по ключу. */
    val initialAmountMinor: Long = 0L,
    /** Дата срока без времени: LocalDate.toEpochDay(). */
    val deadlineEpochDay: Long? = null,
    /** Дата создания без времени: LocalDate.toEpochDay(). Без взносов статус считается от неё. */
    val createdAtEpochDay: Long? = null
)
