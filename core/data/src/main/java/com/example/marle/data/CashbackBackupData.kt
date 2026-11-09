package com.example.marle.data

import java.time.YearMonth

/**
 * Кешбэк в переносимом виде: справочники и записи связаны по именам, а не по id,
 * потому что id на новом устройстве будут другими.
 *
 * В [banks] и [categories] попадают только пользовательские сущности: преднастройки
 * восстанавливаются приложением само, а переносить их незачем. Записи при этом могут
 * ссылаться и на преднастройки — имя в них уже разрешено.
 */
data class CashbackBackupData(
    val banks: List<Bank> = emptyList(),
    val categories: List<CashbackCategory> = emptyList(),
    val entries: List<CashbackBackupEntry> = emptyList()
) {
    val isEmpty: Boolean
        get() = banks.isEmpty() && categories.isEmpty() && entries.isEmpty()
}

/**
 * Запись кешбэка без ссылок на id. [isAtOrAfter] повторяет фильтр «текущий и будущие
 * месяцы» без аллокаций: сравнение идёт в монотонном «индексе месяца».
 */
data class CashbackBackupEntry(
    val bankName: String,
    val categoryName: String,
    val percent: Double,
    val year: Int,
    val month: Int
) {
    fun isAtOrAfter(from: YearMonth): Boolean =
        year * 12 + month >= from.year * 12 + from.monthValue
}
