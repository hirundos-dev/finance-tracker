package com.example.financetrackercompose.data

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    fun getAllTransactions(): Flow<List<Transaction>>
    suspend fun getAllTransactionsOnce(): List<Transaction>
    fun getTransactionsByCategory(category: String): Flow<List<Transaction>>
    fun getTransactionsByCategoryAndDate(category: String, startDate: Long, endDate: Long): Flow<List<Transaction>>
    fun getTransactionsFilteredPaged(startDate: Long, endDate: Long, type: TransactionType?): Flow<PagingData<Transaction>>
    fun searchTransactions(query: String): Flow<List<Transaction>>
    fun searchByAmount(amount: Double): Flow<List<Transaction>>
    suspend fun getTransactionById(id: Long): Transaction?
    fun getCategoryTotalsWithCountForPeriod(type: TransactionType, startDate: Long, endDate: Long): Flow<List<CategoryTotalWithCount>>
    fun getSumByTypeAndPeriod(type: TransactionType, startDate: Long, endDate: Long): Flow<Double>
    fun getMonthTotals(): Flow<List<MonthTotalDto>>
    fun getMonthCategoryTotals(): Flow<List<MonthCategoryDto>>
    suspend fun addTransaction(transaction: Transaction)
    suspend fun updateTransaction(transaction: Transaction)
    suspend fun deleteTransaction(transaction: Transaction)
    suspend fun insertAllOrIgnore(transactions: List<Transaction>): List<Long>
    suspend fun updateTransactionCategory(oldName: String, newName: String)
    suspend fun clearTransactionCategory(categoryName: String)
    suspend fun clearAll()
    suspend fun countByUnique(date: Long, amount: Double, category: String, note: String): Int
}
