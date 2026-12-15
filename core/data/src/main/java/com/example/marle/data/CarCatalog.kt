package com.example.marle.data

/**
 * Спецификация конкретной машины: жидкости с допусками и объёмами плюс работы
 * с интервалами обслуживания.
 *
 * Каталог статичный и лежит в коде: справочник работает офлайн, а правка цифр
 * не требует миграции базы. Пользовательские интервалы хранятся в записях
 * журнала (`CarRecordWork`) и перекрывают каталожные.
 */
data class VehicleSpec(
    val brand: String,
    val model: String,
    val engineCode: String,
    val engineTitle: String,
    val gearbox: String,
    val fluids: List<FluidSpec>,
    val works: List<CarWorkSpec>
)

/** Жидкость: что лить и сколько. */
data class FluidSpec(
    val key: String,
    val title: String,
    val volume: String,
    val spec: String,
    val note: String? = null
)

/**
 * Работа из каталога.
 *
 * [intervalKm] и [intervalMonths] — интервалы, по которым напоминаем (личные,
 * более частые, чем официальные). [officialKm] и [officialMonths] — регламент
 * производителя: показываем в спецификации как справку, но не напоминаем по нему.
 * Работа без интервалов (`CHECK`-осмотры с `note`) напоминаний не создаёт, если
 * пользователь не задал свой интервал.
 */
data class CarWorkSpec(
    val key: String,
    val title: String,
    val kind: CarWorkKind,
    val intervalKm: Int? = null,
    val intervalMonths: Int? = null,
    val officialKm: Int? = null,
    val officialMonths: Int? = null,
    val note: String? = null
)

/**
 * Каталог регламентов. Пилот — Volkswagen Golf V с двигателем 1.4 BCA (55 кВт)
 * и МКПП MQ200: цифры сверены с руководством VW (Maintenance Edition 09.2009)
 * и таблицей заправочных объёмов Golf V.
 */
object CarCatalog {

    const val GOLF5_BCA_ENGINE = "BCA"
    const val GOLF5_MQ200_GEARBOX = "MQ200"

    /** Golf V, двигатель 1.4 BCA, МКПП MQ200. */
    fun golf5(
        engineCode: String = GOLF5_BCA_ENGINE,
        gearbox: String = GOLF5_MQ200_GEARBOX
    ): VehicleSpec = VehicleSpec(
        brand = "Volkswagen",
        model = "Golf V",
        engineCode = engineCode,
        engineTitle = "1.4 55 кВт / 75 л.с.",
        gearbox = gearbox,
        fluids = golf5Fluids(),
        works = golf5Works(engineCode = engineCode, gearbox = gearbox)
    )

    private fun golf5Fluids(): List<FluidSpec> = listOf(
        FluidSpec(
            key = "engine_oil",
            title = "Моторное масло",
            volume = "3,5 л",
            spec = "VW 502 00 / 501 01",
            note = "Фильтр меняется вместе с маслом"
        ),
        FluidSpec(
            key = "coolant",
            title = "Охлаждающая жидкость",
            volume = "7,1 л",
            spec = "G12+ / G13",
            note = "Проверка морозостойкости до −25 °C"
        ),
        FluidSpec(
            key = "brake_fluid",
            title = "Тормозная жидкость",
            volume = "1,0 л",
            spec = "DOT 4, VW 501 14",
            note = "Прокачка с ABS/ESP"
        ),
        FluidSpec(
            key = "gearbox_oil",
            title = "Масло МКПП",
            volume = "2,0 л",
            spec = "по каталогу VW для MQ200",
            note = "Официально замена не регламентирована"
        )
    )

