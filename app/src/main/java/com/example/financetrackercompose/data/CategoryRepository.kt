package com.example.financetrackercompose.data

import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun getExpenseCategories(): Flow<List<Category>>
    fun getIncomeCategories(): Flow<List<Category>>
    suspend fun addCategory(category: Category)
    suspend fun updateCategory(category: Category)
    suspend fun deleteCategory(category: Category)
    suspend fun getCategoryById(id: Long): Category?
    suspend fun getAllOnce(): List<Category>
    suspend fun clearAll()
}
