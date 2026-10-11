package com.example.marle.data

import io.kotest.matchers.shouldBe
import org.junit.Test

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun `fromTransactionType stores enum name`() {
        converters.fromTransactionType(TransactionType.INCOME) shouldBe "INCOME"
        converters.fromTransactionType(TransactionType.EXPENSE) shouldBe "EXPENSE"
    }

    @Test
    fun `toTransactionType restores known names`() {
        converters.toTransactionType("INCOME") shouldBe TransactionType.INCOME
        converters.toTransactionType("EXPENSE") shouldBe TransactionType.EXPENSE
    }

    @Test
    fun `toTransactionType falls back to expense for unknown value`() {
        converters.toTransactionType("UNKNOWN") shouldBe TransactionType.EXPENSE
    }

    @Test
    fun `toTransactionType falls back to expense for empty string`() {
        converters.toTransactionType("") shouldBe TransactionType.EXPENSE
    }
}