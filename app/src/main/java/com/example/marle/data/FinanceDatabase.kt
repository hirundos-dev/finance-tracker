package com.example.marle.data

import androidx.room.Database
import androidx.room.migration.Migration
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Transaction::class,
        Category::class,
        TransactionFts::class,
        Goal::class,
        Bank::class,
        CashbackCategory::class,
        CashbackEntry::class
    ],
    version = 15,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun goalDao(): GoalDao
    abstract fun cashbackDao(): CashbackDao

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

        val MIGRATION_12_13 = object : Migration(12, 13) {            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `banks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `presetKey` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL, " +
                        "`logoKey` TEXT NOT NULL, `isCustom` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_banks_name` ON `banks` (`name`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `cashback_categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `presetKey` TEXT NOT NULL, `isCustom` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_cashback_categories_name` " +
                        "ON `cashback_categories` (`name`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `cashback_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`bankId` INTEGER NOT NULL, `categoryId` INTEGER NOT NULL, `percent` REAL NOT NULL, " +
                        "`year` INTEGER NOT NULL, `month` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`bankId`) REFERENCES `banks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                        "FOREIGN KEY(`categoryId`) REFERENCES `cashback_categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_cashback_entries_bankId_categoryId_year_month` " +
                        "ON `cashback_entries` (`bankId`, `categoryId`, `year`, `month`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cashback_entries_year_month` " +
                        "ON `cashback_entries` (`year`, `month`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cashback_entries_categoryId` " +
                        "ON `cashback_entries` (`categoryId`)"
                )
                cashbackSeedSql().forEach(db::execSQL)
            }
        }

        /**
         * 13 -> 14: набор преднастроенных банков вырос с 10 до 46 — файлов
         * логотипов стало больше. Схема не меняется, поэтому миграция только
         * дописывает строки тем же идемпотентным засевом, что и создание БД
         * (`INSERT OR IGNORE` по уникальному имени). Банки пользователя
         * (`isCustom = 1`) и записи кешбэка не затрагиваются.
         *
         * Осознанно не нормализуем `colorIndex` у существующих строк: это
         * невидимый фолбэк (у всех преднастроек есть логотип), а UPDATE ради
         * него — лишняя работа и лишний риск. Расхождение путей «обновление»
         * (старые цвета) и «свежая установка» (0) на экраны не влияет.
         */
        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                cashbackSeedSql().forEach(db::execSQL)
            }
        }

        /**
         * 14 -> 15: у категории кешбэка появились свои иконка и цвет (backlog 9.25).
         * До этого иконка выводилась в Kotlin из `presetKey`, а цвет — по кругу
         * `id mod 17`. Чтобы вид не поменялся ни у кого:
         *
         * - `iconName` проставляется **только преднастройкам** (по `presetKey`,
         *   через тот же [cashbackPresetIconName], что и засев свежей установки —
         *   иначе пути «обновление» и «переустановка» разошлись бы);
         * - `colorIndex` остаётся [CashbackColorUnset], то есть прежнее правило
         *   по кругу. Вычислять `id mod 17` в SQL не нужно и вредно: правило
         *   должно жить в одном месте.
         *
         * Свои категории получают пустую иконку (UI покажет фолбэк) — ровно то,
         * что они показывали и раньше.
         */
        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE cashback_categories ADD COLUMN iconName TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE cashback_categories ADD COLUMN colorIndex INTEGER NOT NULL DEFAULT $CashbackColorUnset"
                )
                cashbackCategoryPresets.forEach { preset ->
                    val icon = cashbackPresetIconName(preset.presetKey)
                    if (icon.isEmpty()) return@forEach
                    db.execSQL(
                        "UPDATE cashback_categories SET iconName = ? WHERE presetKey = ?",
                        arrayOf(icon, preset.presetKey)
                    )
                }
            }
        }

        /**
         * Все миграции в порядке применения — единственный список, чтобы
         * `AppModule` и тесты не расходились (раньше список жил только в DI,
         * и тест «свежая установка = обновление» не мог открыть боевую БД).
         */
        fun allMigrations(): Array<Migration> = arrayOf(
            MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6,
            MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11,
            MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15
        )

        val seedDefaultCategory = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                db.execSQL("""
                    INSERT OR IGNORE INTO categories(name, keywords, type, isDefault, iconName, colorIndex)
                    VALUES('$DEFAULT_INCOME_CATEGORY', '', 'INCOME', 1, 'TrendingUp', 0)
                """.trimIndent())
            }
        }

        /**
         * Свежая установка: те же преднастройки, что и в миграции 12→13, но схема
         * сразу версии 15, поэтому колонки визуала заполняются прямо при вставке
         * (`withVisuals = true`). Без этого пути «обновился» и «поставил заново»
         * разошлись бы: в миграции иконки проставляет [MIGRATION_14_15], а тут
         * их иначе неоткуда взять.
         */
        val seedCashbackPresets = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                cashbackSeedSql(withVisuals = true).forEach(db::execSQL)
            }
        }

    }
}