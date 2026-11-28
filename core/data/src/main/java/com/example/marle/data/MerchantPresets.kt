package com.example.marle.data

data class MerchantPreset(
    val presetKey: String,
    val name: String,
    val keywords: String,
    val iconName: String,
    val colorIndex: Int
)

/**
 * Стартовый справочник мерчантов. Набор ровно такой же, как логотипы
 * `merchant_*.webp` в `:core:ui`: мерчант без брендового знака в пресеты не
 * попадает, его может добавить сам пользователь. Паритет ключей проверяет
 * `MerchantLogoCatalogTest`.
 *
 * Имена подставляются в SQL-засев как есть, поэтому апострофы в них
 * запрещены. `iconName` и `colorIndex` — фолбэк, когда картинка недоступна.
 */
val merchantPresets: List<MerchantPreset> = listOf(
    MerchantPreset("avito", "Avito", "авито, avito", "ShoppingBag", 0),
    MerchantPreset("detskiy_mir", "Детский мир", "детский мир, детскиймир, detskiy mir", "ShoppingBag", 0),
    MerchantPreset("dodo_pizza", "Додо Пицца", "додо пицца, додо, dodo pizza, dodo", "ShoppingBag", 0),
    MerchantPreset("fix_price", "Fix Price", "фикс прайс, фикс, fix price, fixprice", "ShoppingBag", 0),
    MerchantPreset("fns", "ФНС", "фнс, налоговая", "ShoppingBag", 0),
    MerchantPreset("krasnoeibeloe", "Красное и Белое", "красное и белое, красное&белое, красное белое", "ShoppingBag", 0),
    MerchantPreset("ozon", "Ozon", "озон, ozon", "ShoppingBag", 0),
    MerchantPreset("pyaterochka", "Пятёрочка", "пятерочка, пятерка", "ShoppingBag", 0),
    MerchantPreset("sportmaster", "Спортмастер", "спортмастер, sportmaster", "ShoppingBag", 0),
    MerchantPreset("vkusno_i_tochka", "Вкусно — и точка", "вкусно и точка, вкусно, vkusno i tochka", "ShoppingBag", 0),
    MerchantPreset("aliexpress", "AliExpress", "алиэкспресс, aliexpress, ali express", "ShoppingBag", 0),
    MerchantPreset("baucenter", "Бауцентр", "бауцентр, baucenter", "ShoppingBag", 0),
    MerchantPreset("bristol", "Бристоль", "бристоль, bristol", "ShoppingBag", 0),
    MerchantPreset("centralMarket", "Центральный рынок", "центральный рынок, central market", "ShoppingBag", 0),
    MerchantPreset("dns", "DNS", "dns, днс", "ShoppingBag", 0),
    MerchantPreset("emex", "Емекс", "емекс, emex", "ShoppingBag", 0),
    MerchantPreset("liberty", "Либерти", "либерти, liberty", "ShoppingBag", 0),
    MerchantPreset("rigla", "Ригла", "ригла, rigla", "ShoppingBag", 0),
    MerchantPreset("spar", "SPAR", "спар, spar", "ShoppingBag", 0),
    MerchantPreset("vkusvill", "ВкусВилл", "вкусвилл, вкус вилл, vkusvill", "ShoppingBag", 0),
    MerchantPreset("wildberries", "Wildberries", "вайлдберриз, wildberries", "ShoppingBag", 0),
    MerchantPreset("zdravcity", "ЗдравСити", "здравсити, здрав сити, zdravcity", "ShoppingBag", 0)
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
