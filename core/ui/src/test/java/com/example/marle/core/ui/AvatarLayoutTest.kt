package com.example.marle.core.ui

import io.kotest.matchers.shouldBe
import org.junit.Test

class AvatarLayoutTest {

    @Test
    fun `bank stack width accounts for the overlap`() {
        bankStackWidthPx(count = 3, avatarPx = 20, overlapPx = 8) shouldBe 44
    }

    @Test
    fun `bank stack width returns zero for an empty stack`() {
        bankStackWidthPx(count = 0, avatarPx = 20, overlapPx = 8) shouldBe 0
    }

    @Test
    fun `avatar overflow count hides everything that does not fit`() {
        avatarOverflowCount(total = 5, max = 4) shouldBe 1
        avatarOverflowCount(total = 4, max = 4) shouldBe 0
        avatarOverflowCount(total = 0, max = 4) shouldBe 0
    }

    @Test
    fun `avatar row shows everything when it fits without a badge`() {
        buildAvatarRowLayout(total = 3, maxSlots = 9) shouldBe AvatarRowLayout(visible = 3, overflow = 0)
        buildAvatarRowLayout(total = 9, maxSlots = 9) shouldBe AvatarRowLayout(visible = 9, overflow = 0)
    }

    @Test
    fun `avatar row gives one slot to the badge on overflow`() {
        buildAvatarRowLayout(total = 10, maxSlots = 9) shouldBe AvatarRowLayout(visible = 8, overflow = 2)
        buildAvatarRowLayout(total = 11, maxSlots = 9) shouldBe AvatarRowLayout(visible = 8, overflow = 3)
    }

    @Test
    fun `avatar row handles an empty list and a degenerate limit`() {
        buildAvatarRowLayout(total = 0, maxSlots = 9) shouldBe AvatarRowLayout(visible = 0, overflow = 0)
        buildAvatarRowLayout(total = 5, maxSlots = 0) shouldBe AvatarRowLayout(visible = 0, overflow = 5)
    }
}
