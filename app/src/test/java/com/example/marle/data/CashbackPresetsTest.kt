package com.example.marle.data

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.io.File

class CashbackPresetsTest {

    @Test
    fun `bank presets are derived from logo files with unique keys`() {
        bankPresets shouldHaveSize 46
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
        val logoDir = File("src/main/res/drawable-nodpi")
        val files = logoDir.listFiles()
            ?.filter { it.name.startsWith("logo_") && it.name.endsWith(".png") }
            ?.map { it.name.removePrefix("logo_").removeSuffix(".png") }
            ?.toSet()
            ?: error("Каталог логотипов не найден: ${logoDir.absolutePath}")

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
}
