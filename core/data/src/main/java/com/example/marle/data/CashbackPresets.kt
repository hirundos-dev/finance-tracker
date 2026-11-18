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
 * Иконка преднастроенной категории — **имя** из `availableIcons` (не `ImageVector`).
 *
 * Имя, а не сам [androidx.compose.ui.graphics.vector.ImageVector]: та же строка
 * хранится в БД (`cashback_categories.iconName`) и должна читаться без Compose.
 * Живёт здесь рядом с [cashbackCategoryPresets], потому что используется в трёх
 * местах, которые обязаны совпадать: SQL-засев, миграция 14→15 и (как фолбэк
 * для неразмеченных строк) чтение.
 */
private val presetIconNames: Map<String, String> = mapOf(
    "groceries" to "ShoppingCart",
    "restaurants" to "Restaurant",
    "beauty" to "Spa",
    "medicine" to "LocalPharmacy",
    "sport" to "FitnessCenter",
    "transport" to "DirectionsCar",
    "fuel" to "LocalGasStation",
    "clothes" to "Checkroom",
    // "Phone", не "Smartphone": в БД хранится имя из `availableIcons`, а
    // Smartphone в каталоге нет — прежний `Icons.Rounded.Smartphone` был
    // ImageVector напрямую и именем не сверялся.
    "electronics" to "Phone",
    "travel" to "Luggage",
    "all" to "ReceiptLong"
)

/** Имя иконки преднастройки; для неизвестного ключа — пусто (UI даст фолбэк). */
fun cashbackPresetIconName(presetKey: String): String = presetIconNames[presetKey].orEmpty()

/** Число палитр — знаменатель правила «цвет по кругу» (`id mod 17`). */
const val CashbackColorPaletteSize = 17

/** «Цвет не выбран»: читается как «по кругу от id», поэтому не меняет вид. */
const val CashbackColorUnset = -1

/**
 * SQL-засев преднастроек: `INSERT OR IGNORE` по уникальному имени, поэтому
 * повторный вызов не создаёт дублей.
 *
 * @param withVisuals `true` для свежей установки и миграции 18→19, где схема
 *  сразу версии 18/19. Колонки `iconName`/`colorIndex` (15), `imagePath` (17)
 *  и `banks.iconName` (18) объявлены `NOT NULL` **без DEFAULT**. `INSERT` без
 *  них нарушает ограничение, а `OR IGNORE` глушит ошибку — таблица молча
 *  остаётся пустой (проверено тестом `fresh_install_and_upgrade_agree_on_preset_icons`).
 *  Для миграций 12→13 и 13→14 флаг `false`: там этих колонок ещё нет, и
 *  упоминание их роняет вставку с `no column named iconName`.
 *
 * `colorIndex` при `withVisuals = true` — [CashbackColorUnset]: конкретный цвет
 * не назначается, он выводится из `id` при чтении. Так свежая установка и
 * обновление дают один и тот же вид без дублирования правила в SQL.
 * Иконки преднастроек в обоих путях берутся из [cashbackPresetIconName].
 */
fun cashbackSeedSql(withVisuals: Boolean = false): List<String> {
    val banks = bankPresets.joinToString(", ") { preset ->
        val visuals = if (withVisuals) ", '', ''" else ""
        "('${preset.name}', '${preset.presetKey}', ${preset.colorIndex}, '${preset.logoKey}', 0$visuals)"
    }
    val banksColumns =
        if (withVisuals) {
            "(name, presetKey, colorIndex, logoKey, isCustom, imagePath, iconName)"
        } else {
            "(name, presetKey, colorIndex, logoKey, isCustom)"
        }
    val categories =
        if (withVisuals) {
            cashbackCategoryPresets.joinToString(", ") { preset ->
                "('${preset.name}', '${preset.presetKey}', 0, " +
                    "'${cashbackPresetIconName(preset.presetKey)}', $CashbackColorUnset, '')"
            }
        } else {
            cashbackCategoryPresets.joinToString(", ") { preset ->
                "('${preset.name}', '${preset.presetKey}', 0)"
            }
        }
    val categoriesColumns =
        if (withVisuals) {
            "(name, presetKey, isCustom, iconName, colorIndex, imagePath)"
        } else {
            "(name, presetKey, isCustom)"
        }
    return listOf(
        "INSERT OR IGNORE INTO banks$banksColumns VALUES $banks",
        "INSERT OR IGNORE INTO cashback_categories$categoriesColumns VALUES $categories"
    )
}
