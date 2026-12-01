package com.example.marle.data

import io.kotest.matchers.string.shouldContain
import org.junit.Test
import java.io.File

class TaskDeadlineFieldTest {

    private val taskEntity = File("src/main/java/com/example/marle/data/Task.kt").readText()
    private val database = File("src/main/java/com/example/marle/data/FinanceDatabase.kt")
        .readText().replace(Regex("\\s+"), " ")

    @Test
    fun `task entity stores deadline as nullable epoch day`() {
        taskEntity shouldContain "val deadlineEpochDay: Long? = null"
    }

    @Test
    fun `database 29 has registered migration adding nullable task deadline`() {
        database shouldContain "version = 29"
        database shouldContain "MIGRATION_28_29 = object : Migration(28, 29)"
        database shouldContain "ALTER TABLE `tasks` ADD COLUMN `deadlineEpochDay` INTEGER"
        database shouldContain "MIGRATION_27_28, MIGRATION_28_29"
    }
}
