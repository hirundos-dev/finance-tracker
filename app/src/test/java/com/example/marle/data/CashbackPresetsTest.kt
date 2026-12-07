package com.example.marle.data

import com.example.marle.core.designsystem.theme.categoryPalette
import com.example.marle.core.ui.availableIcons
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.io.File

class CashbackPresetsTest {

    @Test
    fun `bank presets are derived from logo files with unique keys`() {
        // число преднастроек не фиксируем литералом: источник — таблица имён,
        // сверка с файлами живёт в отдельном тесте ниже
        bankPresets shouldHaveSize bankNames.size
        bankPresets.map { it.presetKey }.toSet() shouldHaveSize bankPresets.size
        bankPresets.all { it.presetKey.isNotBlank() && it.name.isNotBlank() } shouldBe true
    }

    @Test
    fun `every preset key has a name and a logo key`() {
        bankPresets.all { bankNames.containsKey(it.presetKey) } shouldBe true
        bankPresets.all { it.name == bankNames[it.presetKey] } shouldBe true
        bankPresets.all { it.logoKey == bankPresetLogoKey(it.presetKey) } shouldBe true
    }

    @Test
    fun `every preset key has a logo file and every logo file has a preset`() {
        // Тест читает ресурсы проекта, поэтому путь ищем от корня репозитория
        // (или от каталога модуля app), а не от текущего каталога процесса
        // (он зависит от раннера). Логотипы банков живут в :core:ui.
        val logoDir = sequenceOf(
            File("../core/ui/src/main/res/drawable-nodpi"),
            File("core/ui/src/main/res/drawable-nodpi"),
            File("src/main/res/drawable-nodpi"),
            File("app/src/main/res/drawable-nodpi")
        )
            .firstOrNull { it.isDirectory }
            ?: error("Каталог drawable-nodpi не найден (cwd=${File(".").absolutePath})")
        val files = logoDir.listFiles()
            ?.filter { it.name.startsWith("logo_") && it.name.endsWith(".png") }
            ?.map { it.name.removePrefix("logo_").removeSuffix(".png") }
            ?.toSet()
            ?: error("Не удалось прочитать файлы в ${logoDir.absolutePath}")

        val keys = bankPresets.map { it.presetKey }.toSet()

        // файл без банка — картинка в APK, которую никто не покажет
        files - keys shouldBe emptySet()
        // банк без файла — фолбэк «цвет + буква» там, где должен быть логотип
        keys - files shouldBe emptySet()
        bankPresets shouldHaveSize files.size
    }

    @Test
    fun `category presets cover eleven named categories with unique keys`() {
        cashbackCategoryPresets shouldHaveSize 11
        cashbackCategoryPresets.map { it.presetKey }.toSet() shouldHaveSize cashbackCategoryPresets.size
        cashbackCategoryPresets.all { it.presetKey.isNotBlank() && it.name.isNotBlank() } shouldBe true
    }

    @Test
    fun `preset names contain no single quote`() {
        // иначе сломается SQL-засев: имена подставляются в VALUES как есть
        bankPresets.all { !it.name.contains('\'') } shouldBe true
        cashbackCategoryPresets.all { !it.name.contains('\'') } shouldBe true
    }

    @Test
    fun `seed sql returns one insert per table`() {
        val sql = cashbackSeedSql()
        sql shouldHaveSize 2
        sql.all { it.startsWith("INSERT OR IGNORE INTO") } shouldBe true
        sql[0].contains("INTO banks(") shouldBe true
        sql[1].contains("INTO cashback_categories(") shouldBe true
    }

    @Test
    fun `seed sql contains every preset name`() {
        val sql = cashbackSeedSql().joinToString("\n")
        bankPresets.forEach { sql.contains(it.name) shouldBe true }
        cashbackCategoryPresets.forEach { sql.contains(it.name) shouldBe true }
    }

    @Test
    fun `bank logo key derives from the preset key`() {
        bankPresetLogoKey("tbank") shouldBe "logo_tbank"
    }

    @Test
    fun `color palette size matches the palette list`() {
        // CashbackColorPaletteSize — знаменатель правила «цвет по кругу»
        // (миграция и чтение). Если палитру расширят, а константу забудут,
        // цвета по кругу и сохранённые индексы разъедутся молча.
        categoryPalette.size shouldBe CashbackColorPaletteSize
    }

    @Test
    fun `seed sql stays compatible with pre-15 schema`() {        // Засев по умолчанию обслуживает миграции 12→13 / 13→14, где колонок
        // iconName/colorIndex ещё нет. Их упоминание в INSERT уронило бы
        // старые миграции с "no column named iconName" (так и случилось).
        val categoriesSql = cashbackSeedSql().first { it.contains("INTO cashback_categories(") }
        categoriesSql.contains("iconName") shouldBe false
        categoriesSql.contains("colorIndex") shouldBe false
        categoriesSql.contains("(name, presetKey, isCustom)") shouldBe true
    }

    @Test
    fun `seed sql for a fresh database fills preset icons`() {
        // Свежая установка: схема сразу версии 18, колонки iconName/colorIndex
        // и imagePath объявлены NOT NULL без DEFAULT. INSERT без них молча
        // теряет строки (OR IGNORE глушит нарушение) — поэтому они обязательны.
        val categoriesSql = cashbackSeedSql(withVisuals = true)
            .first { it.contains("INTO cashback_categories(") }
        categoriesSql.contains("(name, presetKey, isCustom, iconName, colorIndex, imagePath)") shouldBe true
        cashbackCategoryPresets.forEach { preset ->
            val iconName = cashbackPresetIconName(preset.presetKey)
            iconName.isNotEmpty() shouldBe true
            categoriesSql.contains("'$iconName'") shouldBe true
        }
        // цвет не назначается — выводится из id по кругу при чтении
        categoriesSql.contains(", $CashbackColorUnset, '')") shouldBe true
    }

    @Test
    fun `seed sql for a fresh v18 database fills every NOT NULL column`() {
        // Схема 18: imagePath (17) и banks.iconName (18) — NOT NULL без DEFAULT.
        // INSERT без них молча теряет ВСЕ строки (OR IGNORE), поэтому банки и
        // категории кешбэка отсутствуют на свежей установке.
        val sql = cashbackSeedSql(withVisuals = true)
        val banksSql = sql.first { it.contains("INTO banks(") }
        val categoriesSql = sql.first { it.contains("INTO cashback_categories(") }
        banksSql.contains("(name, presetKey, colorIndex, logoKey, isCustom, imagePath, iconName)") shouldBe true
        categoriesSql.contains("(name, presetKey, isCustom, iconName, colorIndex, imagePath)") shouldBe true
        // пустые визуалы допустимы: логотип/буква и отсутствие фото
        banksSql.contains(", '', '')") shouldBe true
        categoriesSql.contains(", '')") shouldBe true
    }

    @Test
    fun `every preset icon name exists in the icon catalog`() {
        // Иконка преднастройки хранится в БД именем и резолвится через
        // availableIconsByName. Имя вне каталога = молчаливый фолбэк на Category,
        // поэтому сверяем набор явно (так и всплыл Smartphone вместо Phone).
        val catalog = availableIcons.map { it.name }.toSet()
        cashbackCategoryPresets.forEach { preset ->
            val iconName = cashbackPresetIconName(preset.presetKey)
            iconName.isNotEmpty() shouldBe true
            catalog.contains(iconName) shouldBe true
        }
    }
}
