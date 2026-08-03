package com.example.financetrackercompose.data

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flowOf
import java.util.logging.Level
import java.util.logging.Logger

class TransactionRepositoryImpl(
    private val transactionDao: TransactionDao
) : TransactionRepository {
    private val logger = Logger.getLogger(TransactionRepositoryImpl::class.java.name)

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
        config = PagingConfig(
            pageSize = 30,
            prefetchDistance = 10,
            enablePlaceholders = false
        ),
        pagingSourceFactory = {
            transactionDao.getTransactionsFilteredPaged(
                startDate = startDate,
                endDate = endDate,
                type = type
            )
        }
    ).flow

    override fun searchTransactions(query: String): Flow<List<Transaction>> {
        val normalized = query.trim()
        if (normalized.isBlank()) return flowOf(emptyList())
        val numeric = normalized.toDoubleOrNull()
        if (numeric != null) {
            return transactionDao.searchByAmount(numeric)
                .catchDbErrors(logger, "searchByAmount", emptyList(), _onError)
        }
        val ftsQuery = normalized
            .replace(Regex("[\"'*^(){}!~\\\\]"), "")
            .split(Regex("\\s+"))
            .joinToString(" ") { "$it*" }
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

    override fun getCategoryTotalsWithCountForPeriod(type: TransactionType, startDate: Long, endDate: Long): Flow<List<CategoryTotalWithCount>> =
        transactionDao.getCategoryTotalsWithCountForPeriod(type, startDate, endDate)
            .catchDbErrors(logger, "getCategoryTotalsWithCountForPeriod", emptyList(), _onError)

    override fun getSumByTypeAndPeriod(type: TransactionType, startDate: Long, endDate: Long): Flow<Double> =
        transactionDao.getSumByTypeAndPeriod(type, startDate, endDate)
            .catchDbErrors(logger, "getSumByTypeAndPeriod", 0.0, _onError)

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
}
