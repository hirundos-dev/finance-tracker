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
    val keyword: String,
    val targetAmount: Double,
    /** Уже накопленная сумма до первой транзакции по цели. Отображение = это + расходы по ключу. */
    val initialAmount: Double = 0.0,
    val iconName: String = "",
    val colorIndex: Int = 0
)
