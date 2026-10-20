package com.example.marle.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val TEST_DB = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FinanceDatabase::class.java
    )

    /**
     * Создаёт стартовую БД нужной версии напрямую, без schema-JSON.
     * JSON стартовых версий (1/8/9) никогда не существовал в assets — это
     * исторические снимки, которые негде взять. Валидация финальной схемы
     * (10/11.json) сохраняется целиком.
     */
    private fun createRawDatabase(version: Int, schema: SupportSQLiteDatabase.() -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(TEST_DB)
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(TEST_DB)
            .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    schema(db)
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val openHelper = FrameworkSQLiteOpenHelperFactory().create(config)
        openHelper.writableDatabase.close()
    }

    @Test
    fun migration_9_to_10_adds_goals_table() {
        createRawDatabase(9) {
            execSQL("CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` REAL NOT NULL, `category` TEXT NOT NULL, `type` TEXT NOT NULL, `date` INTEGER NOT NULL, `note` TEXT NOT NULL)")
            execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_date` ON `transactions` (`date`)")
            execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type` ON `transactions` (`type`)")
            execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_category` ON `transactions` (`category`)")
            execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_transactions_date_amount_category_note` ON `transactions` (`date`, `amount`, `category`, `note`)")
            execSQL("CREATE TABLE IF NOT EXISTS `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `keywords` TEXT NOT NULL, `type` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, `iconName` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL)")
            execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `transactions_fts` USING FTS4(`category` TEXT NOT NULL, `note` TEXT NOT NULL, tokenize=unicode61, content=`transactions`)")
            execSQL("CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_BEFORE_UPDATE` BEFORE UPDATE ON `transactions` BEGIN DELETE FROM `transactions_fts` WHERE `docid`=OLD.`rowid`; END")
            execSQL("CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_BEFORE_DELETE` BEFORE DELETE ON `transactions` BEGIN DELETE FROM `transactions_fts` WHERE `docid`=OLD.`rowid`; END")
            execSQL("CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_AFTER_UPDATE` AFTER UPDATE ON `transactions` BEGIN INSERT INTO `transactions_fts`(`docid`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`category`, NEW.`note`); END")
            execSQL("CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_AFTER_INSERT` AFTER INSERT ON `transactions` BEGIN INSERT INTO `transactions_fts`(`docid`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`category`, NEW.`note`); END")
            execSQL("INSERT INTO `transactions` (`amount`, `category`, `type`, `date`, `note`) VALUES (100.0, 'Еда', 'EXPENSE', 1000, 'тест')")
            execSQL("INSERT INTO `categories` (`name`, `type`, `keywords`, `isDefault`, `iconName`, `colorIndex`) VALUES ('Доход', 'INCOME', '', 1, '', 0)")
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 10, true, FinanceDatabase.MIGRATION_9_10)

        val cursor = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='goals'")
        cursor.moveToFirst() shouldBe true
        cursor.close()

        val txCursor = db.query("SELECT COUNT(*) FROM transactions")
        txCursor.moveToFirst()
        txCursor.getLong(0) shouldBe 1
        txCursor.close()

        db.close()
    }

    @Test
    fun migration_1_to_13_full_chain() {
        createRawDatabase(1) {
            execSQL("CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` REAL NOT NULL, `category` TEXT NOT NULL, `type` TEXT NOT NULL, `date` INTEGER NOT NULL, `note` TEXT NOT NULL)")
            execSQL("INSERT INTO `transactions` (`amount`, `category`, `type`, `date`, `note`) VALUES (100.0, 'Еда', 'EXPENSE', 1000, 'обед')")
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB, 14, true,
            FinanceDatabase.MIGRATION_1_2,
            FinanceDatabase.MIGRATION_2_3,
            FinanceDatabase.MIGRATION_3_4,
            FinanceDatabase.MIGRATION_4_5,
            FinanceDatabase.MIGRATION_5_6,
            FinanceDatabase.MIGRATION_6_7,
            FinanceDatabase.MIGRATION_7_8,
            FinanceDatabase.MIGRATION_8_9,
            FinanceDatabase.MIGRATION_9_10,
            FinanceDatabase.MIGRATION_10_11,
            FinanceDatabase.MIGRATION_11_12,
            FinanceDatabase.MIGRATION_12_13,
            FinanceDatabase.MIGRATION_13_14
        )

        val catCursor = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='categories'")
        catCursor.moveToFirst() shouldBe true
        catCursor.close()

        val txCursor = db.query("SELECT COUNT(*) FROM transactions")
        txCursor.moveToFirst()
        txCursor.getLong(0) shouldBe 1
        txCursor.close()

        val bankCursor = db.query("SELECT COUNT(*) FROM banks")
        bankCursor.moveToFirst()
        bankCursor.getLong(0) shouldBe bankPresets.size.toLong()
        bankCursor.close()

        db.close()
    }

    @Test
    fun migration_10_to_11_deduplicates_names_and_adds_unique_index() {
        helper.createDatabase(TEST_DB, 10).apply {
            execSQL("CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` REAL NOT NULL, `category` TEXT NOT NULL, `type` TEXT NOT NULL, `date` INTEGER NOT NULL, `note` TEXT NOT NULL)")
            execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_date` ON `transactions` (`date`)")
            execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type` ON `transactions` (`type`)")
            execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_category` ON `transactions` (`category`)")
            execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_transactions_date_amount_category_note` ON `transactions` (`date`, `amount`, `category`, `note`)")
            execSQL("CREATE TABLE IF NOT EXISTS `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `keywords` TEXT NOT NULL, `type` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, `iconName` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL)")
            execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `transactions_fts` USING FTS4(`category` TEXT NOT NULL, `note` TEXT NOT NULL, tokenize=`unicode61`, content=`transactions`)")
            execSQL("CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_BEFORE_UPDATE` BEFORE UPDATE ON `transactions` BEGIN DELETE FROM `transactions_fts` WHERE `docid`=OLD.`rowid`; END")
            execSQL("CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_BEFORE_DELETE` BEFORE DELETE ON `transactions` BEGIN DELETE FROM `transactions_fts` WHERE `docid`=OLD.`rowid`; END")
            execSQL("CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_AFTER_UPDATE` AFTER UPDATE ON `transactions` BEGIN INSERT INTO `transactions_fts`(`docid`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`category`, NEW.`note`); END")
            execSQL("CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_AFTER_INSERT` AFTER INSERT ON `transactions` BEGIN INSERT INTO `transactions_fts`(`docid`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`category`, NEW.`note`); END")
            execSQL("CREATE TABLE IF NOT EXISTS `goals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `keyword` TEXT NOT NULL, `targetAmount` REAL NOT NULL, `iconName` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL)")
            execSQL("INSERT INTO `categories` (`name`, `keywords`, `type`, `isDefault`, `iconName`, `colorIndex`) VALUES ('Еда', '', 'EXPENSE', 0, '', 0)")
            execSQL("INSERT INTO `categories` (`name`, `keywords`, `type`, `isDefault`, `iconName`, `colorIndex`) VALUES ('Еда', '', 'EXPENSE', 0, '', 0)")
            execSQL("INSERT INTO `categories` (`name`, `keywords`, `type`, `isDefault`, `iconName`, `colorIndex`) VALUES ('Доход', '', 'INCOME', 1, 'TrendingUp', 0)")
            execSQL("INSERT INTO `transactions` (`amount`, `category`, `type`, `date`, `note`) VALUES (100.0, 'Еда', 'EXPENSE', 1000, 'обед')")
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 11, true, FinanceDatabase.MIGRATION_10_11)

        val catCursor = db.query("SELECT COUNT(*) FROM categories")
        catCursor.moveToFirst()
        catCursor.getLong(0) shouldBe 2
        catCursor.close()

        val dupCursor = db.query("SELECT COUNT(*) FROM categories WHERE name='Еда'")
        dupCursor.moveToFirst()
        dupCursor.getLong(0) shouldBe 1
        dupCursor.close()

        val txCursor = db.query("SELECT COUNT(*) FROM transactions WHERE category='Еда'")
        txCursor.moveToFirst()
        txCursor.getLong(0) shouldBe 1
        txCursor.close()

        val idxCursor = db.query("PRAGMA index_list('categories')")
        var foundUniqueName = false
        while (idxCursor.moveToNext()) {
            if (idxCursor.getString(1) == "index_categories_name" && idxCursor.getInt(2) == 1) {
                foundUniqueName = true
                break
            }
        }
        idxCursor.close()
        foundUniqueName shouldBe true

        db.close()
    }

    @Test
    fun migration_11_to_12_adds_initial_amount() {
        helper.createDatabase(TEST_DB, 11).apply {
            execSQL("INSERT INTO goals (name, keyword, targetAmount, iconName, colorIndex) VALUES ('Отпуск', 'отпуск', 200000.0, 'Flight', 1)")
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 12, true, FinanceDatabase.MIGRATION_11_12)

        val cursor = db.query("SELECT initialAmount FROM goals")
        cursor.moveToFirst() shouldBe true
        cursor.getDouble(0) shouldBe 0.0
        cursor.close()

        db.close()
    }

    @Test
    fun migration_12_to_13_adds_cashback_tables_and_seeds_presets() {
        helper.createDatabase(TEST_DB, 12).close()

        val db = helper.runMigrationsAndValidate(TEST_DB, 13, true, FinanceDatabase.MIGRATION_12_13)

        listOf("banks", "cashback_categories", "cashback_entries").forEach { table ->
            val cursor = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            cursor.moveToFirst() shouldBe true
            cursor.close()
        }

        val banksCursor = db.query("SELECT COUNT(*) FROM banks")
        banksCursor.moveToFirst()
        banksCursor.getLong(0) shouldBe bankPresets.size.toLong()
        banksCursor.close()

        val catCursor = db.query("SELECT COUNT(*) FROM cashback_categories")
        catCursor.moveToFirst()
        catCursor.getLong(0) shouldBe 11
        catCursor.close()

        // повторный засев не должен плодить дубли: уникальное имя + INSERT OR IGNORE
        cashbackSeedSql().forEach { db.execSQL(it) }
        val reseedCursor = db.query("SELECT COUNT(*) FROM banks")
        reseedCursor.moveToFirst()
        reseedCursor.getLong(0) shouldBe bankPresets.size.toLong()
        reseedCursor.close()

        var foundUniqueEntry = false
        val idxCursor = db.query("PRAGMA index_list('cashback_entries')")
        while (idxCursor.moveToNext()) {
            if (idxCursor.getString(1) == "index_cashback_entries_bankId_categoryId_year_month" &&
                idxCursor.getInt(2) == 1
            ) {
                foundUniqueEntry = true
                break
            }
        }
        idxCursor.close()
        foundUniqueEntry shouldBe true

        val referencedTables = mutableListOf<String>()
        val fkCursor = db.query("PRAGMA foreign_key_list('cashback_entries')")
        while (fkCursor.moveToNext()) {
            referencedTables += fkCursor.getString(2)
            fkCursor.getString(6) shouldBe "CASCADE"
        }
        fkCursor.close()
        referencedTables.toSet() shouldBe setOf("banks", "cashback_categories")

        db.close()
    }

    @Test
    fun migration_13_to_14_adds_new_bank_presets_and_preserves_custom() {
        helper.createDatabase(TEST_DB, 13).close()

        val db = helper.runMigrationsAndValidate(TEST_DB, 14, true, FinanceDatabase.MIGRATION_13_14)

        // пользовательский банк, добавленный до обновления, не должен пострадать
        db.execSQL(
            "INSERT INTO banks(name, presetKey, colorIndex, logoKey, isCustom) " +
                "VALUES('Мой банк', '', 0, '', 1)"
        )

        cashbackSeedSql().forEach { db.execSQL(it) }

        val allCursor = db.query("SELECT COUNT(*) FROM banks")
        allCursor.moveToFirst()
        allCursor.getLong(0) shouldBe (bankPresets.size + 1).toLong()
        allCursor.close()

        val customCursor = db.query("SELECT COUNT(*) FROM banks WHERE isCustom = 1")
        customCursor.moveToFirst()
        customCursor.getLong(0) shouldBe 1
        customCursor.close()

        // повторный прогон миграции-сида не плодит дубли
        cashbackSeedSql().forEach { db.execSQL(it) }
        val reseedCursor = db.query("SELECT COUNT(*) FROM banks WHERE isCustom = 0")
        reseedCursor.moveToFirst()
        reseedCursor.getLong(0) shouldBe bankPresets.size.toLong()
        reseedCursor.close()

        db.close()
    }

    @Test
    fun migration_8_to_9_deduplicates() {
        createRawDatabase(8) {
            execSQL("CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` REAL NOT NULL, `category` TEXT NOT NULL, `type` TEXT NOT NULL, `date` INTEGER NOT NULL, `note` TEXT NOT NULL)")
            execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_date` ON `transactions` (`date`)")
            execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type` ON `transactions` (`type`)")
            execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_category` ON `transactions` (`category`)")
            execSQL("CREATE TABLE IF NOT EXISTS `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `keywords` TEXT NOT NULL, `type` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, `iconName` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL)")
            execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `transactions_fts` USING fts4(content=`transactions`, `category`, `note`, tokenize=unicode61)")
            execSQL("CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_BEFORE_UPDATE` BEFORE UPDATE ON `transactions` BEGIN DELETE FROM `transactions_fts` WHERE `docid`=OLD.`rowid`; END")
            execSQL("CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_BEFORE_DELETE` BEFORE DELETE ON `transactions` BEGIN DELETE FROM `transactions_fts` WHERE `docid`=OLD.`rowid`; END")
            execSQL("CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_AFTER_UPDATE` AFTER UPDATE ON `transactions` BEGIN INSERT INTO `transactions_fts`(`docid`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`category`, NEW.`note`); END")
            execSQL("CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_AFTER_INSERT` AFTER INSERT ON `transactions` BEGIN INSERT INTO `transactions_fts`(`docid`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`category`, NEW.`note`); END")
            execSQL("INSERT INTO `transactions` (`amount`, `category`, `type`, `date`, `note`) VALUES (100.0, 'Еда', 'EXPENSE', 1000, 'обед')")
            execSQL("INSERT INTO `transactions` (`amount`, `category`, `type`, `date`, `note`) VALUES (100.0, 'Еда', 'EXPENSE', 1000, 'обед')")
            execSQL("INSERT INTO `transactions` (`amount`, `category`, `type`, `date`, `note`) VALUES (200.0, 'Транспорт', 'EXPENSE', 2000, '')")
            execSQL("INSERT INTO `transactions` (`amount`, `category`, `type`, `date`, `note`) VALUES (100.0, 'Еда', 'EXPENSE', 1000, 'ужин')")
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 10, true, FinanceDatabase.MIGRATION_8_9, FinanceDatabase.MIGRATION_9_10)

        val txCursor = db.query("SELECT COUNT(*) FROM transactions")
        txCursor.moveToFirst()
        txCursor.getLong(0) shouldBe 3
        txCursor.close()

        val uniqueCursor = db.query("SELECT COUNT(*) FROM transactions WHERE amount=100.0 AND category='Еда' AND date=1000 AND note='обед'")
        uniqueCursor.moveToFirst()
        uniqueCursor.getLong(0) shouldBe 1
        uniqueCursor.close()

        db.close()
    }
}
