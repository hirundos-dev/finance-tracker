package com.example.financetrackercompose.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow

interface CategoryRepository {
    val onError: SharedFlow<Unit>
    fun getExpenseCategories(): Flow<List<Category>>
    fun getIncomeCategories(): Flow<List<Category>>
    suspend fun addCategory(category: Category)
    suspend fun updateCategory(category: Category)
    suspend fun deleteCategory(category: Category)
    suspend fun getCategoryById(id: Long): Category?
    suspend fun getAllOnce(): List<Category>
    suspend fun clearAll()
}
