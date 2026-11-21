package com.example.marle.data

data class MerchantPreset(
    val presetKey: String,
    val name: String,
    val keywords: String,
    val iconName: String,
    val colorIndex: Int
)

/**
 * Стартовый справочник мерчантов. `name` — каноническое (не локализованное)
 * название: подпись по [presetKey] подставляется в UI, как у кешбэка.
 *
 * Имена подставляются в SQL-засев как есть, поэтому апострофы в них
 * запрещены. `iconName` — имя из `availableIcons`, `colorIndex` — индекс
 * палитры (фолбэк, пока у мерчанта нет фото).
 */
val merchantPresets: List<MerchantPreset> = listOf(
    MerchantPreset("pyaterochka", "Пятёрочка", "пятерочка, пятерка, продукты", "ShoppingCart", 0),
    MerchantPreset("magnit", "Магнит", "магнит, продукты, магазин", "ShoppingBasket", 1),
    MerchantPreset("pharmacy", "Аптека", "аптека, лекарства, витамины", "LocalPharmacy", 2),
    MerchantPreset("ozon", "Ozon", "озон, ozon, маркетплейс", "ShoppingBag", 3),
    MerchantPreset("wildberries", "Wildberries", "вайлдберриз, wildberries, маркетплейс", "ShoppingBag", 4),
    MerchantPreset("yandex_taxi", "Яндекс Такси", "яндекс такси, такси, yandex taxi", "DirectionsCar", 5),
    MerchantPreset("coffee", "Кофе", "кофе, кафе, кофейня", "LocalCafe", 6),
    MerchantPreset("gas_station", "АЗС", "азс, заправка, бензин", "LocalGasStation", 7)
)

/**
 * Идемпотентный засев: уникальный индекс по `name` плюс `INSERT OR IGNORE`
 * позволяют вызывать его и в миграции, и в `Callback.onCreate` без дублей.
 * Предустановки не являются пользовательскими (`isCustom = 0`).
 */
fun merchantSeedSql(): List<String> {
    val values = merchantPresets.mapIndexed { index, preset ->
        "('${preset.name}', '${preset.keywords}', '${preset.iconName}', " +
            "${preset.colorIndex}, '', '${preset.presetKey}', 0, $index)"
    }.joinToString(", ")
    return listOf(
        "INSERT OR IGNORE INTO merchants(name, keywords, iconName, colorIndex, imagePath, presetKey, isCustom, sortOrder) VALUES $values"
    )
}
