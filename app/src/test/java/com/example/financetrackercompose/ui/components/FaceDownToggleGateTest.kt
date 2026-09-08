package com.example.financetrackercompose.ui.components

import io.kotest.matchers.shouldBe
import org.junit.Test

class FaceDownToggleGateTest {

    @Test
    fun `first reading sets baseline and does not toggle even when face down`() {
        val gate = FaceDownToggleGate()
        gate.onGravity(-10f) shouldBe false
    }

    @Test
    fun `returns true once per new face-down edge`() {
        val gate = FaceDownToggleGate()
        gate.onGravity(0f) shouldBe false
        gate.onGravity(-10f) shouldBe true
        gate.onGravity(-10f) shouldBe false
        gate.onGravity(0f) shouldBe false
        gate.onGravity(-10f) shouldBe true
        gate.onGravity(4f) shouldBe false
        gate.onGravity(-10f) shouldBe true
    }

    @Test
    fun `hysteresis prevents toggles on boundary jitter`() {
        val gate = FaceDownToggleGate()
        gate.onGravity(0f) shouldBe false
        gate.onGravity(-9f) shouldBe true
        gate.onGravity(-7f) shouldBe false
        gate.onGravity(-9f) shouldBe false
        gate.onGravity(-5f) shouldBe false
        gate.onGravity(-9f) shouldBe true
    }

    @Test
    fun `reset clears state so next reading is baseline without toggle`() {
        val gate = FaceDownToggleGate()
        gate.onGravity(-10f) shouldBe false
        gate.onGravity(0f) shouldBe false
        gate.reset()
        gate.onGravity(-10f) shouldBe false
    }
}