package com.example.financetrackercompose.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.kotest.matchers.collections.shouldHaveSize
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
        FinanceDatabase::class.java.canonicalName,
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migration_9_to_10_adds_goals_table() {
        helper.createDatabase(TEST_DB, 9).apply {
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
            execSQL("INSERT INTO `transactions` (`amount`, `category`, `type`, `date`, `note`) VALUES (100.0, 'Еда', 'EXPENSE', 1000, 'тест')")
            execSQL("INSERT INTO `categories` (`name`, `type`, `keywords`, `isDefault`, `iconName`, `colorIndex`) VALUES ('Доход', 'INCOME', '', 1, '', 0)")
            close()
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
    fun migration_1_to_10_full_chain() {
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL("CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` REAL NOT NULL, `category` TEXT NOT NULL, `type` TEXT NOT NULL, `date` INTEGER NOT NULL, `note` TEXT NOT NULL)")
            execSQL("INSERT INTO `transactions` (`amount`, `category`, `type`, `date`, `note`) VALUES (100.0, 'Еда', 'EXPENSE', 1000, 'обед')")
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB, 10, true,
            FinanceDatabase.MIGRATION_1_2,
            FinanceDatabase.MIGRATION_2_3,
            FinanceDatabase.MIGRATION_3_4,
            FinanceDatabase.MIGRATION_4_5,
            FinanceDatabase.MIGRATION_5_6,
            FinanceDatabase.MIGRATION_6_7,
            FinanceDatabase.MIGRATION_7_8,
            FinanceDatabase.MIGRATION_8_9,
            FinanceDatabase.MIGRATION_9_10
        )

        val catCursor = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='categories'")
        catCursor.moveToFirst() shouldBe true
        catCursor.close()

        val txCursor = db.query("SELECT COUNT(*) FROM transactions")
        txCursor.moveToFirst()
        txCursor.getLong(0) shouldBe 1
        txCursor.close()

        db.close()
    }

    @Test
    fun migration_8_to_9_deduplicates() {
        helper.createDatabase(TEST_DB, 8).apply {
            execSQL("CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` REAL NOT NULL, `category` TEXT NOT NULL, `type` TEXT NOT NULL, `date` INTEGER NOT NULL, `note` TEXT NOT NULL)")
            execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_date` ON `transactions` (`date`)")
            execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type` ON `transactions` (`type`)")
            execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_category` ON `transactions` (`category`)")
            execSQL("CREATE TABLE IF NOT EXISTS `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `keywords` TEXT NOT NULL, `type` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, `iconName` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL)")
            execSQL("INSERT INTO `transactions` (`amount`, `category`, `type`, `date`, `note`) VALUES (100.0, 'Еда', 'EXPENSE', 1000, 'обед')")
            execSQL("INSERT INTO `transactions` (`amount`, `category`, `type`, `date`, `note`) VALUES (100.0, 'Еда', 'EXPENSE', 1000, 'обед')")
            execSQL("INSERT INTO `transactions` (`amount`, `category`, `type`, `date`, `note`) VALUES (200.0, 'Транспорт', 'EXPENSE', 2000, '')")
            execSQL("INSERT INTO `transactions` (`amount`, `category`, `type`, `date`, `note`) VALUES (100.0, 'Еда', 'EXPENSE', 1000, 'ужин')")
            close()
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
