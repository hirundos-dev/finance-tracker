package com.example.marle.data

import androidx.compose.runtime.Stable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Stable
@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class Category(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val keywords: String = "",
    val type: TransactionType,
    val isDefault: Boolean = false,
    val iconName: String = "",
    val colorIndex: Int = 0,
    /** Относительный путь к фото в `filesDir`, пустая строка — фото нет. */
    val imagePath: String = ""
)