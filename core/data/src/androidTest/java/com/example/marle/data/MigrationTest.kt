package com.example.marle.data

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContain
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
            TEST_DB, 15, true,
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
            FinanceDatabase.MIGRATION_13_14,
            FinanceDatabase.MIGRATION_14_15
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
        // Состояние реального пользователя на версии 13: 10 преднастроенных
        // банков, свой банк и запись кешбэка, ссылающаяся на один из них.
        helper.createDatabase(TEST_DB, 13).apply {
            execSQL(
                "INSERT INTO banks(name, presetKey, colorIndex, logoKey, isCustom) VALUES" +
                    "('Т-Банк','tbank',3,'logo_tbank',0)," +
                    "('Сбербанк','sberbank',5,'logo_sberbank',0)," +
                    "('ВТБ','vtb',11,'logo_vtb',0)," +
                    "('Альфа-Банк','alfa',0,'logo_alfa',0)," +
                    "('Газпромбанк','gazprom',9,'logo_gazprom',0)," +
                    "('Ozon Банк','ozon',10,'logo_ozon',0)," +
                    "('Яндекс Пэй','yandex_pay',3,'logo_yandex_pay',0)," +
                    "('Точка','tochka',8,'logo_tochka',0)," +
                    "('Райффайзен','raiffeisen',3,'logo_raiffeisen',0)," +
                    "('Совкомбанк','sovcom',6,'logo_sovcom',0)"
            )
            execSQL("INSERT INTO banks(name, presetKey, colorIndex, logoKey, isCustom) VALUES('Мой банк','',0,'',1)")
            execSQL("INSERT INTO cashback_categories(name, presetKey, isCustom) VALUES('Продукты','groceries',0)")
            execSQL(
                "INSERT INTO cashback_entries(bankId, categoryId, percent, year, month) " +
                    "SELECT b.id, c.id, 5.0, 2026, 1 FROM banks b, cashback_categories c WHERE b.name = 'Т-Банк'"
            )
            close()
        }

        // Засев внутри теста НЕ вызывается: банки должны появиться от миграции.
        val db = helper.runMigrationsAndValidate(TEST_DB, 14, true, FinanceDatabase.MIGRATION_13_14)

        val presetCursor = db.query("SELECT COUNT(*) FROM banks WHERE isCustom = 0")
        presetCursor.moveToFirst()
        presetCursor.getLong(0) shouldBe bankPresets.size.toLong()
        presetCursor.close()

        // существующие 10 не задвоились и сохранили прежние id
        val tbankCursor = db.query("SELECT id, colorIndex FROM banks WHERE name = 'Т-Банк'")
        tbankCursor.moveToFirst()
        tbankCursor.getLong(0) shouldBe 1
        tbankCursor.close()

        // строки пользователя не пострадали
        val customCursor = db.query("SELECT COUNT(*) FROM banks WHERE isCustom = 1")
        customCursor.moveToFirst()
        customCursor.getLong(0) shouldBe 1
        customCursor.close()

        val entryCursor = db.query("SELECT COUNT(*) FROM cashback_entries")
        entryCursor.moveToFirst()
        entryCursor.getLong(0) shouldBe 1
        entryCursor.close()

        // повторный сид (например, при следующем открытии) не плодит дубли
        cashbackSeedSql().forEach { db.execSQL(it) }
        val reseedCursor = db.query("SELECT COUNT(*) FROM banks")
        reseedCursor.moveToFirst()
        reseedCursor.getLong(0) shouldBe (bankPresets.size + 1).toLong()
        reseedCursor.close()

        db.close()
    }

    @Test
    fun migration_14_to_15_moves_preset_icons_into_the_table() {
        // Состояние пользователя на версии 14: все преднастройки без своих иконок
        // (они выводились в Kotlin из presetKey), плюс своя категория и запись
        // кешбэка, ссылающаяся на преднастройку.
        helper.createDatabase(TEST_DB, 14).apply {
            execSQL("INSERT INTO banks(name, presetKey, colorIndex, logoKey, isCustom) VALUES('Т-Банк','tbank',0,'logo_tbank',0)")
            execSQL("INSERT INTO cashback_categories(name, presetKey, isCustom) VALUES('Продукты','groceries',0)")
            execSQL("INSERT INTO cashback_categories(name, presetKey, isCustom) VALUES('Красота','beauty',0)")
            execSQL("INSERT INTO cashback_categories(name, presetKey, isCustom) VALUES('Электроника','electronics',0)")
            execSQL("INSERT INTO cashback_categories(name, presetKey, isCustom) VALUES('Мои траты','',1)")
            // Запись кешбэка ссылается на преднастройки: миграция не должна её задеть.
            execSQL(
                "INSERT INTO cashback_entries(bankId, categoryId, percent, year, month) " +
                    "SELECT b.id, c.id, 5.0, 2026, 1 FROM banks b, cashback_categories c " +
                    "WHERE b.presetKey = 'tbank' AND c.presetKey = 'groceries'"
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(TEST_DB, 15, true, FinanceDatabase.MIGRATION_14_15)

        // Преднастройки получили ту же иконку, что раньше выводил Kotlin из presetKey:
        // набор берём из общей функции, а не литералами — иначе тест закрепит
        // копию маппинга и разойдётся с ним при правке.
        listOf("groceries", "beauty", "electronics").forEach { presetKey ->
            val expected = cashbackPresetIconName(presetKey)
            expected.isNotEmpty() shouldBe true
            val cursor = db.query(
                "SELECT iconName FROM cashback_categories WHERE presetKey = ?",
                arrayOf(presetKey)
            )
            cursor.moveToFirst() shouldBe true
            cursor.getString(0) shouldBe expected
            cursor.close()
        }

        // Имена иконок стабильно выводятся из cashbackPresetIconName (проверено выше
        // по трём presetKey). Кросс-модульный «сторож» имени в каталоге иконок (:core:ui)
        // проверен unit-тестом в :app (CashbackPresetsTest,
        // `every preset icon name exists in the icon catalog`): :core:data
        // не может зависеть от UI-модулей (docs/architecture/module-boundaries.md).

        // Своя категория осталась без иконки — UI покажет фолбэк, как и раньше.
        val customCursor = db.query("SELECT iconName, colorIndex FROM cashback_categories WHERE isCustom = 1")
        customCursor.moveToFirst() shouldBe true
        customCursor.getString(0) shouldBe ""
        customCursor.close()

        // Цвет не назначается миграцией: он и раньше считался по кругу от id.
        val colorCursor = db.query("SELECT COUNT(*) FROM cashback_categories WHERE colorIndex = $CashbackColorUnset")
        colorCursor.moveToFirst()
        colorCursor.getLong(0) shouldBe 4
        colorCursor.close()

        // Имена и presetKey не переписаны: миграция трогает только iconName.
        val tallyCursor = db.query("SELECT COUNT(*) FROM cashback_categories WHERE name = '' OR presetKey IS NULL")
        tallyCursor.moveToFirst()
        tallyCursor.getLong(0) shouldBe 0
        tallyCursor.close()

        // Ссылки на категории не пострадали.
        val entryCursor = db.query("SELECT COUNT(*) FROM cashback_entries")
        entryCursor.moveToFirst()
        entryCursor.getLong(0) shouldBe 1
        entryCursor.close()

        db.close()
    }

    @Test
    fun fresh_install_and_upgrade_agree_on_preset_icons() {
        // Два разных пути могут разойтись: свежая установка идёт через onCreate
        // (колбэк seedCashbackPresets), обновление — через MIGRATION_14_15.
        // Иконки преднастроек обязаны совпасть, иначе «переустановил» меняет вид.
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        // Путь 1: свежая БД версии 15 с боевыми колбэками и миграциями.
        // Отдельное имя файла: TEST_DB принадлежит правилу MigrationTestHelper,
        // и переиспользование имени смешало бы оба пути в одном файле.
        val freshDbName = "$TEST_DB-fresh"
        context.deleteDatabase(freshDbName)
        val fresh = androidx.room.Room.databaseBuilder(context, FinanceDatabase::class.java, freshDbName)
            .addMigrations(*FinanceDatabase.allMigrations())
            .addCallback(FinanceDatabase.seedDefaultCategory)
            .addCallback(FinanceDatabase.seedCashbackPresets)
            .allowMainThreadQueries()
            .build()

        val freshIcons = mutableMapOf<String, String>()
        fresh.openHelper.readableDatabase
            .query("SELECT presetKey, iconName FROM cashback_categories WHERE presetKey != ''")
            .use { c ->
                while (c.moveToNext()) freshIcons[c.getString(0)] = c.getString(1)
            }
        var freshBanks = 0
        fresh.openHelper.readableDatabase.query("SELECT COUNT(*) FROM banks").use { c ->
            if (c.moveToFirst()) freshBanks = c.getInt(0)
        }
        fresh.close()

        // Путь 2: обновление до 15 из БД 14, засеянной так же, как версия 13.
        helper.createDatabase(TEST_DB, 14).apply {
            cashbackSeedSql().forEach { execSQL(it) }
            close()
        }
        val upgraded = helper.runMigrationsAndValidate(TEST_DB, 15, true, FinanceDatabase.MIGRATION_14_15)
        val upgradedIcons = mutableMapOf<String, String>()
        upgraded.query("SELECT presetKey, iconName FROM cashback_categories WHERE presetKey != ''")
            .use { c ->
                while (c.moveToNext()) upgradedIcons[c.getString(0)] = c.getString(1)
            }
        upgraded.close()

        // свежая установка реально засеяла преднастройки (банки тоже — их
        // INSERT молча терял из-за NOT NULL-колонок, добавленных в 17/18)
        freshIcons.size shouldBe cashbackCategoryPresets.size
        freshBanks shouldBe bankPresets.size
        // и картинка совпала с обновлением
        upgradedIcons shouldBe freshIcons
        // и ни одна иконка не пустая — иначе оба пути согласованно «сломаны»
        freshIcons.values.all { it.isNotEmpty() } shouldBe true
    }

    @Test
    fun migration_8_to_9_deduplicates() {        createRawDatabase(8) {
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

    @Test
    fun migration_15_to_16_converts_amounts_to_minor_units() {
        helper.createDatabase(TEST_DB, 15).apply {
            execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (0.1, 'Еда', 'EXPENSE', 1000, 'a')")
            execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (33.333333333333336, 'Еда', 'EXPENSE', 1001, 'b')")
            execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (2.675, 'Еда', 'EXPENSE', 1002, 'c')")
            execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (1234567.89, 'Дом', 'INCOME', 1003, 'd')")
            execSQL("INSERT INTO goals (name, keyword, targetAmount, initialAmount, iconName, colorIndex) VALUES ('Отпуск', 'отпуск', 200000.0, 1500.5, 'Flight', 1)")
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 16, true, FinanceDatabase.MIGRATION_15_16)

        val actual = mutableListOf<Long>()
        db.query("SELECT amountMinor FROM transactions ORDER BY date").use { c ->
            while (c.moveToNext()) actual += c.getLong(0)
        }
        // 2.675 -> 268, а не 267: конвертация идёт по десятичному представлению
        // (HALF_UP), как и в остальном приложении.
        actual shouldBe listOf(10L, 3333L, 268L, 123456789L)

        db.query("SELECT targetAmountMinor, initialAmountMinor FROM goals").use { c ->
            c.moveToFirst() shouldBe true
            c.getLong(0) shouldBe 20_000_000L
            c.getLong(1) shouldBe 150_050L
        }

        db.close()
    }

    @Test
    fun migration_15_to_16_deduplicates_after_rounding() {
        helper.createDatabase(TEST_DB, 15).apply {
            execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (10.001, 'Еда', 'EXPENSE', 1000, 'обед')")
            execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (10.002, 'Еда', 'EXPENSE', 1000, 'обед')")
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 16, true, FinanceDatabase.MIGRATION_15_16)

        db.query("SELECT COUNT(*) FROM transactions").use { c ->
            c.moveToFirst()
            c.getLong(0) shouldBe 1L
        }
        db.query("SELECT amountMinor FROM transactions").use { c ->
            c.moveToFirst()
            c.getLong(0) shouldBe 1000L
        }

        db.close()
    }

    @Test
    fun migration_15_to_16_rebuilds_fts_and_keeps_uniqueness() {
        helper.createDatabase(TEST_DB, 15).apply {
            execSQL("INSERT INTO transactions (amount, category, type, date, note) VALUES (100.0, 'Еда', 'EXPENSE', 1000, 'обед в кафе')")
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 16, true, FinanceDatabase.MIGRATION_15_16)

        db.query("SELECT COUNT(*) FROM transactions_fts WHERE transactions_fts MATCH 'обед*'").use { c ->
            c.moveToFirst()
            c.getLong(0) shouldBe 1L
        }
        // новый уникальный индекс отвергает дубликат по копейкам
        db.execSQL(
            "INSERT OR IGNORE INTO transactions (amountMinor, category, type, date, note) " +
                "VALUES (10000, 'Еда', 'EXPENSE', 1000, 'обед в кафе')"
        )
        db.query("SELECT COUNT(*) FROM transactions").use { c ->
            c.moveToFirst()
            c.getLong(0) shouldBe 1L
        }

        db.close()
    }

    @Test
    fun migration_16_to_17_adds_image_path_to_visual_entities() {
        helper.createDatabase(TEST_DB, 16).apply {
            execSQL(
                "INSERT INTO categories (name, keywords, type, isDefault, iconName, colorIndex) " +
                    "VALUES ('Еда', '', 'EXPENSE', 0, 'Restaurant', 0)"
            )
            execSQL(
                "INSERT INTO cashback_categories (name, presetKey, isCustom, iconName, colorIndex) " +
                    "VALUES ('Продукты', '', 0, '', -1)"
            )
            execSQL(
                "INSERT INTO banks (name, presetKey, colorIndex, logoKey, isCustom) " +
                    "VALUES ('Тинькофф', '', 0, '', 0)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 17, true, FinanceDatabase.MIGRATION_16_17)

        // Фото появляется у всех трёх сущностей сразу: пустая строка = фото нет.
        listOf("categories", "cashback_categories", "banks").forEach { table ->
            db.query("SELECT imagePath FROM $table").use { c ->
                c.moveToFirst() shouldBe true
                c.getString(0) shouldBe ""
            }
        }

        db.close()
    }

    @Test
    fun migration_17_to_18_adds_bank_icon_name() {
        helper.createDatabase(TEST_DB, 17).apply {
            execSQL(
                "INSERT INTO banks (name, presetKey, colorIndex, logoKey, isCustom, imagePath) " +
                    "VALUES ('Тинькофф', '', 3, '', 1, '')"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 18, true, FinanceDatabase.MIGRATION_17_18)

        // Иконка не выбирается миграцией: пустая строка = остаётся логотип/буква.
        db.query("SELECT iconName, name FROM banks").use { c ->
            c.moveToFirst() shouldBe true
            c.getString(0) shouldBe ""
            c.getString(1) shouldBe "Тинькофф"
        }

        db.close()
    }

    @Test
    fun migration_18_to_19_restores_missing_presets() {
        helper.createDatabase(TEST_DB, 18).apply {
            // сущности пользователя должны пережить повторный засев
            execSQL(
                "INSERT INTO banks (name, presetKey, colorIndex, logoKey, isCustom, imagePath, iconName) " +
                    "VALUES ('Мой банк', '', 0, '', 1, '', '')"
            )
            execSQL(
                "INSERT INTO cashback_categories (name, presetKey, isCustom, iconName, colorIndex, imagePath) " +
                    "VALUES ('Моя категория', '', 1, '', -1, '')"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 19, true, FinanceDatabase.MIGRATION_18_19)

        db.query("SELECT COUNT(*) FROM banks WHERE isCustom = 0").use { c ->
            c.moveToFirst() shouldBe true
            c.getInt(0) shouldBe bankPresets.size
        }
        db.query("SELECT COUNT(*) FROM cashback_categories WHERE isCustom = 0").use { c ->
            c.moveToFirst() shouldBe true
            c.getInt(0) shouldBe cashbackCategoryPresets.size
        }
        db.query("SELECT name FROM banks WHERE isCustom = 1").use { c ->
            c.moveToFirst() shouldBe true
            c.getString(0) shouldBe "Мой банк"
        }
        db.query("SELECT name FROM cashback_categories WHERE isCustom = 1").use { c ->
            c.moveToFirst() shouldBe true
            c.getString(0) shouldBe "Моя категория"
        }
        // и повторный засев не создаёт дублей
        cashbackSeedSql(withVisuals = true).forEach { db.execSQL(it) }
        db.query("SELECT COUNT(*) FROM banks").use { c ->
            c.moveToFirst() shouldBe true
            c.getInt(0) shouldBe bankPresets.size + 1
        }
        db.query("SELECT COUNT(*) FROM cashback_categories").use { c ->
            c.moveToFirst() shouldBe true
            c.getInt(0) shouldBe cashbackCategoryPresets.size + 1
        }

        db.close()
    }

    private fun SupportSQLiteDatabase.readMerchantRows(): List<Triple<String, String, String>> =
        query("SELECT name, presetKey, keywords FROM merchants").use { c ->
            val rows = mutableListOf<Triple<String, String, String>>()
            while (c.moveToNext()) {
                rows += Triple(c.getString(0), c.getString(1), c.getString(2))
            }
            rows
        }

    private fun SupportSQLiteDatabase.readTransactionsDdl(): String =
        query("SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'transactions'").use { c ->
            if (c.moveToFirst()) c.getString(0) else ""
        }

    private fun SupportSQLiteDatabase.readGoalsColumns(): List<Triple<String, String, Int>> =
        query("PRAGMA table_info('goals')").use { c ->
            val columns = mutableListOf<Triple<String, String, Int>>()
            while (c.moveToNext()) {
                columns += Triple(c.getString(1), c.getString(2), c.getInt(3))
            }
            columns
        }

    /**
     * 20 -> 21: срок цели добавляется как NULL, оформление (иконка/цвет)
     * удаляется, а данные сохраняются. Миграция обязана быть в general
     * списке — иначе обновление с 20 упадёт до запуска валидации схемы.
     */
    @Test
    fun migration_20_to_21_goals_deadline_and_no_visuals() {
        val migration = FinanceDatabase.MIGRATION_20_21
        FinanceDatabase.allMigrations().contains(migration) shouldBe true

        helper.createDatabase(TEST_DB, 20).apply {
            execSQL(
                "INSERT INTO goals (name, keyword, targetAmountMinor, initialAmountMinor, iconName, colorIndex) " +
                    "VALUES ('Отпуск', 'отпуск', 25000000, 1500000, 'Flight', 1)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB, 21, true, *FinanceDatabase.allMigrations()
        )

        db.query(
            "SELECT id, name, keyword, targetAmountMinor, initialAmountMinor, deadlineEpochDay FROM goals"
        ).use { c ->
            c.moveToFirst() shouldBe true
            c.getString(1) shouldBe "Отпуск"
            c.getString(2) shouldBe "отпуск"
            c.getLong(3) shouldBe 25_000_000L
            c.getLong(4) shouldBe 1_500_000L
            c.isNull(5) shouldBe true
            c.moveToNext() shouldBe false
        }
        db.query("PRAGMA table_info('goals')").use { c ->
            val columns = mutableListOf<String>()
            while (c.moveToNext()) columns += c.getString(1)
            columns shouldBe listOf(
                "id", "name", "keyword", "targetAmountMinor", "initialAmountMinor", "deadlineEpochDay"
            )
        }
        db.close()
    }

    /**
     * 21 -> 22: дата создания добавляется как NULL. Старые цели без взносов
     * не должны получать плашку «давно не вносили» сразу после обновления.
     */
    @Test
    fun migration_21_to_22_goals_created_at_is_null() {
        val migration = FinanceDatabase.MIGRATION_21_22
        FinanceDatabase.allMigrations().contains(migration) shouldBe true

        helper.createDatabase(TEST_DB, 21).apply {
            execSQL(
                "INSERT INTO goals (name, keyword, targetAmountMinor, initialAmountMinor, deadlineEpochDay) " +
                    "VALUES ('Отпуск', 'отпуск', 25000000, 1500000, 20135)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB, 22, true, *FinanceDatabase.allMigrations()
        )

        db.query(
            "SELECT name, targetAmountMinor, initialAmountMinor, deadlineEpochDay, createdAtEpochDay FROM goals"
        ).use { c ->
            c.moveToFirst() shouldBe true
            c.getString(0) shouldBe "Отпуск"
            c.getLong(1) shouldBe 25_000_000L
            c.getLong(2) shouldBe 1_500_000L
            c.getLong(3) shouldBe 20_135L
            c.isNull(4) shouldBe true
            c.moveToNext() shouldBe false
        }
        db.query("PRAGMA table_info('goals')").use { c ->
            val columns = mutableListOf<String>()
            while (c.moveToNext()) columns += c.getString(1)
            columns shouldBe listOf(
                "id", "name", "keyword", "targetAmountMinor", "initialAmountMinor",
                "deadlineEpochDay", "createdAtEpochDay"
            )
        }
        db.close()
    }

    /**
     * Свежая установка и обновление с 20 должны дать одинаковую схему goals:
     * иначе один из путей создаёт колонки с другим порядком/типами.
     */
    @Test
    fun fresh_install_and_upgrade_agree_on_goals_22() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val freshDbName = "${TEST_DB}-goals-fresh"
        context.deleteDatabase(freshDbName)

        val fresh = Room.databaseBuilder(context, FinanceDatabase::class.java, freshDbName)
            .addMigrations(*FinanceDatabase.allMigrations())
            .addCallback(FinanceDatabase.seedDefaultCategory)
            .addCallback(FinanceDatabase.seedCashbackPresets)
            .addCallback(FinanceDatabase.seedMerchants)
            .allowMainThreadQueries()
            .build()
        val freshColumns = fresh.openHelper.readableDatabase.readGoalsColumns()
        fresh.close()

        helper.createDatabase(TEST_DB, 20).close()
        val upgraded = helper.runMigrationsAndValidate(
            TEST_DB, 22, true, *FinanceDatabase.allMigrations()
        )
        val upgradedColumns = upgraded.readGoalsColumns()
        upgraded.close()

        freshColumns.map { it.first } shouldBe listOf(
            "id", "name", "keyword", "targetAmountMinor", "initialAmountMinor",
            "deadlineEpochDay", "createdAtEpochDay"
        )
        upgradedColumns shouldBe freshColumns
    }

    /**
     * Оба пути — свежая установка (Room создаёт схему 23 и зовёт колбэки) и
     * обновление с 19 всеми миграциями до 23 — обязаны дать один и тот же
     * набор мерчантов. `transactions` не меняется ни в одном из путей.
     */
    @Test
    fun merchants_table_created_and_seeded_on_fresh_install_and_upgrade() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val freshDbName = "${TEST_DB}-merchants-fresh"
        context.deleteDatabase(freshDbName)

        val fresh = Room.databaseBuilder(context, FinanceDatabase::class.java, freshDbName)
            .addMigrations(*FinanceDatabase.allMigrations())
            .addCallback(FinanceDatabase.seedDefaultCategory)
            .addCallback(FinanceDatabase.seedCashbackPresets)
            .addCallback(FinanceDatabase.seedMerchants)
            .allowMainThreadQueries()
            .build()
        val freshRows = fresh.openHelper.readableDatabase.readMerchantRows()
        val freshTransactionsDdl = fresh.openHelper.readableDatabase.readTransactionsDdl()
        fresh.close()

        var transactionsDdlBefore = ""
        helper.createDatabase(TEST_DB, 19).apply {
            transactionsDdlBefore = readTransactionsDdl()
            close()
        }
        val upgraded = helper.runMigrationsAndValidate(
            TEST_DB, 23, true, *FinanceDatabase.allMigrations()
        )
        val upgradedRows = upgraded.readMerchantRows()
        val upgradedTransactionsDdl = upgraded.readTransactionsDdl()
        upgraded.close()

        listOf(freshRows, upgradedRows).forEach { rows ->
            rows.size shouldBe merchantPresets.size
            rows.map { it.first }.toSet() shouldBe merchantPresets.map { it.name }.toSet()
            rows.forEach { (name, presetKey, keywords) ->
                name.isEmpty() shouldBe false
                presetKey.isEmpty() shouldBe false
                keywords.isEmpty() shouldBe false
            }
        }
        upgradedRows.toSet() shouldBe freshRows.toSet()
        // схема операций не тронута ни свежим созданием, ни миграцией
        freshTransactionsDdl shouldBe transactionsDdlBefore
        upgradedTransactionsDdl shouldBe transactionsDdlBefore
        transactionsDdlBefore.isEmpty() shouldBe false
    }

    /**
     * 22 -> 23: справочник заменяется целиком, потому что логотипы есть только
     * у 10 текущих пресетов. Удалённые пресеты исчезают, пользовательские
     * мерчанты (isCustom = 1) обязаны выжить.
     */
    @Test
    fun migration_22_to_23_reseeds_presets_and_keeps_custom_merchants() {
        val migration = FinanceDatabase.MIGRATION_22_23
        FinanceDatabase.allMigrations().contains(migration) shouldBe true

        helper.createDatabase(TEST_DB, 22).apply {
            execSQL(
                "INSERT INTO merchants(name, keywords, iconName, colorIndex, imagePath, presetKey, isCustom, sortOrder) " +
                    "VALUES ('Магнит','магнит','ShoppingCart',0,'','magnit',0,0)"
            )
            execSQL(
                "INSERT INTO merchants(name, keywords, iconName, colorIndex, imagePath, presetKey, isCustom, sortOrder) " +
                    "VALUES ('Мой мерчант','моё','ShoppingBag',1,'','',1,99)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB, 23, true, *FinanceDatabase.allMigrations()
        )
        val rows = db.readMerchantRows()

        rows.map { it.first }.toSet() shouldBe merchantPresets.map { it.name }.toSet() + "Мой мерчант"
        rows.any { it.first == "Магнит" } shouldBe false
        rows.size shouldBe merchantPresets.size + 1
        db.close()
    }

    @Test
    fun merchant_name_is_unique() {
        helper.createDatabase(TEST_DB, 19).close()
        val db = helper.runMigrationsAndValidate(
            TEST_DB, 23, true, *FinanceDatabase.allMigrations()
        )
        val existingName = merchantPresets.first().name
        shouldThrow<SQLiteConstraintException> {
            db.execSQL(
                "INSERT INTO merchants(name, keywords, iconName, colorIndex, imagePath, presetKey, isCustom, sortOrder) " +
                    "VALUES ('$existingName', 'дубль', 'ShoppingCart', 0, '', 'custom', 1, 0)"
            )
        }
        db.close()
    }

    @Test
    fun migration_23_to_24_creates_tasks_table() {
        helper.createDatabase(TEST_DB, 23).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 24, true, *FinanceDatabase.allMigrations())
        val columns = mutableListOf<String>()
        db.query("PRAGMA table_info('tasks')").use { c ->
            val i = c.getColumnIndex("name")
            while (c.moveToNext()) columns += c.getString(i)
        }
        columns.toSet() shouldBe setOf("id", "title", "status", "isDone", "createdAtMillis")
        db.execSQL("INSERT INTO tasks(title, status, isDone, createdAtMillis) VALUES('Покупка','TODO',0,1000)")
        db.query("SELECT title, status, isDone FROM tasks").use { c ->
            c.moveToNext() shouldBe true
            c.getString(0) shouldBe "Покупка"
            c.getString(1) shouldBe "TODO"
            c.getInt(2) shouldBe 0
        }
        db.close()
    }

    @Test
    fun migration_24_to_25_adds_nullable_task_fields() {
        val db24 = helper.createDatabase(TEST_DB, 24)
        db24.execSQL("INSERT INTO tasks(title, status, isDone, createdAtMillis) VALUES('Покупка','TODO',0,1000)")
        db24.close()

        val db = helper.runMigrationsAndValidate(TEST_DB, 25, true, *FinanceDatabase.allMigrations())
        val columns = mutableListOf<String>()
        db.query("PRAGMA table_info('tasks')").use { c ->
            val i = c.getColumnIndex("name")
            while (c.moveToNext()) columns += c.getString(i)
        }
        columns.toSet() shouldBe setOf(
            "id", "title", "status", "isDone", "createdAtMillis",
            "description", "tag", "informerTitle", "informerDescription"
        )
        db.query("SELECT title, description, tag, informerTitle, informerDescription FROM tasks").use { c ->
            c.moveToNext() shouldBe true
            c.getString(0) shouldBe "Покупка"
            c.isNull(1) shouldBe true
            c.isNull(2) shouldBe true
            c.isNull(3) shouldBe true
            c.isNull(4) shouldBe true
            c.moveToNext() shouldBe false
        }
        db.close()
    }

    @Test
    fun migration_25_to_26_adds_status_changed_at() {
        val db25 = helper.createDatabase(TEST_DB, 25)
        db25.execSQL("INSERT INTO tasks(title, status, isDone, createdAtMillis) VALUES('Покупка','TODO',0,1000)")
        db25.close()

        val db = helper.runMigrationsAndValidate(TEST_DB, 26, true, *FinanceDatabase.allMigrations())
        val columns = mutableListOf<String>()
        db.query("PRAGMA table_info('tasks')").use { c ->
            val i = c.getColumnIndex("name")
            while (c.moveToNext()) columns += c.getString(i)
        }
        columns shouldContain "statusChangedAtMillis"
        db.query("SELECT statusChangedAtMillis FROM tasks").use { c ->
            c.moveToNext() shouldBe true
            c.getLong(0) shouldBe 1000L
            c.moveToNext() shouldBe false
        }
        db.close()
    }

    /**
     * 26 -> 27: справочник пополняется 12 новыми логотипами. Пресеты заменяются
     * целиком, но пользовательские мерчанты (включая переименованные — они уже
     * `isCustom = 1`) обязаны выжить.
     */
    @Test
    fun migration_26_to_27_reseeds_logos_and_keeps_custom_merchants() {
        val migration = FinanceDatabase.MIGRATION_26_27
        FinanceDatabase.allMigrations().contains(migration) shouldBe true

        helper.createDatabase(TEST_DB, 26).apply {
            execSQL(
                "INSERT INTO merchants(name, keywords, iconName, colorIndex, imagePath, presetKey, isCustom, sortOrder) " +
                    "VALUES ('Мой Ozon','озон','ShoppingBag',0,'','ozon',1,99)"
            )
            execSQL(
                "INSERT INTO merchants(name, keywords, iconName, colorIndex, imagePath, presetKey, isCustom, sortOrder) " +
                    "VALUES ('Удалённый','x','ShoppingBag',0,'','old',0,98)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 27, true, *FinanceDatabase.allMigrations())
        val rows = db.readMerchantRows()
        rows.map { it.first }.toSet() shouldBe merchantPresets.map { it.name }.toSet() + "Мой Ozon"
        rows.any { it.first == "Удалённый" } shouldBe false
        rows.size shouldBe merchantPresets.size + 1
        rows.single { it.first == "Мой Ozon" }.second shouldBe "ozon"
        db.query("SELECT keywords, isCustom FROM merchants WHERE name = 'Мой Ozon'").use { c ->
            c.moveToNext() shouldBe true
            c.getString(0) shouldBe "озон"
            c.getInt(1) shouldBe 1
        }
        db.close()
    }

    /** Пользователь мог править ключевые слова и оформление предустановки, оставаясь `isCustom = 0`. */
    @Test
    fun migration_26_to_27_keeps_visual_edits_of_existing_presets() {
        helper.createDatabase(TEST_DB, 26).apply {
            execSQL(
                "INSERT INTO merchants(name, keywords, iconName, colorIndex, imagePath, presetKey, isCustom, sortOrder) " +
                    "VALUES ('Ozon','мои ключи','Star',3,'visuals/ozon.jpg','ozon',0,7)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 27, true, *FinanceDatabase.allMigrations())
        val ozon = db.readMerchantRows().single { it.first == "Ozon" }
        ozon.second shouldBe "ozon"
        ozon.third shouldBe "мои ключи"
        db.query("SELECT iconName, colorIndex, imagePath, isCustom FROM merchants WHERE presetKey = 'ozon'").use { c ->
            c.moveToNext() shouldBe true
            c.getString(0) shouldBe "Star"
            c.getInt(1) shouldBe 3
            c.getString(2) shouldBe "visuals/ozon.jpg"
            c.getInt(3) shouldBe 0
        }
        db.close()
    }

    /**
     * 27 -> 28: после восстановления бэкапа предустановленный «Доход» мог исчезнуть
     * (clearAll + вставка только категорий из бэкапа). Миграция возвращает его,
     * не задевая пользовательские категории.
     */
    @Test
    fun migration_27_to_28_restores_missing_default_income() {
        helper.createDatabase(TEST_DB, 27).apply {
            execSQL(
                "INSERT INTO categories(name, keywords, type, isDefault, iconName, colorIndex, imagePath) " +
                    "VALUES('Мои траты','магазин','EXPENSE',0,'ShoppingBag',1,'')"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 28, true, *FinanceDatabase.allMigrations())
        db.query("SELECT name, type, isDefault, iconName, colorIndex FROM categories WHERE name = 'Доход'").use { c ->
            c.moveToNext() shouldBe true
            c.getString(0) shouldBe "Доход"
            c.getString(1) shouldBe "INCOME"
            c.getInt(2) shouldBe 1
            c.getString(3) shouldBe "TrendingUp"
            c.getInt(4) shouldBe 0
            c.moveToNext() shouldBe false
        }
        db.query("SELECT name FROM categories").use { c ->
            val names = mutableListOf<String>()
            while (c.moveToNext()) names += c.getString(0)
            names shouldContain "Мои траты"
            names.size shouldBe 2
        }
        db.close()
    }

    /** Переименованный «Доход» остаётся одним(default-)доходом, без дубликата. */
    @Test
    fun migration_27_to_28_keeps_existing_income_category() {
        helper.createDatabase(TEST_DB, 27).apply {
            execSQL(
                "INSERT INTO categories(name, keywords, type, isDefault, iconName, colorIndex, imagePath) " +
                    "VALUES('Зарплата','оклад','INCOME',1,'TrendingUp',0,'')"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 28, true, *FinanceDatabase.allMigrations())
        db.query("SELECT name, keywords FROM categories WHERE type = 'INCOME'").use { c ->
            c.moveToNext() shouldBe true
            c.getString(0) shouldBe "Зарплата"
            c.getString(1) shouldBe "оклад"
            c.moveToNext() shouldBe false
        }
        db.close()
    }

    /** 28 -> 29: срок задачи — nullable-колонка, старые задачи остаются без срока. */
    @Test
    fun migration_28_to_29_adds_nullable_task_deadline() {
        helper.createDatabase(TEST_DB, 28).apply {
            execSQL(
                "INSERT INTO tasks(title, status, isDone, createdAtMillis, statusChangedAtMillis) " +
                    "VALUES('Старая задача','TODO',0,1000,1000)"
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 29, true, *FinanceDatabase.allMigrations())
        db.query("PRAGMA table_info('tasks')").use { c ->
            val columns = mutableListOf<String>()
            while (c.moveToNext()) columns += c.getString(1)
            columns shouldContain "deadlineEpochDay"
        }
        db.query("SELECT title, deadlineEpochDay FROM tasks").use { c ->
            c.moveToNext() shouldBe true
            c.getString(0) shouldBe "Старая задача"
            c.isNull(1) shouldBe true
        }
        db.close()
    }

    /** 29 -> 30: таблицы авто-журнала — машина, записи и работы внутри записи. */
    @Test
    fun migration_29_to_30_adds_car_journal_tables() {
        helper.createDatabase(TEST_DB, 29).close()

        val db = helper.runMigrationsAndValidate(TEST_DB, 30, true, *FinanceDatabase.allMigrations())
        db.query("PRAGMA table_info('cars')").use { c ->
            val columns = mutableListOf<String>()
            while (c.moveToNext()) columns += c.getString(1)
            columns shouldContain "engineCode"
            columns shouldContain "odometerKm"
        }
        db.query("PRAGMA table_info('car_records')").use { c ->
            val columns = mutableListOf<String>()
            while (c.moveToNext()) columns += c.getString(1)
            columns shouldContain "dateEpochDay"
            columns shouldContain "photoPath"
        }
        db.query("PRAGMA table_info('car_record_works')").use { c ->
            val columns = mutableListOf<String>()
            while (c.moveToNext()) columns += c.getString(1)
            columns shouldContain "kind"
            columns shouldContain "intervalKm"
        }
        db.execSQL(
            "INSERT INTO cars(brand, model, engineCode, engineTitle, gearbox, odometerKm, " +
                "createdAtMillis, updatedAtMillis) " +
                "VALUES('Volkswagen','Golf V','BCA','1.4 75 л.с.','MQ200',150000,1000,1000)"
        )
        db.query("SELECT brand, odometerKm FROM cars").use { c ->
            c.moveToNext() shouldBe true
            c.getString(0) shouldBe "Volkswagen"
            c.getInt(1) shouldBe 150_000
        }
        db.close()
    }
}
