package com.example.marle.data

import androidx.compose.runtime.Stable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Stable
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["date"]),
        Index(value = ["type"]),
        Index(value = ["category"]),
        Index(
            value = ["date", "amountMinor", "category", "note"],
            unique = true
        )
    ]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** Сумма в минорных единицах (копейках): 1 ₽ = 100. */
    val amountMinor: Long,
    val category: String,
    val type: TransactionType,
    val date: Long,
    val note: String = ""
)

enum class TransactionType {
    INCOME, EXPENSE
}