    private fun golf5Works(engineCode: String, gearbox: String): List<CarWorkSpec> {
        // Каталог пока один: растёт вместе с другими двигателями Golf V.
        require(engineCode == GOLF5_BCA_ENGINE) { "Нет регламента для двигателя $engineCode" }
        return buildList {
        add(
            CarWorkSpec(
                key = "engine_oil",
                title = "Масло двигателя и масляный фильтр",
                kind = CarWorkKind.REPLACE,
                intervalKm = 8_000,
                intervalMonths = 12,
                officialKm = 15_000,
                officialMonths = 12,
                note = "3,5 л VW 502 00"
            )
        )
        add(
            CarWorkSpec(
                key = "air_filter",
                title = "Воздушный фильтр",
                kind = CarWorkKind.REPLACE,
                intervalKm = 15_000,
                officialKm = 90_000,
                officialMonths = 72,
                note = "Артикул зависит от двигателя"
            )
        )
        add(
            CarWorkSpec(
                key = "cabin_filter",
                title = "Салонный фильтр",
                kind = CarWorkKind.REPLACE,
                intervalKm = 15_000,
                intervalMonths = 24,
                officialKm = 60_000,
                officialMonths = 24
            )
        )
        add(
            CarWorkSpec(
                key = "fuel_filter",
                title = "Топливный фильтр",
                kind = CarWorkKind.REPLACE,
                intervalKm = 15_000,
                note = "Официального интервала для бензина нет"
            )
        )
        add(
            CarWorkSpec(
                key = "spark_plugs",
                title = "Свечи зажигания",
                kind = CarWorkKind.REPLACE,
                intervalKm = 45_000,
                officialKm = 60_000,
                officialMonths = 48
            )
        )
        add(
            CarWorkSpec(
                key = "brake_fluid",
                title = "Тормозная жидкость",
                kind = CarWorkKind.REPLACE,
                intervalMonths = 24,
                officialMonths = 24,
                note = "DOT 4, 1,0 л"
            )
        )
        add(
            CarWorkSpec(
                key = "timing_belt",
                title = "Ремень ГРМ",
                kind = CarWorkKind.REPLACE,
                intervalKm = 65_000,
                note = "Официального срока нет — проверка на ТО; обрыв гнёт клапаны"
            )
        )
        add(
            CarWorkSpec(
                key = "gearbox_oil",
                title = "Масло МКПП $gearbox",
                kind = CarWorkKind.REPLACE,
                intervalKm = 40_000,
                note = "2,0 л; официально — lifetime"
            )
        )
        add(
            CarWorkSpec(
                key = "coolant",
                title = "Антифриз",
                kind = CarWorkKind.REPLACE,
                intervalKm = 90_000,
                intervalMonths = 60,
                officialKm = 90_000,
                officialMonths = 60,
                note = "G12+ / G13, 7,1 л"
            )
        )
        add(
            CarWorkSpec(
                key = "service_check",
                title = "ТО и осмотр",
                kind = CarWorkKind.CHECK,
                intervalMonths = 12,
                note = "Колодки, диски, шины, пыльники, ремень навесного, свет, уровни, АКБ"
            )
        )
        add(
            CarWorkSpec(
                key = "brake_pads_front",
                title = "Колодки передние",
                kind = CarWorkKind.REPLACE,
                intervalKm = 15_000
            )
        )
        add(
            CarWorkSpec(
                key = "brake_pads_rear",
                title = "Колодки задние",
                kind = CarWorkKind.REPLACE,
                intervalKm = 20_000
            )
        )
        add(
            CarWorkSpec(
                key = "tires",
                title = "Шины",
                kind = CarWorkKind.REPLACE,
                intervalKm = 50_000,
                intervalMonths = 48
            )
        )
        add(
            CarWorkSpec(
                key = "battery_check",
                title = "Аккумулятор — проверка",
                kind = CarWorkKind.CHECK,
                intervalMonths = 48
            )
        )
        add(
            CarWorkSpec(
                key = "ac_refrigerant",
                title = "Хладагент кондиционера — проверка",
                kind = CarWorkKind.CHECK,
                intervalMonths = 12
            )
        )
        add(
            CarWorkSpec(
                key = "insurance",
                title = "ОСАГО",
                kind = CarWorkKind.REPLACE,
                intervalMonths = 12
            )
        )
        // Двигатель с ремнём в приводе ГРМ: у BCA он есть, поэтому отдельной ветки
        // для цепи не заводим — каталог растёт вместе с другими двигателями.
        }
    }
}
