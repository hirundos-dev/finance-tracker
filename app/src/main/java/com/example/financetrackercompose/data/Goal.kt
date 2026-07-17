package com.example.financetrackercompose.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val keyword: String,
    val targetAmount: Double,
    val iconName: String = "",
    val colorIndex: Int = 0
)
