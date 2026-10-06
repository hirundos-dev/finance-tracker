package com.example.marle.data

import androidx.room.Database
import androidx.room.migration.Migration
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Transaction::class, Category::class, TransactionFts::class, Goal::class],
    version = 12,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun goalDao(): GoalDao

    companion object {
        const val DEFAULT_INCOME_CATEGORY = "Доход"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS categories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        keywords TEXT NOT NULL DEFAULT '',
                        type TEXT NOT NULL,
                        isDefault INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_transactions_date ON transactions(date)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_transactions_type ON transactions(type)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_transactions_category ON transactions(category)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // колонка уже создана в MIGRATION_1_2, поэтому при переходе с версии 1
                // безусловный ALTER упал бы на дубликате колонки; добавляем только если её нет
                val cursor = db.query("PRAGMA table_info('categories')")
                val hasKeywords = cursor.use { c ->
                    val nameIndex = c.getColumnIndex("name")
                    var found = false
                    while (c.moveToNext()) {
                        if (c.getString(nameIndex) == "keywords") {
                            found = true
                            break
                        }
                    }
                    found
                }
                if (!hasKeywords) {
                    db.execSQL(
                        "ALTER TABLE categories ADD COLUMN keywords TEXT NOT NULL DEFAULT ''"
                    )
                }
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Пустая миграция для исправления перехода 1-4
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN iconName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE categories ADD COLUMN colorIndex INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE VIRTUAL TABLE IF NOT EXISTS `transactions_fts` USING fts4(
                        content=`transactions`,
                        `category`,
                        `note`,
                        tokenize=unicode61
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_BEFORE_UPDATE` BEFORE UPDATE ON `transactions` BEGIN
                        DELETE FROM `transactions_fts` WHERE `docid`=OLD.`rowid`;
                    END
                """.trimIndent())
                db.execSQL("""
                    CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_BEFORE_DELETE` BEFORE DELETE ON `transactions` BEGIN
                        DELETE FROM `transactions_fts` WHERE `docid`=OLD.`rowid`;
                    END
                """.trimIndent())
                db.execSQL("""
                    CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_AFTER_UPDATE` AFTER UPDATE ON `transactions` BEGIN
                        INSERT INTO `transactions_fts`(`docid`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`category`, NEW.`note`);
                    END
                """.trimIndent())
                db.execSQL("""
                    CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_transactions_fts_AFTER_INSERT` AFTER INSERT ON `transactions` BEGIN
                        INSERT INTO `transactions_fts`(`docid`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`category`, NEW.`note`);
                    END
                """.trimIndent())
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    INSERT OR IGNORE INTO categories(name, keywords, type, isDefault, iconName, colorIndex)
                    VALUES('$DEFAULT_INCOME_CATEGORY', '', 'INCOME', 1, 'TrendingUp', 0)
                """.trimIndent())
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS goals (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        keyword TEXT NOT NULL,
                        targetAmount REAL NOT NULL,
                        iconName TEXT NOT NULL DEFAULT '',
                        colorIndex INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // дедупликация имён: сохраняем первую (MIN id) категорию на имя,
                // транзакции ссылаются на имя (TEXT) — они остаются валидными
                db.execSQL("""
                    DELETE FROM categories WHERE id NOT IN (
                        SELECT MIN(id) FROM categories GROUP BY name
                    )
                """.trimIndent())
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_name` ON `categories` (`name`)"
                )
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE goals ADD COLUMN initialAmount REAL NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    DELETE FROM transactions WHERE rowid NOT IN (
                        SELECT MIN(rowid) FROM transactions GROUP BY date, amount, category, note
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE UNIQUE INDEX IF NOT EXISTS index_transactions_unique ON transactions(date, amount, category, note)
                """.trimIndent())
            }
        }

        val seedDefaultCategory = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                db.execSQL("""
                    INSERT OR IGNORE INTO categories(name, keywords, type, isDefault, iconName, colorIndex)
                    VALUES('$DEFAULT_INCOME_CATEGORY', '', 'INCOME', 1, 'TrendingUp', 0)
                """.trimIndent())
            }
        }

    }
}