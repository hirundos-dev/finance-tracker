package com.example.financetrackercompose.data

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import java.util.logging.Level
import java.util.logging.Logger

class TransactionRepositoryImpl(
    private val transactionDao: TransactionDao
) : TransactionRepository {
    private val logger = Logger.getLogger(TransactionRepositoryImpl::class.java.name)

    override fun getAllTransactions(): Flow<List<Transaction>> =
        transactionDao.getAllTransactions()
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "getAllTransactions failed", e); emit(emptyList()) }

    override suspend fun getAllTransactionsOnce(): List<Transaction> =
        try {
            transactionDao.getAllTransactionsOnce()
        } catch (e: Exception) {
            logger.log(Level.WARNING, "getAllTransactionsOnce failed", e)
            emptyList()
        }

    override fun getTransactionsByCategory(category: String): Flow<List<Transaction>> =
        transactionDao.getTransactionsByCategory(category)
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "getTransactionsByCategory failed", e); emit(emptyList()) }

    override fun getTransactionsByCategoryAndDate(category: String, startDate: Long, endDate: Long): Flow<List<Transaction>> =
        transactionDao.getTransactionsByCategoryAndDate(category, startDate, endDate)
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "getTransactionsByCategoryAndDate failed", e); emit(emptyList()) }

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
                .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "searchByAmount failed", e); emit(emptyList()) }
        }
        val ftsQuery = normalized
            .replace(Regex("[\"'*^(){}!~\\\\]"), "")
            .split(Regex("\\s+"))
            .joinToString(" ") { "$it*" }
        return transactionDao.searchTransactions(ftsQuery)
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "searchTransactions failed", e); emit(emptyList()) }
    }

    override fun searchByAmount(amount: Double): Flow<List<Transaction>> =
        transactionDao.searchByAmount(amount)
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "searchByAmount failed", e); emit(emptyList()) }

    override suspend fun getTransactionById(id: Long): Transaction? =
        transactionDao.getTransactionById(id)

    override fun getCategoryTotalsWithCountForPeriod(type: TransactionType, startDate: Long, endDate: Long): Flow<List<CategoryTotalWithCount>> =
        transactionDao.getCategoryTotalsWithCountForPeriod(type, startDate, endDate)
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "getCategoryTotalsWithCountForPeriod failed", e); emit(emptyList()) }

    override fun getSumByTypeAndPeriod(type: TransactionType, startDate: Long, endDate: Long): Flow<Double> =
        transactionDao.getSumByTypeAndPeriod(type, startDate, endDate)
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "getSumByTypeAndPeriod failed", e); emit(0.0) }

    override fun getMonthTotals(): Flow<List<MonthTotalDto>> =
        transactionDao.getMonthTotals()
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "getMonthTotals failed", e); emit(emptyList()) }

    override fun getMonthCategoryTotals(): Flow<List<MonthCategoryDto>> =
        transactionDao.getMonthCategoryTotals()
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "getMonthCategoryTotals failed", e); emit(emptyList()) }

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
        0
    }
}
