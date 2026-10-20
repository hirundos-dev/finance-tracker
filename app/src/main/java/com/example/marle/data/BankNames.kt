package com.example.marle.data

/**
 * Названия преднастроенных банков: ключ логотипа -> русское имя бренда.
 *
 * Ключи — это имена файлов `res/drawable-nodpi/logo_<key>.png` без префикса.
 * Банк существует ровно тогда, когда есть файл и есть запись здесь; список
 * `bankPresets` собирается из этих ключей, а не пишется руками. Набор ключей
 * сверяется тестом `CashbackPresetsTest`.
 *
 * Держим таблицу в Kotlin, а не в ресурсах: опечатка в ключе или пропущенное
 * имя ломают сборку или тест, а не проявляются в UI пустым названием.
 * Апострофы запрещены — имена подставляются в SQL-засев как есть (сторож в том
 * же тесте).
 */
val bankNames: Map<String, String> = mapOf(
    "tbank" to "Т-Банк",
    "sberbank" to "Сбербанк",
    "vtb" to "ВТБ",
    "alfa" to "Альфа-Банк",
    "gazprom" to "Газпромбанк",
    "ozon" to "Ozon Банк",
    "yandex_pay" to "Яндекс Пэй",
    "tochka" to "Точка",
    "raiffeisen" to "Райффайзен",
    "sovcom" to "Совкомбанк",
    "rshb" to "Россельхозбанк",
    "domrf" to "ДОМ.РФ Банк",
    "mkb" to "МКБ",
    "nsd" to "НРД",
    "bm_bank" to "БМ-Банк",
    "novikom" to "НОВИКОМ",
    "rossiya" to "Банк РОССИЯ",
    "bspb" to "БСПБ",
    "akbars" to "Ак Барс",
    "otp" to "ОТП Банк",
    "uralsib" to "Уралсиб",
    "mts" to "МТС Банк",
    "unicredit" to "ЮниКредит",
    "jpmorgan" to "Дж. П. Морган",
    "tkb" to "Банк ТКБ",
    "atb" to "АТБ",
    "expobank" to "Экспобанк",
    "avers" to "Банк Аверс",
    "crediteurope" to "Кредит Европа",
    "absolut" to "Абсолют Банк",
    "zenit" to "БАНК ЗЕНИТ",
    "eximbank" to "Росэксимбанк",
    "locko" to "Локо-Банк",
    "metallinvest" to "Металлинвестбанк",
    "ubrr" to "УБРиР",
    "kuban" to "Кубань Кредит",
    "autofinance" to "Авто Финанс",
    "wb" to "Вайлдберриз Банк",
    "bbr" to "ББР Банк",
    "sinara" to "Банк Синара",
    "primsoc" to "Примсоцбанк",
    "russian_standard" to "Русский Стандарт",
    "gazenergo" to "Газэнергобанк",
    "bks" to "БКС Банк",
    "centrinvest" to "Центр-инвест",
    "ccb" to "Чайна Констракшн"
)
