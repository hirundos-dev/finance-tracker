package com.example.financetrackercompose.data

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow

interface TransactionRepository {
    val onError: SharedFlow<Unit>
    fun getAllTransactions(): Flow<List<Transaction>>
    suspend fun getAllTransactionsOnce(): List<Transaction>
    fun getTransactionsByCategory(category: String): Flow<List<Transaction>>
    fun getTransactionsByCategoryAndDate(category: String, startDate: Long, endDate: Long): Flow<List<Transaction>>
    fun getTransactionsFilteredPaged(startDate: Long, endDate: Long, type: TransactionType?): Flow<PagingData<Transaction>>
    fun searchTransactions(query: String): Flow<List<Transaction>>
    fun searchByAmount(amount: Double): Flow<List<Transaction>>
    fun getTransactionsByKeyword(keyword: String): Flow<List<Transaction>>
    suspend fun getTransactionById(id: Long): Transaction?
    fun getCategoryTotalsWithCountForPeriod(type: TransactionType, startDate: Long, endDate: Long): Flow<List<CategoryTotalWithCount>>
    fun getSumByTypeAndPeriod(type: TransactionType, startDate: Long, endDate: Long): Flow<Double>
    fun getPeriodSummary(startDate: Long, endDate: Long, incomeType: TransactionType, expenseType: TransactionType): Flow<PeriodSummaryDto>
    fun getMonthTotals(): Flow<List<MonthTotalDto>>
    fun getMonthCategoryTotals(): Flow<List<MonthCategoryDto>>
    suspend fun addTransaction(transaction: Transaction)
    suspend fun updateTransaction(transaction: Transaction)
    suspend fun deleteTransaction(transaction: Transaction)
    suspend fun insertAllOrIgnore(transactions: List<Transaction>): List<Long>
    suspend fun updateTransactionCategory(oldName: String, newName: String)
    suspend fun clearTransactionCategory(categoryName: String)
    suspend fun getTransactionCount(): Int
    suspend fun getAverageMonthlyAmount(category: String, type: TransactionType, startDate: Long, endDate: Long): Double
    suspend fun getCategorySumByTypeAndPeriod(category: String, type: TransactionType, startDate: Long, endDate: Long): Double
    suspend fun clearAll()
    suspend fun countByUnique(date: Long, amount: Double, category: String, note: String): Int
}
