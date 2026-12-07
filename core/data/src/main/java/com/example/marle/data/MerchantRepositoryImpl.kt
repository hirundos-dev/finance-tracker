package com.example.marle.data

import kotlinx.coroutines.flow.Flow

class MerchantRepositoryImpl(
    private val merchantDao: MerchantDao
) : MerchantRepository {

    override fun observeAll(): Flow<List<Merchant>> = merchantDao.getAll()

    override suspend fun getAllOnce(): List<Merchant> = merchantDao.getAllOnce()

    override suspend fun getById(id: Long): Merchant? = merchantDao.getById(id)

    override suspend fun findByName(name: String): Merchant? = merchantDao.findByName(name)

    override suspend fun add(merchant: Merchant): Long = merchantDao.insert(merchant)

    override suspend fun addIgnore(merchant: Merchant): Long = merchantDao.insertIgnore(merchant)

    override suspend fun update(merchant: Merchant) = merchantDao.update(merchant)

    override suspend fun delete(merchant: Merchant) = merchantDao.delete(merchant)

    override suspend fun deleteAll() = merchantDao.deleteAll()

    override suspend fun seedPresets() {
        merchantPresets.forEachIndexed { index, preset ->
            merchantDao.insertIgnore(
                Merchant(
                    name = preset.name,
                    keywords = preset.keywords,
                    iconName = preset.iconName,
                    colorIndex = preset.colorIndex,
                    presetKey = preset.presetKey,
                    isCustom = false,
                    sortOrder = index
                )
            )
        }
    }
}
