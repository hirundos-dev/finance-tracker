package com.example.marle.data

import androidx.compose.runtime.Stable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Банк. Преднастроенные приходят из [bankPresets], свои пользователь добавляет
 * вручную ([isCustom] = true). Уникальность имени — чтобы «свой банк» не размножался
 * при повторном вводе того же названия.
 */
@Stable
@Entity(
    tableName = "banks",
    indices = [Index(value = ["name"], unique = true)]
)
data class Bank(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val presetKey: String = "",
    val colorIndex: Int = 0,
    val logoKey: String = "",
    val isCustom: Boolean = false,
    /** Относительный путь к фото в `filesDir`, пустая строка — фото нет. */
    val imagePath: String = "",
    /** Имя иконки из `availableIcons`, пустая строка — иконка не выбрана. */
    val iconName: String = ""
)
