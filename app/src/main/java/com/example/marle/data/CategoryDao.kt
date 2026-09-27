package com.example.marle.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Insert
    suspend fun insert(category: Category)

    @Update
    suspend fun update(category: Category)

    @Delete
    suspend fun delete(category: Category)

    @Query("SELECT * FROM categories WHERE type = :type ORDER BY name")
    fun getByType(type: TransactionType): Flow<List<Category>>

    @Query("SELECT * FROM categories ORDER BY name")
    fun getAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getCategoryById(id: Long): Category?

    @Query("DELETE FROM categories")
    suspend fun deleteAll()

    // ORDER BY name — как у getAll() и getByType(): без него порядок выдачи не
    // определён, и экспорт бэкапа получается в произвольном порядке.
    @Query("SELECT * FROM categories ORDER BY name")
    suspend fun getAllOnce(): List<Category>
}