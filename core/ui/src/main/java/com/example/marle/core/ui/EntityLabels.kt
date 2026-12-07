package com.example.marle.core.ui

/**
 * Локализованные имена предустановок. Таблицы живут здесь, чтобы подпись в UI и
 * запись в БД использовали одно и то же правило имени.
 */
fun localizedMerchantLabelRes(presetKey: String): Int? = when (presetKey) {
    "avito" -> R.string.merchant_preset_avito
    "detskiy_mir" -> R.string.merchant_preset_detskiy_mir
    "dodo_pizza" -> R.string.merchant_preset_dodo_pizza
    "fix_price" -> R.string.merchant_preset_fix_price
    "fns" -> R.string.merchant_preset_fns
    "krasnoeibeloe" -> R.string.merchant_preset_krasnoeibeloe
    "ozon" -> R.string.merchant_preset_ozon
    "pyaterochka" -> R.string.merchant_preset_pyaterochka
    "sportmaster" -> R.string.merchant_preset_sportmaster
    "vkusno_i_tochka" -> R.string.merchant_preset_vkusno_i_tochka
    "aliexpress" -> R.string.merchant_preset_aliexpress
    "baucenter" -> R.string.merchant_preset_baucenter
    "bristol" -> R.string.merchant_preset_bristol
    "centralMarket" -> R.string.merchant_preset_central_market
    "dns" -> R.string.merchant_preset_dns
    "emex" -> R.string.merchant_preset_emex
    "liberty" -> R.string.merchant_preset_liberty
    "rigla" -> R.string.merchant_preset_rigla
    "spar" -> R.string.merchant_preset_spar
    "vkusvill" -> R.string.merchant_preset_vkusvill
    "wildberries" -> R.string.merchant_preset_wildberries
    "zdravcity" -> R.string.merchant_preset_zdravcity
    else -> null
}

fun localizedCashbackCategoryLabelRes(presetKey: String): Int? = when (presetKey) {
    "groceries" -> R.string.cashback_category_groceries
    "restaurants" -> R.string.cashback_category_restaurants
    "beauty" -> R.string.cashback_category_beauty
    "medicine" -> R.string.cashback_category_medicine
    "sport" -> R.string.cashback_category_sport
    "transport" -> R.string.cashback_category_transport
    "fuel" -> R.string.cashback_category_fuel
    "clothes" -> R.string.cashback_category_clothes
    "electronics" -> R.string.cashback_category_electronics
    "travel" -> R.string.cashback_category_travel
    "all" -> R.string.cashback_category_all
    else -> null
}

/**
 * Имя сущности: переименованная предустановка ([isCustom] = true) показывает
 * имя из БД, нетронутая — локализацию по `presetKey` с фолбэком на имя из БД.
 */
fun resolvedEntityName(isCustom: Boolean, dbName: String, localizedName: String?): String =
    if (isCustom) dbName else localizedName ?: dbName
