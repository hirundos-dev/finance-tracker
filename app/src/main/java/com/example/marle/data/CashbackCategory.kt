package com.example.marle.data

import androidx.compose.runtime.Stable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Категория кешбэка — отдельный справочник, не связанный с категориями трат.
 * Имя преднастроенной категории локализуется в UI по [presetKey].
 */
@Stable
@Entity(
    tableName = "cashback_categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CashbackCategory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val presetKey: String = "",
    val isCustom: Boolean = false
)
