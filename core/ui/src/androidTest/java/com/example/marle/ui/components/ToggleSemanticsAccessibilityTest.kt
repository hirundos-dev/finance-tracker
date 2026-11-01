package com.example.marle.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import com.example.marle.core.ui.components.Checkbox
import com.example.marle.core.ui.components.RadioButton
import com.example.marle.core.ui.components.Switch
import com.example.marle.core.ui.components.Chip
import com.example.marle.core.ui.components.ChipSelect

class ToggleSemanticsAccessibilityTest {

    @get:Rule
    val rule = createComposeRule()

    private fun roleMatcher(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    @Test
    fun switch_exposes_switchRole_and_checkedState() {
        rule.setContent {
            Switch(checked = true, onClick = {}, label = "Лейбл")
        }

        val node = rule.onNode(roleMatcher(Role.Switch)).fetchSemanticsNode()
        assertEquals(ToggleableState.On, node.config[SemanticsProperties.ToggleableState])
    }

    @Test
    fun switch_exposes_uncheckedState() {
        rule.setContent {
            Switch(checked = false, onClick = {}, label = "Лейбл")
        }

        val node = rule.onNode(roleMatcher(Role.Switch)).fetchSemanticsNode()
        assertEquals(ToggleableState.Off, node.config[SemanticsProperties.ToggleableState])
    }

    @Test
    fun checkbox_exposes_checkboxRole_and_checkedState() {
        rule.setContent {
            Checkbox(selected = true, onClick = {}, label = "Лейбл")
        }

        val node = rule.onNode(roleMatcher(Role.Checkbox)).fetchSemanticsNode()
        assertEquals(ToggleableState.On, node.config[SemanticsProperties.ToggleableState])
    }

    @Test
    fun radio_exposes_radioRole_and_selectedState() {
        rule.setContent {
            Column {
                RadioButton(selected = true, onClick = {}, label = "Радио A")
                RadioButton(selected = false, onClick = {}, label = "Радио B")
            }
        }

        val role = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
        val selectedNode = rule.onNode(role and SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
            .fetchSemanticsNode()
        val unselectedNode = rule.onNode(role and SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
            .fetchSemanticsNode()
        assertTrue(selectedNode.config[SemanticsProperties.Selected])
        assertTrue(!unselectedNode.config[SemanticsProperties.Selected])
    }

    @Test
    fun chip_exposes_checkboxRole_and_checkedState() {
        rule.setContent {
            Chip(text = "Продукты", selected = true, onClick = {})
        }

        val node = rule.onNode(roleMatcher(Role.Checkbox)).fetchSemanticsNode()
        assertEquals(ToggleableState.On, node.config[SemanticsProperties.ToggleableState])
    }

    @Test
    fun chip_reset_target_is_at_least_24dp() {
        rule.setContent {
            ChipSelect(text = "Продукты", selected = true, onClick = {}, onReset = {})
        }

        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val resetLabel = context.getString(com.example.marle.core.ui.R.string.reset)
        val node = rule.onNode(hasContentDescription(resetLabel)).fetchSemanticsNode()
        val minPx = (24 * context.resources.displayMetrics.density).toInt()
        assertTrue(
            "reset target too small: ${node.size.width}x${node.size.height} px (need $minPx)",
            node.size.width >= minPx && node.size.height >= minPx
        )
    }
}