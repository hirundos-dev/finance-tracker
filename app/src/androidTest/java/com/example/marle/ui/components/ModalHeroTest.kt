package com.example.marle.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs
import com.example.marle.core.ui.components.ModalHero
import com.example.marle.core.ui.components.ModalCard

/**
 * Hero-слот [ModalCard] — контейнер 120.dp **без** `contentAlignment`, то есть
 * содержимое прижато к левому верхнему углу. Центрирование задаёт сам [ModalHero],
 * поэтому тесты гоняют его в контейнере ровно того же размера.
 *
 * Проверяется не только факт отрисовки, но и то, ради чего [ModalHero] выделен
 * в отдельный компонент: круг отцентрован и окрашен переданными цветами.
 */
class ModalHeroTest {

    @get:Rule
    val rule = createComposeRule()

    private fun setHeroSlotContent(content: @Composable () -> Unit) {
        rule.setContent {
            MarleTheme {
                Box(modifier = Modifier.size(120.dp).testTag(SLOT_TAG)) { content() }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun hero_is_centered_in_hero_slot() {
        setHeroSlotContent {
            ModalHero(imageVector = Icons.Default.Delete, contentDescription = "hero")
        }

        assertCentered(
            slot = rule.onNodeWithTag(SLOT_TAG).getBoundsInRoot(),
            hero = rule.onNodeWithContentDescription("hero").getBoundsInRoot()
        )
    }

    @Test
    fun hero_circle_uses_brand_colors_by_default() {
        var soft = Color.Unspecified
        var tint = Color.Unspecified
        setHeroSlotContent {
            soft = FinanceTheme.colors.brandSoft
            tint = FinanceTheme.colors.brandDefault
            ModalHero(imageVector = Icons.Default.Delete, contentDescription = "hero")
        }

        // `captureToImage()` узла возвращает весь корень композиции, поэтому координаты
        // считаем от bounds иконки: её центр совпадает с центром круга, dp→px через density.
        val shot = rule.onRoot().captureToImage().toPixelMap()
        val density = rule.density.density
        val icon = rule.onNodeWithContentDescription("hero").getBoundsInRoot()
        val cx = ((icon.left + icon.right) / 2).value * density
        val cy = ((icon.top + icon.bottom) / 2).value * density

        // 30.dp влево от центра: внутри круга (радиус 36.dp), вне иконки (радиус 12.dp).
        assertClose("circle background", soft, shot[(cx - 30f * density).toInt(), cy.toInt()])

        // Глиф иконки: в квадрате иконки должен найтись пиксель цвета тинта.
        var tintFound = false
        for (y in (icon.top.value * density).toInt() until (icon.bottom.value * density).toInt()) {
            for (x in (icon.left.value * density).toInt() until (icon.right.value * density).toInt()) {
                if (close(shot[x, y], tint)) tintFound = true
            }
        }
        assertTrue("icon tint $tint not found inside icon box", tintFound)

        // 42.dp от центра — за кругом (радиус 36.dp), но внутри слота 120.dp — фон.
        val outside = shot[(cx - 42f * density).toInt(), cy.toInt()]
        assertTrue("outside circle should not be $soft but is $outside", !close(outside, soft))
    }

    @Test
    fun decorative_hero_is_absent_from_accessibility_tree() {
        setHeroSlotContent {
            ModalHero(imageVector = Icons.Default.Backup, modifier = Modifier.testTag("hero"))
        }

        // Узел существует, но без contentDescription: у модалки уже есть
        // заголовок, и TalkBack озвучил бы декоративную иконку лишний раз.
        rule.onNodeWithTag("hero").assertIsDisplayed()
        rule.onNodeWithContentDescription("hero").assertDoesNotExist()
    }

    @Test
    fun accepts_custom_size() {
        setHeroSlotContent {
            ModalHero(
                imageVector = Icons.Default.Delete,
                contentDescription = "hero",
                size = 48.dp
            )
        }

        val slot = rule.onNodeWithTag(SLOT_TAG).getBoundsInRoot()
        val hero = rule.onNodeWithContentDescription("hero").getBoundsInRoot()

        assertCentered(slot, hero)
        // 48.dp — четверть контейнера, иконка 24.dp — половина этого круга.
        val slotSize = (slot.right - slot.left).value
        val heroSize = (hero.right - hero.left).value
        assertTrue(
            "hero $heroSize should not exceed a quarter of slot $slotSize",
            heroSize <= slotSize / 4 + 1f
        )
    }

    private fun assertCentered(slot: DpRect, hero: DpRect, tolerance: Float = 1f) {
        val slotCx = ((slot.left + slot.right) / 2).value
        val heroCx = ((hero.left + hero.right) / 2).value
        val slotCy = ((slot.top + slot.bottom) / 2).value
        val heroCy = ((hero.top + hero.bottom) / 2).value
        assertTrue("x center: slot $slotCx vs hero $heroCx", abs(slotCx - heroCx) <= tolerance)
        assertTrue("y center: slot $slotCy vs hero $heroCy", abs(slotCy - heroCy) <= tolerance)
    }

    private fun close(actual: Color, expected: Color, tolerance: Int = 8): Boolean =
        abs(actual.red - expected.red) * 255 < tolerance &&
            abs(actual.green - expected.green) * 255 < tolerance &&
            abs(actual.blue - expected.blue) * 255 < tolerance

    private fun assertClose(what: String, expected: Color, actual: Color) {
        assertTrue("$what: expected $expected but was $actual", close(actual, expected))
    }

    private companion object {
        const val SLOT_TAG = "hero-slot"
    }
}