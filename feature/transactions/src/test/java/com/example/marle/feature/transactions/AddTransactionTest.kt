package com.example.marle.feature.transactions

import com.example.marle.core.common.toMinorUnits
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.Test

class AddTransactionTest {

    @Test
    fun `add transaction wires add-category chip after category chips`() {
        val source = java.io.File("src/main/java/com/example/marle/feature/transactions/AddTransaction.kt").readText()
        val content = source.substring(source.indexOf("private fun AddTransactionContent("))
        val signature = content.substringBefore("{")

        signature shouldContain "onAddCategory: () -> Unit"
        (content.indexOf("AddCategoryChip") > content.indexOf("ChipFlow(")) shouldBe true
    }

    // ---- evaluateExpression ----

    @Test
    fun `simple addition`() {
        evaluateExpression("2+3") shouldBe 5.0
    }

    @Test
    fun `multiplication has higher precedence than addition`() {
        evaluateExpression("3+2*2") shouldBe 7.0
    }

    @Test
    fun `division`() {
        evaluateExpression("10/4") shouldBe 2.5
    }

    @Test
    fun `comma decimal point`() {
        evaluateExpression("1,5+1") shouldBe 2.5
    }

    @Test
    fun `dot decimal point`() {
        evaluateExpression("2.5*4") shouldBe 10.0
    }

    @Test
    fun `division by zero returns null`() {
        evaluateExpression("5/0").shouldBeNull()
    }

    @Test
    fun `leading minus`() {
        evaluateExpression("-3+5") shouldBe 2.0
    }

    @Test
    fun `whitespace is ignored`() {
        evaluateExpression("12 + 3 ") shouldBe 15.0
    }

    @Test
    fun `empty expression returns null`() {
        evaluateExpression("").shouldBeNull()
    }

    @Test
    fun `non arithmetic input returns null`() {
        evaluateExpression("abc").shouldBeNull()
    }

    @Test
    fun `trailing operator returns null`() {
        evaluateExpression("5*").shouldBeNull()
    }

    @Test
    fun `expression result converts to minor units`() {
        evaluateExpression("100/3")!!.toMinorUnits() shouldBe 3333L
    }

    // ---- parseInputWithMath ----

    @Test
    fun `math expression with comment splits into result and comment`() {
        parseInputWithMath("12+3 обед") shouldBe (15.0 to "обед")
    }

    @Test
    fun `bare number leaves empty comment`() {
        parseInputWithMath("45") shouldBe (45.0 to "")
    }

    @Test
    fun `non math input returns null result and keeps text`() {
        parseInputWithMath("быстро") shouldBe (null to "быстро")
    }

    @Test
    fun `decimal amount with comment`() {
        parseInputWithMath("12.5 кофе и выпечка") shouldBe (12.5 to "кофе и выпечка")
    }
}