package com.example.marle.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "merchants", indices = [Index(value = ["name"], unique = true)])
data class Merchant(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val keywords: String = "",
    val iconName: String = "",
    val colorIndex: Int = 0,
    val imagePath: String = "",
    val presetKey: String = "",
    val isCustom: Boolean = true,
    val sortOrder: Int = 0
)
