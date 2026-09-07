package com.example.financetrackercompose.ui.components

import io.kotest.matchers.shouldBe
import org.junit.Test

class FaceDownDetectorTest {

    @Test
    fun `shows state while z stays above hide threshold`() {
        FaceDownDetector.nextHidden(z = -5f, currentlyHidden = false) shouldBe false
        FaceDownDetector.nextHidden(z = -7f, currentlyHidden = false) shouldBe false
        FaceDownDetector.nextHidden(z = 0f, currentlyHidden = false) shouldBe false
        FaceDownDetector.nextHidden(z = 9.8f, currentlyHidden = false) shouldBe false
    }

    @Test
    fun `hides when z drops below threshold`() {
        FaceDownDetector.nextHidden(z = -8.5f, currentlyHidden = false) shouldBe true
        FaceDownDetector.nextHidden(z = -20f, currentlyHidden = false) shouldBe true
    }

    @Test
    fun `stays hidden until z returns above show threshold`() {
        FaceDownDetector.nextHidden(z = -7f, currentlyHidden = true) shouldBe true
        FaceDownDetector.nextHidden(z = -6.1f, currentlyHidden = true) shouldBe true
        FaceDownDetector.nextHidden(z = -6f, currentlyHidden = true) shouldBe false
    }

    @Test
    fun `shows again only after z passes show threshold`() {
        FaceDownDetector.nextHidden(z = -5f, currentlyHidden = true) shouldBe false
        FaceDownDetector.nextHidden(z = 5f, currentlyHidden = true) shouldBe false
    }

    @Test
    fun `hysteresis prevents flickering near threshold`() {
        FaceDownDetector.nextHidden(z = -8.5f, currentlyHidden = false) shouldBe true
        FaceDownDetector.nextHidden(z = -7f, currentlyHidden = true) shouldBe true
        FaceDownDetector.nextHidden(z = -5f, currentlyHidden = true) shouldBe false
        FaceDownDetector.nextHidden(z = -7f, currentlyHidden = false) shouldBe false
    }
}