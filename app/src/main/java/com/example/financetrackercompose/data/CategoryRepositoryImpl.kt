package com.example.financetrackercompose.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import java.util.logging.Level
import java.util.logging.Logger

class CategoryRepositoryImpl(
    private val categoryDao: CategoryDao
) : CategoryRepository {

    private val logger = Logger.getLogger(CategoryRepositoryImpl::class.java.name)

    override fun getExpenseCategories(): Flow<List<Category>> =
        categoryDao.getByType(TransactionType.EXPENSE)
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "getExpenseCategories failed", e); emit(emptyList()) }

    override fun getIncomeCategories(): Flow<List<Category>> =
        categoryDao.getByType(TransactionType.INCOME)
            .catch { e -> if (e is CancellationException) throw e; logger.log(Level.WARNING, "getIncomeCategories failed", e); emit(emptyList()) }

    override suspend fun addCategory(category: Category) {
        try {
            categoryDao.insert(category)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "addCategory failed", e)
            throw e
        }
    }

    override suspend fun updateCategory(category: Category) {
        try {
            categoryDao.update(category)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "updateCategory failed", e)
            throw e
        }
    }

    override suspend fun getCategoryById(id: Long): Category? =
        categoryDao.getCategoryById(id)

    override suspend fun deleteCategory(category: Category) {
        try {
            categoryDao.delete(category)
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "deleteCategory failed", e)
            throw e
        }
    }

    override suspend fun getAllOnce(): List<Category> = try {
        categoryDao.getAllOnce()
    } catch (e: Exception) {
        logger.log(Level.WARNING, "getAllOnce failed", e)
        emptyList()
    }

    override suspend fun clearAll() {
        try {
            categoryDao.deleteAll()
        } catch (e: Exception) {
            logger.log(Level.SEVERE, "clearAll failed", e)
            throw e
        }
    }
}
