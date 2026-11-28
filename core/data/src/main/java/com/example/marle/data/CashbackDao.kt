package com.example.marle.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CashbackDao {
    @Query(
        """
        SELECT 
            e.percent AS percent,
            b.id AS bank_id,
            b.name AS bank_name,
            b.presetKey AS bank_presetKey,
            b.colorIndex AS bank_colorIndex,
            b.logoKey AS bank_logoKey,
            b.isCustom AS bank_isCustom,
            b.imagePath AS bank_imagePath,
            b.iconName AS bank_iconName,
            c.id AS category_id,
            c.name AS category_name,
            c.presetKey AS category_presetKey,
            c.isCustom AS category_isCustom,
            c.iconName AS category_iconName,
            c.colorIndex AS category_colorIndex,
            c.imagePath AS category_imagePath
        FROM cashback_entries e
        INNER JOIN banks b ON b.id = e.bankId
        INNER JOIN cashback_categories c ON c.id = e.categoryId
        WHERE e.year = :year AND e.month = :month
        ORDER BY c.name COLLATE NOCASE ASC, e.percent DESC
    """
    )
    fun observeEntries(year: Int, month: Int): Flow<List<CashbackEntryRow>>

    @Query("SELECT * FROM banks ORDER BY isCustom ASC, name ASC")
    fun observeBanks(): Flow<List<Bank>>

    @Query("SELECT * FROM cashback_categories ORDER BY isCustom ASC, name ASC")
    fun observeCategories(): Flow<List<CashbackCategory>>

    /** Одноразовые чтения для снимка резервной копии — без Flow. */
    @Query("SELECT * FROM banks ORDER BY isCustom DESC, name ASC")
    suspend fun getAllBanksOnce(): List<Bank>

    @Query("SELECT * FROM cashback_categories ORDER BY isCustom DESC, name ASC")
    suspend fun getAllCategoriesOnce(): List<CashbackCategory>

    @Query("SELECT * FROM cashback_entries WHERE year > :year OR (year = :year AND month >= :month)")
    suspend fun getEntriesFrom(year: Int, month: Int): List<CashbackEntry>

    @Query("DELETE FROM cashback_entries WHERE year > :year OR (year = :year AND month >= :month)")
    suspend fun deleteEntriesFrom(year: Int, month: Int)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBank(bank: Bank): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: CashbackCategory): Long

    @Query("SELECT * FROM banks WHERE name = :name LIMIT 1")
    suspend fun findBankByName(name: String): Bank?

    @Query("SELECT * FROM cashback_categories WHERE name = :name LIMIT 1")
    suspend fun findCategoryByName(name: String): CashbackCategory?

    @Query("SELECT * FROM banks WHERE id = :id LIMIT 1")
    suspend fun findBank(id: Long): Bank?

    @Query("SELECT * FROM cashback_categories WHERE id = :id LIMIT 1")
    suspend fun findCategory(id: Long): CashbackCategory?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: CashbackEntry)

    @Query("DELETE FROM cashback_entries WHERE bankId = :bankId AND year = :year AND month = :month")
    suspend fun deleteBankMonth(bankId: Long, year: Int, month: Int)

    @Query("DELETE FROM banks WHERE id = :id")
    suspend fun deleteBank(id: Long)

    @Query("DELETE FROM cashback_categories WHERE id = :id")
    suspend fun deleteCategory(id: Long)

    /**
     * Правка только визуала категории. Не `@Update` целой сущностью: вызов из UI
     * передаёт лишь иконку и цвет, а снимок сущности мог устареть — так `name`
     * и `presetKey` не перезаписываются случайно.
     */
    @Query("UPDATE cashback_categories SET iconName = :iconName, colorIndex = :colorIndex, imagePath = :imagePath WHERE id = :id")
    suspend fun updateCategoryVisuals(id: Long, iconName: String, colorIndex: Int, imagePath: String)

    /** Правка имени вместе с оформлением; `presetKey` остаётся прежним. */
    @Query("UPDATE cashback_categories SET name = :name, isCustom = :isCustom, iconName = :iconName, colorIndex = :colorIndex, imagePath = :imagePath WHERE id = :id")
    suspend fun updateCategory(
        id: Long,
        name: String,
        isCustom: Boolean,
        iconName: String,
        colorIndex: Int,
        imagePath: String
    )

    /** Правка визуала банка: иконка, цвет и фото, без перезаписи имени и логотипа. */
    @Query("UPDATE banks SET iconName = :iconName, colorIndex = :colorIndex, imagePath = :imagePath WHERE id = :id")
    suspend fun updateBankVisuals(id: Long, iconName: String, colorIndex: Int, imagePath: String)

    @Transaction
    suspend fun replaceBankMonth(bankId: Long, year: Int, month: Int, entries: List<CashbackEntry>) {
        deleteBankMonth(bankId, year, month)
        entries.forEach { upsertEntry(it) }
    }
}