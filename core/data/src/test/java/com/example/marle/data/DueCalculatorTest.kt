package com.example.marle.data

import io.kotest.matchers.shouldBe
import java.time.LocalDate
import org.junit.Test

/**
 * Сроки считаются от последнего выполнения: отдельно по километрам и по месяцам,
 * срабатывает более близкий. Первая запись ещё не сделана — `NO_DATA`, а не
 * «просрочено». Работа без интервалов не напоминает никогда.
 */
class DueCalculatorTest {

    private val today = LocalDate.of(2026, 6, 1).toEpochDay()

    private fun oil(intervalKm: Int? = 8_000, intervalMonths: Int? = 12) = CarWorkSpec(
        key = "engine_oil",
        title = "Масло двигателя",
        kind = CarWorkKind.REPLACE,
        intervalKm = intervalKm,
        intervalMonths = intervalMonths
    )

    @Test
    fun `work without intervals never becomes due`() {
        val spec = CarWorkSpec(key = "service_check", title = "ТО и осмотр", kind = CarWorkKind.CHECK)

        val item = DueCalculator.compute(
            works = listOf(spec),
            lastDone = mapOf("service_check" to LastDone(today - 400, 150_000)),
            odometerKm = 300_000,
            todayEpochDay = today
        ).single()

        item.level shouldBe DueLevel.OK
        item.nextOdometerKm shouldBe null
        item.nextDateEpochDay shouldBe null
    }

    @Test
    fun `work never done asks for the last replace instead of showing overdue`() {
        val item = DueCalculator.compute(
            works = listOf(oil()),
            lastDone = emptyMap(),
            odometerKm = 300_000,
            todayEpochDay = today
        ).single()

        item.level shouldBe DueLevel.NO_DATA
        item.remainingKm shouldBe null
        item.remainingDays shouldBe null
    }

    @Test
    fun `remaining kilometres under the warning window are soon`() {
        val item = DueCalculator.compute(
            works = listOf(oil()),
            lastDone = mapOf("engine_oil" to LastDone(today, 100_000)),
            odometerKm = 107_600,
            todayEpochDay = today
        ).single()

        item.nextOdometerKm shouldBe 108_000
        item.remainingKm shouldBe 400
        item.level shouldBe DueLevel.SOON
    }

    @Test
    fun `odometer past the threshold is overdue`() {
        val item = DueCalculator.compute(
            works = listOf(oil()),
            lastDone = mapOf("engine_oil" to LastDone(today, 100_000)),
            odometerKm = 109_500,
            todayEpochDay = today
        ).single()

        item.remainingKm shouldBe -1_500
        item.level shouldBe DueLevel.OVERDUE
    }

    @Test
    fun `monthly interval counts from the date of the record`() {
        val last = LocalDate.of(2025, 12, 20)
        val item = DueCalculator.compute(
            works = listOf(oil(intervalKm = null)),
            lastDone = mapOf("engine_oil" to LastDone(last.toEpochDay(), 100_000)),
            odometerKm = 101_000,
            todayEpochDay = LocalDate.of(2026, 12, 10).toEpochDay()
        ).single()

        item.nextDateEpochDay shouldBe LocalDate.of(2026, 12, 20).toEpochDay()
        item.remainingDays shouldBe 10
        item.level shouldBe DueLevel.SOON
    }

    @Test
    fun `date overdue wins over kilometres that are still far away`() {
        val item = DueCalculator.compute(
            works = listOf(oil()),
            lastDone = mapOf("engine_oil" to LastDone(LocalDate.of(2024, 1, 10).toEpochDay(), 100_000)),
            odometerKm = 100_100,
            todayEpochDay = today
        ).single()

        item.remainingKm shouldBe 7_900
        item.remainingDays shouldBe LocalDate.of(2025, 1, 10).toEpochDay() - today
        item.level shouldBe DueLevel.OVERDUE
    }

    @Test
    fun `overdue items come first and never-done items come before healthy ones`() {
        val specs = listOf(
            oil(),
            CarWorkSpec(key = "tires", title = "Шины", kind = CarWorkKind.REPLACE, intervalKm = 50_000),
            CarWorkSpec(key = "coolant", title = "Антифриз", kind = CarWorkKind.REPLACE, intervalKm = 90_000),
            CarWorkSpec(
                key = "brake_pads_front",
                title = "Колодки передние",
                kind = CarWorkKind.REPLACE,
                intervalKm = 15_000
            )
        )
        val done = mapOf(
            "engine_oil" to LastDone(today - 400, 100_000),
            "tires" to LastDone(today, 100_000),
            "coolant" to LastDone(today, 100_000)
        )

        val levels = DueCalculator.compute(specs, done, odometerKm = 101_000, todayEpochDay = today)
            .map { it.level }

        levels shouldBe listOf(DueLevel.OVERDUE, DueLevel.NO_DATA, DueLevel.OK, DueLevel.OK)
    }
}
