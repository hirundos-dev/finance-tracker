package com.example.marle.feature.reminders

import com.example.marle.data.CarWorkKind
import com.example.marle.data.DueItem
import com.example.marle.data.DueLevel
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate

/**
 * Отбор работ для уведомлений: что показать сегодня и когда можно повторить.
 *
 * Правила простые, но их надо держать в одном месте: напоминание о замене масла
 * не должно приходить каждый день, а после устранения работы — приходить вовсе.
 */
class CarReminderBuilderTest {

    private val today = LocalDate.of(2026, 6, 1).toEpochDay()

    @Test
    fun `two overdue works produce two notifications`() {
        val overdue = listOf(
            due("engine_oil", "Масло двигателя", DueLevel.OVERDUE, remainingKm = -1_500),
            due("brake_pads_front", "Колодки передние", DueLevel.OVERDUE, remainingKm = -300)
        )

        val notifications = CarReminderBuilder.build(overdue, shownAt = emptyMap(), todayEpochDay = today)

        notifications.map { it.title } shouldContainExactly listOf("Масло двигателя", "Колодки передние")
        notifications.all { it.isOverdue } shouldBe true
        notifications.map { it.remainingKm } shouldContainExactly listOf(-1_500, -300)
    }

    @Test
    fun `healthy and never-done works are not reminded`() {
        val items = listOf(
            due("engine_oil", "Масло двигателя", DueLevel.OK),
            due("air_filter", "Воздушный фильтр", DueLevel.NO_DATA)
        )

        CarReminderBuilder.build(items, shownAt = emptyMap(), todayEpochDay = today).shouldBeEmpty()
    }

    @Test
    fun `soon work is reminded by its date`() {
        val soon = listOf(due("insurance", "ОСАГО", DueLevel.SOON, remainingDays = 7))

        val notifications = CarReminderBuilder.build(soon, shownAt = emptyMap(), todayEpochDay = today)

        notifications.single().remainingDays shouldBe 7
        notifications.single().isOverdue shouldBe false
    }

    @Test
    fun `same work is not repeated within seven days`() {
        val overdue = listOf(due("engine_oil", "Масло двигателя", DueLevel.OVERDUE, remainingKm = -100))
        val shownAt = mapOf("engine_oil" to today - 3)

        CarReminderBuilder.build(overdue, shownAt, today).shouldBeEmpty()
    }

    @Test
    fun `work is reminded again after a week`() {
        val overdue = listOf(due("engine_oil", "Масло двигателя", DueLevel.OVERDUE, remainingKm = -100))
        val shownAt = mapOf("engine_oil" to today - 8)

        val notifications = CarReminderBuilder.build(overdue, shownAt, today)

        notifications.single().workKey shouldBe "engine_oil"
    }

    @Test
    fun `spam guard is per work`() {
        val items = listOf(
            due("engine_oil", "Масло двигателя", DueLevel.OVERDUE, remainingKm = -100),
            due("tires", "Шины", DueLevel.OVERDUE, remainingKm = -2_000)
        )

        val notifications = CarReminderBuilder.build(items, mapOf("engine_oil" to today - 1), today)

        notifications.map { it.workKey } shouldContainExactly listOf("tires")
    }

    private fun due(
        key: String,
        title: String,
        level: DueLevel,
        remainingKm: Int? = null,
        remainingDays: Long? = null
    ) = DueItem(
        workKey = key,
        title = title,
        kind = CarWorkKind.REPLACE,
        level = level,
        lastDone = null,
        nextDateEpochDay = null,
        nextOdometerKm = null,
        remainingKm = remainingKm,
        remainingDays = remainingDays
    )
}
