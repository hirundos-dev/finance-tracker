package com.example.marle.data

import androidx.compose.runtime.Stable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Категория кешбэка — отдельный справочник, не связанный с категориями трат.
 * Имя преднастроенной категории локализуется в UI по [presetKey].
 *
 * [iconName] — имя иконки из `availableIcons`, [colorIndex] — индекс палитры
 * `categoryPalette`. У преднастроек оба проставлены миграцией 14→15; у строк,
 * где выбора не было, `colorIndex` = `CashbackColorUnset` и цвет считается по
 * кругу от `id` (как было до появления колонки).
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
    val isCustom: Boolean = false,
    val iconName: String = "",
    val colorIndex: Int = -1,
    /** Относительный путь к фото в `filesDir`, пустая строка — фото нет. */
    val imagePath: String = ""
)
