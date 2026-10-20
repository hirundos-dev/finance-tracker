package com.example.marle.data

data class BankPreset(val presetKey: String, val name: String, val logoKey: String, val colorIndex: Int)

data class CashbackCategoryPreset(val presetKey: String, val name: String)

/**
 * Преднастроенные банки — выводятся из [bankNames], то есть из набора файлов
 * логотипов `drawable-nodpi/logo_<key>.png`. Банк существует тогда и только
 * тогда, когда для его ключа есть имя и файл: ручной список ведёт к расхождению
 * «есть банк без картинки» / «есть картинка без банка», поэтому его нет.
 *
 * Имена — бренды, они не переводятся; локализуется только интерфейс. Имена
 * подставляются в SQL-засев как есть, поэтому апострофы в них запрещены
 * (сторож — `CashbackPresetsTest`). `colorIndex` — фолбэк «цвет + буква»,
 * видимый только при отсутствии картинки, поэтому у преднастроек он всегда 0:
 * вручную цвета не назначаются.
 */
val bankPresets: List<BankPreset> = bankNames.entries
    .sortedBy { it.key }
    .map { (key, name) -> BankPreset(key, name, bankPresetLogoKey(key), PresetBankColorIndex) }

/** Цвет преднастроенного банка: фолбэк, не назначается вручную (см. [bankPresets]). */
private const val PresetBankColorIndex = 0

/**
 * Категории кешбэка — свой справочник, не связанный с категориями трат.
 * Имя локализуется по ключу: `cashback_category_<presetKey>`.
 */
val cashbackCategoryPresets: List<CashbackCategoryPreset> = listOf(
    CashbackCategoryPreset("groceries", "Продукты"),
    CashbackCategoryPreset("restaurants", "Рестораны и кафе"),
    CashbackCategoryPreset("beauty", "Красота"),
    CashbackCategoryPreset("medicine", "Медицина"),
    CashbackCategoryPreset("sport", "Спортивные товары"),
    CashbackCategoryPreset("transport", "Транспорт"),
    CashbackCategoryPreset("fuel", "АЗС"),
    CashbackCategoryPreset("clothes", "Одежда и обувь"),
    CashbackCategoryPreset("electronics", "Электроника"),
    CashbackCategoryPreset("travel", "Путешествия"),
    CashbackCategoryPreset("all", "Все траты")
)

/**
 * Ключ ассета логотипа банка. Ассеты появятся в фазе 4; до неё резолвер в UI
 * возвращает null и работает фолбэк «цвет + буква», но ключ уже хранится в БД,
 * чтобы не делать вторую миграцию.
 */
fun bankPresetLogoKey(presetKey: String): String = "logo_$presetKey"

/**
 * SQL-засев преднастроек: `INSERT OR IGNORE` по уникальному имени, поэтому
 * повторный вызов не создаёт дублей. Используется и миграцией 12→13, и колбэком
 * создания БД — оба пути обязаны давать одинаковый набор.
 */
fun cashbackSeedSql(): List<String> {
    val banks = bankPresets.joinToString(", ") { preset ->
        "('${preset.name}', '${preset.presetKey}', ${preset.colorIndex}, '${preset.logoKey}', 0)"
    }
    val categories = cashbackCategoryPresets.joinToString(", ") { preset ->
        "('${preset.name}', '${preset.presetKey}', 0)"
    }
    return listOf(
        "INSERT OR IGNORE INTO banks(name, presetKey, colorIndex, logoKey, isCustom) VALUES $banks",
        "INSERT OR IGNORE INTO cashback_categories(name, presetKey, isCustom) VALUES $categories"
    )
}
