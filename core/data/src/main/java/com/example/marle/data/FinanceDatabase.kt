package com.example.marle.data

import androidx.room.Database
import androidx.room.migration.Migration
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.marle.core.common.toMinorUnits

@Database(
    entities = [
        Transaction::class,
        Category::class,
        TransactionFts::class,
        Goal::class,
        Bank::class,
        CashbackCategory::class,
        CashbackEntry::class,
        Merchant::class,
        Task::class,
        Car::class,
        CarRecord::class,
        CarRecordWork::class
    ],
    version = 30,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun goalDao(): GoalDao
    abstract fun cashbackDao(): CashbackDao
    abstract fun merchantDao(): MerchantDao
    abstract fun taskDao(): TaskDao
    abstract fun carDao(): CarDao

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
         * 15 -> 16: деньги переехали с `Double` (рубли) на `Long` (копейки),
         * backlog 12.8. `ALTER TABLE ... RENAME COLUMN`/`DROP COLUMN` на minSdk 26
         * недоступны, поэтому `transactions` и `goals` пересоздаются целиком.
         *
         * Конвертация идёт в Kotlin через `BigDecimal` по **десятичному**
         * представлению с округлением HALF_UP — тем же правилом, что и
         * `Money.toMinorUnits()`. SQL-выражение `ROUND(amount * 100)` дало бы
         * 267 копеек для 2.675 (двоичный дрейф), а приложение везде показывает
         * и считает 268; расхождение миграции с остальным кодом недопустимо.
         *
         * После округления две записи могут стать неразличимыми по уникальному
         * ключу `(date, amountMinor, category, note)` — например 10.001 и 10.002.
         * Оставляем самую раннюю (`MIN(rowid)`), как в [MIGRATION_8_9]: иначе
         * уникальный индекс не создастся.
         *
         * FTS (`content=transactions`) и её 4 триггера пересоздаются и
         * пересобираются (`'rebuild'`), потому что старый индекс указывал бы на
         * удалённые rowid.
         */
        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf(
                    "room_fts_content_sync_transactions_fts_BEFORE_UPDATE",
                    "room_fts_content_sync_transactions_fts_BEFORE_DELETE",
                    "room_fts_content_sync_transactions_fts_AFTER_UPDATE",
                    "room_fts_content_sync_transactions_fts_AFTER_INSERT"
                ).forEach { db.execSQL("DROP TRIGGER IF EXISTS `$it`") }
                db.execSQL("DROP TABLE IF EXISTS `transactions_fts`")

                val transactions = mutableListOf<Array<Any>>()
                db.query("SELECT id, amount, category, type, date, note FROM transactions").use { c ->
                    while (c.moveToNext()) {
                        transactions += arrayOf(
                            c.getLong(0),
                            c.getDouble(1).toMinorUnits(),
                            c.getString(2),
                            c.getString(3),
                            c.getLong(4),
                            c.getString(5)
                        )
                    }
                }
                db.execSQL("""
                    CREATE TABLE `transactions_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `amountMinor` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `date` INTEGER NOT NULL,
                        `note` TEXT NOT NULL
                    )
                """.trimIndent())
                transactions.forEach { row ->
                    db.execSQL(
                        "INSERT INTO `transactions_new` (`id`, `amountMinor`, `category`, `type`, `date`, `note`) " +
                            "VALUES (?, ?, ?, ?, ?, ?)",
                        row
                    )
                }
                db.execSQL("""
                    DELETE FROM `transactions_new` WHERE rowid NOT IN (
                        SELECT MIN(rowid) FROM `transactions_new`
                        GROUP BY `date`, `amountMinor`, `category`, `note`
                    )
                """.trimIndent())
                db.execSQL("DROP TABLE `transactions`")
                db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")

                db.execSQL("CREATE INDEX `index_transactions_date` ON `transactions` (`date`)")
                db.execSQL("CREATE INDEX `index_transactions_type` ON `transactions` (`type`)")
                db.execSQL("CREATE INDEX `index_transactions_category` ON `transactions` (`category`)")
                db.execSQL(
                    "CREATE UNIQUE INDEX `index_transactions_date_amountMinor_category_note` " +
                        "ON `transactions` (`date`, `amountMinor`, `category`, `note`)"
                )

                db.execSQL("""
                    CREATE VIRTUAL TABLE `transactions_fts` USING fts4(
                        content=`transactions`, `category`, `note`, tokenize=unicode61
                    )
                """.trimIndent())
                db.execSQL("CREATE TRIGGER `room_fts_content_sync_transactions_fts_BEFORE_UPDATE` BEFORE UPDATE ON `transactions` BEGIN DELETE FROM `transactions_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER `room_fts_content_sync_transactions_fts_BEFORE_DELETE` BEFORE DELETE ON `transactions` BEGIN DELETE FROM `transactions_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER `room_fts_content_sync_transactions_fts_AFTER_UPDATE` AFTER UPDATE ON `transactions` BEGIN INSERT INTO `transactions_fts`(`docid`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`category`, NEW.`note`); END")
                db.execSQL("CREATE TRIGGER `room_fts_content_sync_transactions_fts_AFTER_INSERT` AFTER INSERT ON `transactions` BEGIN INSERT INTO `transactions_fts`(`docid`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`category`, NEW.`note`); END")
                db.execSQL("INSERT INTO `transactions_fts`(`transactions_fts`) VALUES('rebuild')")

                val goals = mutableListOf<Array<Any>>()
                db.query(
                    "SELECT id, name, keyword, targetAmount, initialAmount, iconName, colorIndex FROM goals"
                ).use { c ->
                    while (c.moveToNext()) {
                        goals += arrayOf(
                            c.getLong(0),
                            c.getString(1),
                            c.getString(2),
                            c.getDouble(3).toMinorUnits(),
                            c.getDouble(4).toMinorUnits(),
                            c.getString(5),
                            c.getInt(6)
                        )
                    }
                }
                db.execSQL("""
                    CREATE TABLE `goals_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `keyword` TEXT NOT NULL,
                        `targetAmountMinor` INTEGER NOT NULL,
                        `initialAmountMinor` INTEGER NOT NULL,
                        `iconName` TEXT NOT NULL,
                        `colorIndex` INTEGER NOT NULL
                    )
                """.trimIndent())
                goals.forEach { row ->
                    db.execSQL(
                        "INSERT INTO `goals_new` (`id`, `name`, `keyword`, `targetAmountMinor`, " +
                            "`initialAmountMinor`, `iconName`, `colorIndex`) VALUES (?, ?, ?, ?, ?, ?, ?)",
                        row
                    )
                }
                db.execSQL("DROP TABLE `goals`")
                db.execSQL("ALTER TABLE `goals_new` RENAME TO `goals`")
            }
        }

        /**
         * 16 -> 17: у сущностей с оформлением появилось необязательное фото
         * (`imagePath`, backlog 9.11). Колонка добавляется сразу во все три
         * таблицы, чтобы подключение кешбэка и банков не потребовало ещё двух
         * миграций: пустая строка = фото нет, файл хранится в `filesDir/visuals`.
         */
        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN imagePath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cashback_categories ADD COLUMN imagePath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE banks ADD COLUMN imagePath TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * 17 -> 18: у банка появилась иконка — тот же выбор оформления, что
         * у категорий кэшбэка (иконка + цвет или фото, backlog 9.11).
         * Пустая строка = иконка не выбрана, остаётся логотип или первая буква.
         */
        val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE banks ADD COLUMN iconName TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * 18 -> 19: возвращаем преднастройки в уже существующие БД. Засев,
         * который выполнялся при создании версии 18, не знал про `imagePath`
         * (17) и `banks.iconName` (18): `INSERT OR IGNORE` молча отбрасывал
         * строки с нарушением NOT NULL, поэтому банки и категории кэшбэка
         * оставались пустыми. Повторяем исправленный засев — он идемпотентен
         * по уникальному имени и не трогает сущности пользователя.
         */
        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                cashbackSeedSql(withVisuals = true).forEach(db::execSQL)
            }
        }

        /**
         * 19 -> 20: справочник мерчантов. Новая таблица и уникальный индекс по
         * имени; `transactions` не затрагивается — мерчант определяется по
         * комментарию динамически. Засев тот же, что и на свежей установке:
         * `INSERT OR IGNORE` не трогает строки пользователя.
         */
        val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `merchants` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `keywords` TEXT NOT NULL, `iconName` TEXT NOT NULL, " +
                        "`colorIndex` INTEGER NOT NULL, `imagePath` TEXT NOT NULL, `presetKey` TEXT NOT NULL, " +
                        "`isCustom` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_merchants_name` ON `merchants` (`name`)"
                )
                merchantSeedSql().forEach(db::execSQL)
            }
        }

        /**
         * 20 -> 21: у цели появляется срок (epoch day) и уходит оформление —
         * иконка с цветом. Как и в [MIGRATION_15_16], таблица пересоздаётся:
         * DROP COLUMN/RENAME COLUMN недоступны на minSdk 26. Срок 기존 целей
         * неизвестен, поэтому проставляем NULL (это «без срока»), остальные
         * поля переносим как есть.
         */
        val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE `goals_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `keyword` TEXT NOT NULL,
                        `targetAmountMinor` INTEGER NOT NULL,
                        `initialAmountMinor` INTEGER NOT NULL,
                        `deadlineEpochDay` INTEGER
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `goals_new` (`id`, `name`, `keyword`, `targetAmountMinor`, `initialAmountMinor`, `deadlineEpochDay`)
                    SELECT `id`, `name`, `keyword`, `targetAmountMinor`, `initialAmountMinor`, NULL FROM `goals`
                """.trimIndent())
                db.execSQL("DROP TABLE `goals`")
                db.execSQL("ALTER TABLE `goals_new` RENAME TO `goals`")
            }
        }

        /**
         * 21 -> 22: у цели появляется дата создания (epoch day). Старым целям
         * проставляем NULL: когда они созданы, неизвестно, поэтому без взносов
         * они не получают плашку «давно не вносили» до первой операции.
         */
        val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `createdAtEpochDay` INTEGER")
            }
        }

        /**
         * 22 -> 23: справочник мерчантов приводится к 10 пресетам, для которых
         * есть логотипы. Старые пресеты удаляются вместе с ключевыми словами и
         * иконками, затем засевается текущий набор; пользовательские мерчанты
         * (`isCustom = 1`) не трогаются. Схема не меняется — меняются только данные.
         */
        val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DELETE FROM `merchants` WHERE `isCustom` = 0")
                merchantSeedSql().forEach(db::execSQL)
            }
        }

        /** 23 -> 24: таблица задач; финансовые сущности не затрагиваются. */
        val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "title TEXT NOT NULL, status TEXT NOT NULL, isDone INTEGER NOT NULL, " +
                        "createdAtMillis INTEGER NOT NULL)"
                )
            }
        }

        /** 24 -> 25: опциональные поля карточки задачи; существующие строки остаются nullable. */
        val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN description TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN tag TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN informerTitle TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN informerDescription TEXT")
            }
        }

        /**
         * 25 -> 26: у задачи появляется время перехода в текущий статус.
         * Для существующих строк момент перехода неизвестен, поэтому
         * бэкфиллим временем создания; колонка NOT NULL, как и поле entity.
         */
        val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN statusChangedAtMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE tasks SET statusChangedAtMillis = createdAtMillis")
            }
        }

        /**
         * 26 -> 27: справочник мерчантов вырос с 10 до 22 логотипов. Схема не
         * меняется. Пресеты с ключами из нового каталога сохраняются вместе с
         * правками ключевых слов и оформления (`isCustom = 0` не означает, что
         * пользователь ничего не менял); удаляются только ключи, которых в
         * каталоге больше нет. Затем досеваются недостающие пресеты.
         */
        val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val currentKeys = merchantPresets.joinToString(",") { "'${it.presetKey}'" }
                db.execSQL(
                    "DELETE FROM `merchants` WHERE `isCustom` = 0 AND `presetKey` NOT IN ($currentKeys)"
                )
                merchantSeedSql().forEach(db::execSQL)
            }
        }

        /**
         * 27 -> 28: восстановление бэкапа очищало категории и вставляло только
         * категории из файла, поэтому предустановленный «Доход» мог исчезнуть.
         * Досеваем его, если нет ни категории с таким именем, ни другого
         * предустановленного дохода (пользователь мог переименовать «Доход»).
         */
        val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    INSERT INTO categories(name, keywords, type, isDefault, iconName, colorIndex, imagePath)
                    SELECT '$DEFAULT_INCOME_CATEGORY', '', 'INCOME', 1, 'TrendingUp', 0, ''
                    WHERE NOT EXISTS (
                        SELECT 1 FROM categories
                        WHERE name = '$DEFAULT_INCOME_CATEGORY' OR (type = 'INCOME' AND isDefault = 1)
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * 28 -> 29: у задачи появился срок. Старые задачи остаются без срока,
         * колонка nullable — никаких значений по умолчанию подставлять не нужно.
         */
        val MIGRATION_28_29 = object : Migration(28, 29) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `deadlineEpochDay` INTEGER")
            }
        }

        /**
         * 29 -> 30: авто-журнал. Три новые таблицы: машина, записи журнала и
         * работы внутри записи. Внешние ключи с каскадным удалением — удаление
         * записи уносит её работы, удаление машины уносит весь журнал.
         */
        val MIGRATION_29_30 = object : Migration(29, 30) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `cars` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`brand` TEXT NOT NULL, " +
                        "`model` TEXT NOT NULL, " +
                        "`engineCode` TEXT NOT NULL, " +
                        "`engineTitle` TEXT NOT NULL, " +
                        "`gearbox` TEXT NOT NULL, " +
                        "`odometerKm` INTEGER NOT NULL, " +
                        "`createdAtMillis` INTEGER NOT NULL, " +
                        "`updatedAtMillis` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `car_records` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`carId` INTEGER NOT NULL, " +
                        "`dateEpochDay` INTEGER NOT NULL, " +
                        "`odometerKm` INTEGER NOT NULL, " +
                        "`note` TEXT, " +
                        "`photoPath` TEXT, " +
                        "`createdAtMillis` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`carId`) REFERENCES `cars`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_car_records_carId` " +
                        "ON `car_records` (`carId`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `car_record_works` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`recordId` INTEGER NOT NULL, " +
                        "`workKey` TEXT, " +
                        "`title` TEXT NOT NULL, " +
                        "`kind` TEXT NOT NULL, " +
                        "`intervalKm` INTEGER, " +
                        "`intervalMonths` INTEGER, " +
                        "`officialKm` INTEGER, " +
                        "`officialMonths` INTEGER, " +
                        "FOREIGN KEY(`recordId`) REFERENCES `car_records`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_car_record_works_recordId` " +
                        "ON `car_record_works` (`recordId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_car_record_works_workKey` " +
                        "ON `car_record_works` (`workKey`)"
                )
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
            MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16,
            MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21,
            MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24, MIGRATION_24_25,
            MIGRATION_25_26, MIGRATION_26_27, MIGRATION_27_28, MIGRATION_28_29, MIGRATION_29_30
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

        /** Свежая установка: тот же набор, что засевает [MIGRATION_19_20]. */
        val seedMerchants = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                merchantSeedSql().forEach(db::execSQL)
            }
        }

    }
}