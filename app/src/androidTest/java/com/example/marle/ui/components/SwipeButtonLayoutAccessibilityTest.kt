package com.example.marle.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.marle.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import com.example.marle.core.ui.R as CoreUiR
import com.example.marle.core.ui.components.SwipeButtonLayoutBase

@OptIn(ExperimentalTestApi::class)
class SwipeButtonLayoutAccessibilityTest {

    @get:Rule
    val rule = createComposeRule()

    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun rowMatcher() = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    @Test
    fun row_exposes_customEditDeleteActions() {
        var edited = false
        var deleted = false

        rule.setContent {
            SwipeButtonLayoutBase(
                swipeKey = "test",
                onEdit = { edited = true },
                onDelete = { deleted = true }
            ) {
                Box(Modifier.fillMaxWidth().height(48.dp))
            }
        }

        val editLabel = context.getString(CoreUiR.string.change)
        val deleteLabel = context.getString(CoreUiR.string.delete)

        val row = rule.onNode(rowMatcher())
        val actions = row.fetchSemanticsNode().config[SemanticsActions.CustomActions]

        assertEquals(listOf(editLabel, deleteLabel), actions.map { it.label })

        row.performCustomAccessibilityActionWithLabel(editLabel)
        assertTrue(edited)

        row.performCustomAccessibilityActionWithLabel(deleteLabel)
        assertTrue(deleted)
    }

    @Test
    fun row_exposes_onlyEditAction_whenDeleteDisabled() {
        var edited = false

        rule.setContent {
            SwipeButtonLayoutBase(
                onEdit = { edited = true },
                onDelete = null
            ) {
                Box(Modifier.fillMaxWidth().height(48.dp))
            }
        }

        val editLabel = context.getString(CoreUiR.string.change)

        val row = rule.onNode(rowMatcher())
        val actions = row.fetchSemanticsNode().config[SemanticsActions.CustomActions]

        assertEquals(1, actions.size)
        assertEquals(editLabel, actions[0].label)

        row.performCustomAccessibilityActionWithLabel(editLabel)
        assertTrue(edited)
    }

    @Test
    fun hidden_action_buttons_not_in_a11y_tree() {
        rule.setContent {
            SwipeButtonLayoutBase(
                onEdit = {},
                onDelete = {}
            ) {
                Box(Modifier.fillMaxWidth().height(48.dp))
            }
        }

        val editLabel = context.getString(CoreUiR.string.change)
        val deleteLabel = context.getString(CoreUiR.string.delete)

        rule.onAllNodesWithContentDescription(editLabel).assertCountEquals(0)
        rule.onAllNodesWithContentDescription(deleteLabel).assertCountEquals(0)
    }
}