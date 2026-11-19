package com.example.marle.core.ui.components.crop

import io.kotest.matchers.shouldBe
import org.junit.Test

class CropGeometryTest {

    @Test
    fun `initial rect is centered square for landscape image`() {
        initialCropRect(2000, 1000) shouldBe CropRect(left = 500f, top = 0f, side = 1000f)
    }

    @Test
    fun `initial rect is centered square for portrait image`() {
        initialCropRect(1000, 2000) shouldBe CropRect(left = 0f, top = 500f, side = 1000f)
    }

    @Test
    fun `clamping keeps square inside image`() {
        clampCropRect(CropRect(left = -300f, top = 900f, side = 600f), width = 1000, height = 1000) shouldBe
            CropRect(left = 0f, top = 400f, side = 600f)
    }

    @Test
    fun `clamping shrinks oversized square to short side without recentring`() {
        clampCropRect(CropRect(left = 100f, top = 100f, side = 1500f), width = 2000, height = 1000) shouldBe
            CropRect(left = 100f, top = 0f, side = 1000f)
    }

    @Test
    fun `clamping grows undersized square to minimum`() {
        clampCropRect(CropRect(left = 400f, top = 400f, side = 100f), width = 2000, height = 2000) shouldBe
            CropRect(left = 400f, top = 400f, side = 512f)
    }

    @Test
    fun `pan moves rect by screen delta divided by view scale`() {
        panCropRect(
            rect = CropRect(left = 1000f, top = 500f, side = 1000f),
            dx = -100f,
            dy = 100f,
            scale = 2f,
            width = 3000,
            height = 2000
        ) shouldBe CropRect(left = 1050f, top = 450f, side = 1000f)
    }

    @Test
    fun `pan clamps inside image`() {
        panCropRect(
            rect = CropRect(left = 1000f, top = 500f, side = 1000f),
            dx = 4000f,
            dy = -4000f,
            scale = 2f,
            width = 3000,
            height = 2000
        ) shouldBe CropRect(left = 0f, top = 1000f, side = 1000f)
    }

    @Test
    fun `zoom in shrinks square around its center`() {
        zoomCropRect(
            rect = CropRect(left = 500f, top = 0f, side = 2000f),
            factor = 2f,
            width = 3000,
            height = 2000
        ) shouldBe CropRect(left = 1000f, top = 500f, side = 1000f)
    }

    @Test
    fun `zoom out stops at image short side`() {
        zoomCropRect(
            rect = CropRect(left = 1000f, top = 500f, side = 1000f),
            factor = 0.5f,
            width = 3000,
            height = 2000
        ) shouldBe CropRect(left = 500f, top = 0f, side = 2000f)
    }

    @Test
    fun `zoom in stops at minimum side keeping center`() {
        zoomCropRect(
            rect = CropRect(left = 1000f, top = 500f, side = 1000f),
            factor = 100f,
            width = 3000,
            height = 2000
        ) shouldBe CropRect(left = 1244f, top = 744f, side = 512f)
    }

    @Test
    fun `invalid zoom factor leaves rect unchanged`() {
        val rect = CropRect(left = 1000f, top = 500f, side = 1000f)
        zoomCropRect(rect, factor = 0f, width = 3000, height = 2000) shouldBe rect
        zoomCropRect(rect, factor = Float.NaN, width = 3000, height = 2000) shouldBe rect
    }

    @Test
    fun `small image cannot be zoomed below its short side`() {
        val rect = initialCropRect(512, 384)
        zoomCropRect(rect, factor = 4f, width = 512, height = 384) shouldBe rect
    }

    @Test
    fun `view scale maps crop side to viewport side`() {
        viewScale(CropRect(left = 0f, top = 0f, side = 1000f), viewSide = 500f) shouldBe 0.5f
    }
}
