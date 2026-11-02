package com.example.marle.utils

import io.kotest.matchers.shouldBe
import org.junit.Test
import com.example.marle.core.common.LauncherIconState

class LauncherIconStateTest {

    @Test
    fun `no transactions in month is DEFAULT`() {
        LauncherIconState.fromSummary(0L, 0L) shouldBe LauncherIconState.DEFAULT
    }

    @Test
    fun `negative delta is SAD`() {
        LauncherIconState.fromSummary(10_000L, 10_001L) shouldBe LauncherIconState.SAD
    }

    @Test
    fun `large negative delta is SAD`() {
        LauncherIconState.fromSummary(0L, 9_999_900L) shouldBe LauncherIconState.SAD
    }

    @Test
    fun `zero delta with transactions is NORM`() {
        LauncherIconState.fromSummary(50_000L, 50_000L) shouldBe LauncherIconState.NORM
    }

    @Test
    fun `small positive delta is NORM`() {
        LauncherIconState.fromSummary(100_000L, 90_000L) shouldBe LauncherIconState.NORM
    }

    @Test
    fun `delta at upper boundary is NORM`() {
        LauncherIconState.fromSummary(1_500_000L, 0L) shouldBe LauncherIconState.NORM
    }

    @Test
    fun `delta just above boundary is HAPPY`() {
        LauncherIconState.fromSummary(1_500_001L, 0L) shouldBe LauncherIconState.HAPPY
    }

    @Test
    fun `large positive delta is HAPPY`() {
        LauncherIconState.fromSummary(9_999_900L, 0L) shouldBe LauncherIconState.HAPPY
    }
}
