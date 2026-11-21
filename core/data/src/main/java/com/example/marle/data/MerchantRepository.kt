package com.example.marle.data

import kotlinx.coroutines.flow.Flow

interface MerchantRepository {
    fun observeAll(): Flow<List<Merchant>>
    suspend fun getAllOnce(): List<Merchant>
    suspend fun getById(id: Long): Merchant?
    suspend fun findByName(name: String): Merchant?
    suspend fun add(merchant: Merchant): Long
    suspend fun addIgnore(merchant: Merchant): Long
    suspend fun update(merchant: Merchant)
    suspend fun delete(merchant: Merchant)
    suspend fun deleteAll()
    suspend fun seedPresets()
}
