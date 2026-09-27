package com.example.marle.data

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flowOf
import com.example.marle.utils.AndroidLogger
import com.example.marle.utils.Level

// Служебные символы FTS4: кавычки, звёздочка, скобки, каретка, фигурные скобки,
// !, ~, обратный слэш, а также двоеточие — по нему FTS4 трактует запрос как фильтр
// по колонке («note:abc»). Без его экранирования запрос вроде «встреча 10:30» упал бы
// с SQLiteException прямо в MATCH.
private val ftsEscapeRegex = Regex("[\"'*^(){}!~\\\\:]")

// Дефис разбивает слово, а не выбрасывается: токенизатор FTS4 сам делит «well-known»
// на токены well + known и дефис отбрасывает, поэтому в MATCH надо уйти ровно так же —
// «well known*». Отсюда два следствия, из-за которых дефис нельзя просто удалять:
// «wellknown*» не нашёл бы ничего, а дефис в начале («-5») FTS4 прочитал бы как
// унарное «не» и упал бы с malformed MATCH expression.
private val ftsSplitRegex = Regex("[\\s-]+")

class TransactionRepositoryImpl(
    private val transactionDao: TransactionDao
) : TransactionRepository {
    private val logger = AndroidLogger.getLogger(TransactionRepositoryImpl::class.java.name)

    private val pagingConfig = PagingConfig(
        pageSize = 30,
        prefetchDistance = 10,
        enablePlaceholders = false
    )

    private val _onError = MutableSharedFlow<Unit>(extraBufferCapacity = 64)
    override val onError: SharedFlow<Unit> = _onError.asSharedFlow()

    override fun getAllTransactions(): Flow<List<Transaction>> =
        transactionDao.getAllTransactions()
            .catchDbErrors(logger, "getAllTransactions", emptyList(), _onError)

    override suspend fun getAllTransactionsOnce(): List<Transaction> =
        try {
            transactionDao.getAllTransactionsOnce()
        } catch (e: Exception) {
            logger.log(Level.WARNING, "getAllTransactionsOnce failed", e)
            _onError.tryEmit(Unit)
            emptyList()
        }

    override fun getTransactionsByCategory(category: String): Flow<List<Transaction>> =
        transactionDao.getTransactionsByCategory(category)
            .catchDbErrors(logger, "getTransactionsByCategory", emptyList(), _onError)

    override fun getTransactionsByCategoryAndDate(category: String, startDate: Long, endDate: Long): Flow<List<Transaction>> =
        transactionDao.getTransactionsByCategoryAndDate(category, startDate, endDate)
            .catchDbErrors(logger, "getTransactionsByCategoryAndDate", emptyList(), _onError)

    override fun getTransactionsFilteredPaged(
        startDate: Long,
        endDate: Long,
        type: TransactionType?
    ): Flow<PagingData<Transaction>> = Pager(
        config = pagingConfig,
        pagingSourceFactory = {
            transactionDao.getTransactionsFilteredPaged(
                startDate = startDate,
                endDate = endDate,
                type = type
            )
        }
    ).flow

    override fun getTransactionsSearchPaged(
        startDate: Long,
        endDate: Long,
        type: TransactionType?,
        query: String
    ): Flow<PagingData<Transaction>> {
        val normalized = query.trim()
        if (normalized.isBlank()) {
            return getTransactionsFilteredPaged(startDate, endDate, type)
        }
        val numeric = normalized.toDoubleOrNull()
        if (numeric != null) {
            return Pager(
                config = pagingConfig,
                pagingSourceFactory = {
                    transactionDao.getTransactionsSearchAmountPaged(
                        startDate = startDate,
                        endDate = endDate,
                        type = type,
                        amount = numeric
                    )
                }
            ).flow
        }
        // Запрос состоит только из экранируемых символов — искать нечего.
        // Возвращаем пустой список, а не весь период: запрос не пустой.
        val ftsQuery = buildFtsQuery(normalized)
            ?: return flowOf(PagingData.empty<Transaction>())
        return Pager(
            config = pagingConfig,
            pagingSourceFactory = {
                transactionDao.getTransactionsSearchFtsPaged(
                    startDate = startDate,
                    endDate = endDate,
                    type = type,
                    match = ftsQuery
                )
            }
        ).flow
    }

    override fun searchTransactions(query: String): Flow<List<Transaction>> {
        val normalized = query.trim()
        if (normalized.isBlank()) return flowOf(emptyList())
        val numeric = normalized.toDoubleOrNull()
        if (numeric != null) {
            return transactionDao.searchByAmount(numeric)
                .catchDbErrors(logger, "searchByAmount", emptyList(), _onError)
        }
        val ftsQuery = buildFtsQuery(normalized) ?: return flowOf(emptyList())
        return transactionDao.searchTransactions(ftsQuery)
            .catchDbErrors(logger, "searchTransactions", emptyList(), _onError)
    }

    override fun searchByAmount(amount: Double): Flow<List<Transaction>> =
        transactionDao.searchByAmount(amount)
            .catchDbErrors(logger, "searchByAmount", emptyList(), _onError)

    override fun getTransactionsByKeyword(keyword: String): Flow<List<Transaction>> =
        transactionDao.getTransactionsByKeyword(keyword)
            .catchDbErrors(logger, "getTransactionsByKeyword", emptyList(), _onError)

    override suspend fun getTransactionById(id: Long): Transaction? =
        transactionDao.getTransactionById(id)

    override fun getPeriodSummary(startDate: Long, endDate: Long, incomeType: TransactionType, expenseType: TransactionType): Flow<PeriodSummaryDto> =
        transactionDao.getPeriodSummary(startDate, endDate, incomeType, expenseType)
            .catchDbErrors(logger, "getPeriodSummary", PeriodSummaryDto(0.0, 0.0), _onError)

    override fun getMonthTotals(): Flow<List<MonthTotalDto>> =
        transactionDao.getMonthTotals()
            .catchDbErrors(logger, "getMonthTotals", emptyList(), _onError)

    override fun getMonthCategoryTotals(): Flow<List<MonthCategoryDto>> =
        transactionDao.getMonthCategoryTotals()
            .catchDbErrors(logger, "getMonthCategoryTotals", emptyList(), _onError)

    override suspend fun getTransactionCount(): Int = try {
        transactionDao.getCount()
    } catch (e: Exception) {
        logger.log(Level.WARNING, "getTransactionCount failed", e)
        _onError.tryEmit(Unit)
        0
    }

    override suspend fun getLastTransactionDate(): Long? = try {
        transactionDao.getLastTransactionDate()
    } catch (e: Exception) {
        logger.log(Level.WARNING, "getLastTransactionDate failed", e)
        _onError.tryEmit(Unit)
        null
    }

    override suspend fun getAverageMonthlyAmount(category: String, type: TransactionType, startDate: Long, endDate: Long): Double = try {
        transactionDao.getAverageMonthlyAmount(category, type, startDate, endDate)
    } catch (e: Exception) {
        logger.log(Level.WARNING, "getAverageMonthlyAmount failed", e)
        _onError.tryEmit(Unit)
        0.0
    }

    override suspend fun getCategorySumByTypeAndPeriod(category: String, type: TransactionType, startDate: Long, endDate: Long): Double = try {
        transactionDao.getCategorySumByTypeAndPeriod(category, type, startDate, endDate)
    } catch (e: Exception) {
        logger.log(Level.WARNING, "getCategorySumByTypeAndPeriod failed", e)
        _onError.tryEmit(Unit)
        0.0
    }

    override suspend fun addTransaction(transaction: Transaction) {
        try {
            transactionDao.insert(transaction)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "addTransaction failed", e)
            throw e
        }
    }

    override suspend fun updateTransaction(transaction: Transaction) {
        try {
            transactionDao.update(transaction)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "updateTransaction failed", e)
            throw e
        }
    }

    override suspend fun deleteTransaction(transaction: Transaction) {
        try {
            transactionDao.delete(transaction)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "deleteTransaction failed", e)
            throw e
        }
    }

    override suspend fun insertAllOrIgnore(transactions: List<Transaction>): List<Long> {
        return try {
            transactionDao.insertAllOrIgnore(transactions)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "insertAllOrIgnore failed", e)
            emptyList()
        }
    }

    override suspend fun updateTransactionCategory(oldName: String, newName: String) {
        try {
            transactionDao.updateCategoryName(oldName, newName)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "updateTransactionCategory failed", e)
            throw e
        }
    }

    override suspend fun clearTransactionCategory(categoryName: String) {
        try {
            transactionDao.clearCategoryName(categoryName)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "clearTransactionCategory failed", e)
            throw e
        }
    }

    override suspend fun clearAll() {
        try {
            transactionDao.deleteAll()
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "clearAll failed", e)
            throw e
        }
    }

    override suspend fun countByUnique(date: Long, amount: Double, category: String, note: String): Int = try {
        transactionDao.countByUnique(date, amount, category, note)
    } catch (e: Exception) {
        logger.log(Level.WARNING, "countByUnique failed", e)
        _onError.tryEmit(Unit)
        0
    }

    /**
     * Строит MATCH-выражение FTS4 из пользовательского запроса.
     * Экранирует служебные символы, разбивает по пробелам и дефисам, добавляет префикс `*`
     * к каждому слову. Возвращает null, если после очистки не осталось ни одного слова —
     * вызывающий обязан трактовать это как «ничего не найдено», а не как пустой фильтр.
     */
    internal fun buildFtsQuery(normalized: String): String? =
        normalized
            .replace(ftsEscapeRegex, "")
            .split(ftsSplitRegex)
            .filter { it.isNotEmpty() }
            .joinToString(" ") { "$it*" }
            .ifEmpty { null }
}
