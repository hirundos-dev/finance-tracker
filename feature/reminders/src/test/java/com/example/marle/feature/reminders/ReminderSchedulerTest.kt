package com.example.marle.feature.reminders

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.Test

/**
 * Контракт имён уникальных работ WorkManager.
 *
 * WorkManager хранит FQN воркера в своей БД, поэтому задание, поставленное до переезда
 * `ReminderWorker` в `:feature:reminders`, нельзя переиспользовать: `KEEP` оставил бы его
 * навсегда падающим с `ClassNotFoundException`. Имя периодической работы поэтому
 * версионировано, а старое имя снимается явно.
 */
class ReminderSchedulerTest {

    @Test
    fun `periodic work name differs from legacy name`() {
        ReminderScheduler.PERIODIC_WORK_NAME shouldNotBe ReminderScheduler.LEGACY_PERIODIC_WORK_NAME
    }

    @Test
    fun `legacy periodic name keeps the value used before the module move`() {
        ReminderScheduler.LEGACY_PERIODIC_WORK_NAME shouldBe "reminders_periodic"
    }
}
