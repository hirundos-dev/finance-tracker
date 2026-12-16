package com.example.marle.data

import java.time.YearMonth

/**
 * Атомарная замена всех данных — режим «Восстановить».
 *
 * Отдельный репозиторий, а не три вызова подряд из ViewModel: очистка трёх таблиц
 * и последующая вставка обязаны быть одной транзакцией. Иначе сбой в середине
 * оставляет пользователя с пустой базой — что и происходило до этого.
 *
 * Пустой набор данных метод не отвергает: это политика вызывающего (см.
 * `BackupViewModel.restoreAll`, который отказывает пользователю понятным
 * сообщением до вызова). Здесь контракт простой — «замени содержимое на это».
 *
 * [cashback] = `null` означает «в файле не было блока кешбэка»: тогда существующие
 * записи не трогаются. Если блок есть, удаляются только текущие и будущие записи
 * (начиная с [cashbackFrom]), прошлые остаются как есть.
 *
 * [merchants] = `null` означает «в файле не было мерчантов»: таблица очищается и
 * засевается только предустановками. Не-null — полная замена строками из файла.
 *
 * [tasks] = `null` означает «в файле не было задач»: существующие задачи не
 * трогаются. Не-null — полная замена (пустой список очищает таблицу).
 *
 * [car] = `null` означает «в файле не было блока авто-журнала»: машина и записи
 * не трогаются. Не-null — полная замена журнала.
 */
interface BackupRestoreRepository {
    suspend fun replaceAll(
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal>,
        cashback: CashbackBackupData? = null,
        cashbackFrom: YearMonth? = null,
        merchants: List<Merchant>? = null,
        tasks: List<Task>? = null,
        car: CarBackupData? = null
    ): RestoreReport

    /**
     * Режим «Импорт»: только добавляет кешбэк, ничего не удаляя. Записи раньше [from]
     * пропускаются. Возвращает число вставленных записей.
     */
    suspend fun importCashback(cashback: CashbackBackupData, from: YearMonth): Int
}

data class RestoreReport(
    val categoriesCount: Int,
    val transactionsCount: Int,
    val goalsCount: Int,
    val duplicates: Int,
    val cashbackCount: Int = 0,
    val merchantsCount: Int = 0,
    val tasksCount: Int = 0,
    val carRecordsCount: Int = 0
)
