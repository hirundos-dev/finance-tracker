package com.example.marle.data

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
 */
interface BackupRestoreRepository {
    suspend fun replaceAll(
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal>
    ): RestoreReport
}

data class RestoreReport(
    val categoriesCount: Int,
    val transactionsCount: Int,
    val goalsCount: Int,
    val duplicates: Int
)
