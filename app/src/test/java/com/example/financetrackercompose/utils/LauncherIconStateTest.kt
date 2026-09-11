package com.example.financetrackercompose.utils

import io.kotest.matchers.shouldBe
import org.junit.Test

class LauncherIconStateTest {

    @Test
    fun `negative delta is SAD`() {
        LauncherIconState.fromDelta(-0.01) shouldBe LauncherIconState.SAD
    }

    @Test
    fun `large negative delta is SAD`() {
        LauncherIconState.fromDelta(-99999.0) shouldBe LauncherIconState.SAD
    }

    @Test
    fun `zero delta is NORM`() {
        LauncherIconState.fromDelta(0.0) shouldBe LauncherIconState.NORM
    }

    @Test
    fun `small positive delta is NORM`() {
        LauncherIconState.fromDelta(100.0) shouldBe LauncherIconState.NORM
    }

    @Test
    fun `delta at upper boundary is NORM`() {
        LauncherIconState.fromDelta(15000.0) shouldBe LauncherIconState.NORM
    }

    @Test
    fun `delta just above boundary is HAPPY`() {
        LauncherIconState.fromDelta(15000.01) shouldBe LauncherIconState.HAPPY
    }

    @Test
    fun `large positive delta is HAPPY`() {
        LauncherIconState.fromDelta(99999.0) shouldBe LauncherIconState.HAPPY
    }
}