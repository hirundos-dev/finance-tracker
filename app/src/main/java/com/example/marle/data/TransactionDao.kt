package com.example.marle.data

import androidx.room.*
import androidx.paging.PagingSource
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    // 1. ВСТАВКА новой транзакции
    @Insert
    suspend fun insert(transaction: Transaction)

    // 1.1 ВСТАВКА с игнорированием дубликатов
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOrIgnore(transaction: Transaction): Long

    // 1.2 МАССОВАЯ ВСТАВКА с игнорированием дубликатов
    @androidx.room.Transaction
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllOrIgnore(transactions: List<Transaction>): List<Long>

    // 2. ОБНОВЛЕНИЕ существующей транзакции
    @Update
    suspend fun update(transaction: Transaction)

       // 3. УДАЛЕНИЕ транзакции
    @Delete
    suspend fun delete(transaction: Transaction)

    // 4. ПОЛУЧИТЬ ВСЕ транзакции (от новых к старым)
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    suspend fun getAllTransactionsOnce(): List<Transaction>

    // 5. ПОЛУЧИТЬ СУММУ всех доходов или расходов
    @Query("SELECT SUM(amount) FROM transactions WHERE type = :type")
    fun getTotalByType(type: TransactionType): Flow<Double?>

    // 6.1 ПОЛУЧИТЬ транзакцию по ID
    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): Transaction?

    // 7. ПОЛУЧИТЬ транзакции по категории (например, все "Продукты")
    @Query("SELECT * FROM transactions WHERE category = :category ORDER BY date DESC")
    fun getTransactionsByCategory(category: String): Flow<List<Transaction>>

    // 7.1 ПОЛУЧИТЬ транзакции по категории + месяцу
    @Query("SELECT * FROM transactions WHERE category = :category AND date BETWEEN :startDate AND :endDate ORDER BY date DESC")
    fun getTransactionsByCategoryAndDate(category: String, startDate: Long, endDate: Long): Flow<List<Transaction>>

    // 7.2 ПОЛУЧИТЬ транзакции по ключевому слову (для целей)
    @Query("SELECT * FROM transactions WHERE LOWER(note) = :keyword ORDER BY date DESC")
    fun getTransactionsByKeyword(keyword: String): Flow<List<Transaction>>

    @Query(
        """
        SELECT * FROM transactions
        WHERE date BETWEEN :startDate AND :endDate
          AND (:type IS NULL OR type = :type)
        ORDER BY date DESC
        """
    )
    fun getTransactionsFilteredPaged(
        startDate: Long,
        endDate: Long,
        type: TransactionType?
    ): PagingSource<Int, Transaction>

    // 7.4 ПОИСК ПО КЛЮЧЕВОМУ СЛОВУ ВНУТРИ ПЕРИОДА И ТИПА (для экрана «История»)
    @Query(
        """
        SELECT * FROM transactions
        WHERE rowid IN (
            SELECT rowid FROM transactions_fts WHERE transactions_fts MATCH :match
        )
          AND date BETWEEN :startDate AND :endDate
          AND (:type IS NULL OR type = :type)
        ORDER BY date DESC
        """
    )
    fun getTransactionsSearchFtsPaged(
        startDate: Long,
        endDate: Long,
        type: TransactionType?,
        match: String
    ): PagingSource<Int, Transaction>

    // 7.5 ПОИСК ПО ТОЧНОЙ СУММЕ ВНУТРИ ПЕРИОДА И ТИПА
    @Query(
        """
        SELECT * FROM transactions
        WHERE amount = :amount
          AND date BETWEEN :startDate AND :endDate
          AND (:type IS NULL OR type = :type)
        ORDER BY date DESC
        """
    )
    fun getTransactionsSearchAmountPaged(
        startDate: Long,
        endDate: Long,
        type: TransactionType?,
        amount: Double
    ): PagingSource<Int, Transaction>

    @Query(
        """
        SELECT * FROM transactions WHERE rowid IN (
            SELECT rowid FROM transactions_fts WHERE transactions_fts MATCH :query
        )
        ORDER BY date DESC
        """
    )
    fun searchTransactions(query: String): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE amount = :amount ORDER BY date DESC")
    fun searchByAmount(amount: Double): Flow<List<Transaction>>

    // 7.3 ПОЛУЧИТЬ СВОДКУ доходов/расходов за период (один запрос)
    @Query("""
        SELECT COALESCE(SUM(CASE WHEN type = :incomeType THEN amount ELSE 0 END), 0) AS income,
               COALESCE(SUM(CASE WHEN type = :expenseType THEN amount ELSE 0 END), 0) AS expense
        FROM transactions WHERE date BETWEEN :startDate AND :endDate
    """)
    fun getPeriodSummary(startDate: Long, endDate: Long, incomeType: TransactionType, expenseType: TransactionType): Flow<PeriodSummaryDto>

    // 9. ОБНОВИТЬ название категории у всех транзакций (при переименовании)
    @Query("UPDATE transactions SET category = :newName WHERE category = :oldName")
    suspend fun updateCategoryName(oldName: String, newName: String)

    // 10. ОЧИСТИТЬ категорию у всех транзакций (при удалении категории)
    @Query("UPDATE transactions SET category = 'Без категории' WHERE category = :categoryName")
    suspend fun clearCategoryName(categoryName: String)

    // 10.1 УДАЛИТЬ ВСЕ транзакции
    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    // 10.1a ПОЛУЧИТЬ количество транзакций
    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun getCount(): Int

    // 10.1d ПОСЛЕДНЯЯ дата операции (для напоминаний; null = база пуста)
    @Query("SELECT MAX(date) FROM transactions")
    suspend fun getLastTransactionDate(): Long?

    // 10.1b СРЕДНИЙ расход по категории за 3 предыдущих месяца
    @Query("""
        SELECT COALESCE(SUM(amount), 0) / 3.0
        FROM transactions
        WHERE category = :category AND type = :type
          AND date BETWEEN :startDate AND :endDate
    """)
    suspend fun getAverageMonthlyAmount(category: String, type: TransactionType, startDate: Long, endDate: Long): Double

    // 10.1c СУММА по категории и типу за период (сравнение года с предыдущим)
    @Query("""
        SELECT COALESCE(SUM(amount), 0)
        FROM transactions
        WHERE category = :category AND type = :type
          AND date BETWEEN :startDate AND :endDate
    """)
    suspend fun getCategorySumByTypeAndPeriod(category: String, type: TransactionType, startDate: Long, endDate: Long): Double

    // 10.2 ПРОВЕРКА существования дубликата
    @Query("SELECT COUNT(*) FROM transactions WHERE date = :date AND amount = :amount AND category = :category AND note = :note")
    suspend fun countByUnique(date: Long, amount: Double, category: String, note: String): Int

    // 11. АГРЕГИРОВАННЫЕ ДАННЫЕ ПО МЕСЯЦАМ (для Dashboard)
    @Query(
        """
        SELECT
          CAST(strftime('%Y', date / 1000, 'unixepoch', 'localtime') AS INTEGER) AS year,
          CAST(strftime('%m', date / 1000, 'unixepoch', 'localtime') AS INTEGER) AS month,
          type,
          COALESCE(SUM(amount), 0) AS total
        FROM transactions
        GROUP BY year, month, type
        ORDER BY year ASC, month ASC, type
        """
    )
    fun getMonthTotals(): Flow<List<MonthTotalDto>>

    @Query(
        """
        SELECT
          CAST(strftime('%Y', date / 1000, 'unixepoch', 'localtime') AS INTEGER) AS year,
          CAST(strftime('%m', date / 1000, 'unixepoch', 'localtime') AS INTEGER) AS month,
          type,
          category,
          COALESCE(SUM(amount), 0) AS totalAmount,
          COUNT(*) AS count
        FROM transactions
        GROUP BY year, month, type, category
        ORDER BY year ASC, month ASC, type, totalAmount DESC
        """
    )
    fun getMonthCategoryTotals(): Flow<List<MonthCategoryDto>>

    companion object {
        /** Default category for uncategorized transactions. Must match SQL in clearCategoryName(). */
        const val UNCATEGORIZED_CATEGORY = "Без категории"
    }
}