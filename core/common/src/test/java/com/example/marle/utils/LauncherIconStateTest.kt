package com.example.marle.utils

import io.kotest.matchers.shouldBe
import org.junit.Test
import com.example.marle.core.common.LauncherIconState

class LauncherIconStateTest {

    @Test
    fun `no transactions in month is DEFAULT`() {
        LauncherIconState.fromSummary(0.0, 0.0) shouldBe LauncherIconState.DEFAULT
    }

    @Test
    fun `negative delta is SAD`() {
        LauncherIconState.fromSummary(100.0, 100.01) shouldBe LauncherIconState.SAD
    }

    @Test
    fun `large negative delta is SAD`() {
        LauncherIconState.fromSummary(0.0, 99999.0) shouldBe LauncherIconState.SAD
    }

    @Test
    fun `zero delta with transactions is NORM`() {
        LauncherIconState.fromSummary(500.0, 500.0) shouldBe LauncherIconState.NORM
    }

    @Test
    fun `small positive delta is NORM`() {
        LauncherIconState.fromSummary(1000.0, 900.0) shouldBe LauncherIconState.NORM
    }

    @Test
    fun `delta at upper boundary is NORM`() {
        LauncherIconState.fromSummary(15000.0, 0.0) shouldBe LauncherIconState.NORM
    }

    @Test
    fun `delta just above boundary is HAPPY`() {
        LauncherIconState.fromSummary(15000.01, 0.0) shouldBe LauncherIconState.HAPPY
    }

    @Test
    fun `large positive delta is HAPPY`() {
        LauncherIconState.fromSummary(99999.0, 0.0) shouldBe LauncherIconState.HAPPY
    }
}