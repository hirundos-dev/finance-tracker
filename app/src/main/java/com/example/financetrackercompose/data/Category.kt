package com.example.financetrackercompose.data

import androidx.compose.runtime.Stable
import androidx.room.Entity
import androidx.room.PrimaryKey

@Stable
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val keywords: String = "",
    val type: TransactionType,
    val isDefault: Boolean = false,
    val iconName: String = "",
    val colorIndex: Int = 0
)