package com.example.marle.data

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import com.example.marle.core.common.AndroidLogger
import com.example.marle.core.common.Level
import com.example.marle.core.common.parseMoneyEdit

// Служебные символы FTS4, которые выбрасываются из запроса: кавычки, звёздочка,
// скобки, каретка, фигурные скобки, !, ~, обратный слэш. Двоеточия здесь нет
// намеренно: оно не выбрасывается, а становится разделителем (см. ftsSplitRegex).
// Если его удалять, «встреча 10:30» склеивалось бы в токен «1030», которого в индексе
// нет: токенизатор unicode61 проиндексировал «10» и «30» по отдельности.
private val ftsEscapeRegex = Regex("[\"'*^(){}!~\\\\]")

// Разделители, которые разбивают запрос на токены, а не выбрасываются: пробелы, дефис
// и двоеточие. Токенизатор FTS4 сам делит «well-known» на well + known, а «10:30» —
// на 10 и 30, отбрасывая разделитель; в MATCH должно уйти ровно то же самое
// («well known*», «10 30*»). Просто удалять их нельзя: «wellknown*» не нашёл бы ничего,
// ведущий дефис («-5») FTS4 прочитал бы как унарное «не» и упал бы с malformed MATCH
// expression, а двоеточие — как фильтр по колонке («note:abc»).
private val ftsSplitRegex = Regex("[\\s:\\-]+")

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

    override fun getRecentTransactions(limit: Int): Flow<List<Transaction>> =
        // Вызов DAO обёрнут в flow{}, а не отдан напрямую: DAO бросает исключение сразу
        // при вызове метода, а catchDbErrors ловит только ошибки уже собранного Flow.
        flow {
            emitAll(transactionDao.getRecentTransactions(limit))
        }.catchDbErrors(logger, "getRecentTransactions", emptyList(), _onError)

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
        val amountMinor = parseMoneyEdit(normalized)
        if (amountMinor != null) {
            return Pager(
                config = pagingConfig,
                pagingSourceFactory = {
                    transactionDao.getTransactionsSearchAmountPaged(
                        startDate = startDate,
                        endDate = endDate,
                        type = type,
                        amountMinor = amountMinor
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

    override fun getTransactionsByKeyword(keyword: String): Flow<List<Transaction>> =
        transactionDao.getTransactionsByKeyword(keyword)
            .catchDbErrors(logger, "getTransactionsByKeyword", emptyList(), _onError)

    override suspend fun getTransactionById(id: Long): Transaction? =
        transactionDao.getTransactionById(id)

    override fun getPeriodSummary(startDate: Long, endDate: Long, incomeType: TransactionType, expenseType: TransactionType): Flow<PeriodSummaryDto> =
        transactionDao.getPeriodSummary(startDate, endDate, incomeType, expenseType)
            .catchDbErrors(logger, "getPeriodSummary", PeriodSummaryDto(0L, 0L), _onError)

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
        throw e
    }

    /**
     * `null` здесь означает «операций нет» — это осмысленное значение, на которое
     * вызывающий действует (напоминание «начните учёт»). Поэтому ошибку чтения
     * нельзя выдавать за `null`: раньше сбой БД выглядел как пустая база, воркер
     * показывал неправильное напоминание и сжигал его флаг. Теперь ошибка
     * пробрасывается, а `ReminderWorker` на исключении делает `Result.retry()`.
     */
    override suspend fun getLastTransactionDate(): Long? = try {
        transactionDao.getLastTransactionDate()
    } catch (e: Exception) {
        logger.log(Level.SEVERE, "getLastTransactionDate failed", e)
        _onError.tryEmit(Unit)
        throw e
    }

    override suspend fun getAverageMonthlyAmount(category: String, type: TransactionType, startDate: Long, endDate: Long): Long = try {
        transactionDao.getAverageMonthlyAmount(category, type, startDate, endDate)
    } catch (e: Exception) {
        logger.log(Level.WARNING, "getAverageMonthlyAmount failed", e)
        _onError.tryEmit(Unit)
        throw e
    }

    override suspend fun getCategorySumByTypeAndPeriod(category: String, type: TransactionType, startDate: Long, endDate: Long): Long = try {
        transactionDao.getCategorySumByTypeAndPeriod(category, type, startDate, endDate)
    } catch (e: Exception) {
        logger.log(Level.WARNING, "getCategorySumByTypeAndPeriod failed", e)
        _onError.tryEmit(Unit)
        throw e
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
            // Возврат пустого списка делал сбой БД неотличимым от «все строки —
            // дубликаты»: пользователь видел «пропущено дублей: N» вместо ошибки,
            // а в режиме RESTORE это происходило уже после очистки базы.
            logger.log(Level.SEVERE, "insertAllOrIgnore failed", e)
            throw e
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

    /**
     * Строит MATCH-выражение FTS4 из пользовательского запроса.
     * Экранирует служебные символы, разбивает по пробелам, дефисам и двоеточиям,
     * добавляет префикс `*` к каждому слову. Возвращает null, если после очистки
     * не осталось ни одного слова — вызывающий обязан трактовать это как
     * «ничего не найдено», а не как пустой фильтр.
     */
    internal fun buildFtsQuery(normalized: String): String? =
        normalized
            .replace(ftsEscapeRegex, "")
            .split(ftsSplitRegex)
            .filter { it.isNotEmpty() }
            .joinToString(" ") { "$it*" }
            .ifEmpty { null }
}
