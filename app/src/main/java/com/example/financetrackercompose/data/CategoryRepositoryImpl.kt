package com.example.financetrackercompose.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import com.example.financetrackercompose.utils.AndroidLogger
import com.example.financetrackercompose.utils.Level

class CategoryRepositoryImpl(
    private val categoryDao: CategoryDao
) : CategoryRepository {

    private val logger = AndroidLogger.getLogger(CategoryRepositoryImpl::class.java.name)

    private val _onError = MutableSharedFlow<Unit>(extraBufferCapacity = 64)
    override val onError: SharedFlow<Unit> = _onError.asSharedFlow()

    override fun getExpenseCategories(): Flow<List<Category>> =
        categoryDao.getByType(TransactionType.EXPENSE)
            .catchDbErrors(logger, "getExpenseCategories", emptyList(), _onError)

    override fun getIncomeCategories(): Flow<List<Category>> =
        categoryDao.getByType(TransactionType.INCOME)
            .catchDbErrors(logger, "getIncomeCategories", emptyList(), _onError)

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
        _onError.tryEmit(Unit)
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
