package com.example.marle.goals

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.io.File

class GoalEditTitleTest {

    @Test
    fun `edit goal ru title matches approved figma frame`() {
        // Тест читает ресурс модуля :feature:goals, поэтому путь ищем от корня
        // репозитория и от каталога модуля app — cwd зависит от раннера.
        val strings = sequenceOf(
            File("../feature/goals/src/main/res/values/strings.xml"),
            File("feature/goals/src/main/res/values/strings.xml")
        )
            .firstOrNull { it.isFile }
            ?: error("strings.xml модуля :feature:goals не найден (cwd=${File(".").absolutePath})")

        val value = Regex("""<string\s+name="goal_edit_title"\s*>([^<]*)</string>""")
            .find(strings.readText())
            ?.groupValues?.get(1)
            ?: error("goal_edit_title не найден в ${strings.absolutePath}")

        value shouldBe "Изменить цель"
    }
}
