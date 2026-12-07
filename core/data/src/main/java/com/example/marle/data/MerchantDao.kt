package com.example.marle.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MerchantDao {
    @Insert
    suspend fun insert(merchant: Merchant): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(merchant: Merchant): Long

    @Update
    suspend fun update(merchant: Merchant)

    @Delete
    suspend fun delete(merchant: Merchant)

    @Query("SELECT * FROM merchants ORDER BY sortOrder, name")
    fun getAll(): Flow<List<Merchant>>

    @Query("SELECT * FROM merchants ORDER BY sortOrder, name")
    suspend fun getAllOnce(): List<Merchant>

    @Query("SELECT * FROM merchants WHERE id = :id")
    suspend fun getById(id: Long): Merchant?

    @Query("SELECT * FROM merchants WHERE name = :name")
    suspend fun findByName(name: String): Merchant?

    @Query("DELETE FROM merchants")
    suspend fun deleteAll()
}
