package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.testing.assertAccessible
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class ComponentBehaviourTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a busy button ignores taps`() {
        var clicks = 0
        var isBusy by mutableStateOf(false)
        composeRule.setContent {
            EasyPickTheme { PrimaryButton(text = "Continue", onClick = { clicks++ }, isBusy = isBusy) }
        }
        composeRule.assertAccessible()
        composeRule.onNodeWithText("Continue").performClick()
        isBusy = true
        composeRule.onNodeWithText("Continue").performClick()
        assertThat(clicks).isEqualTo(1)
        composeRule.assertAccessible()
    }

    @Test
    fun `the top bar has a back button only with a back action`() {
        var onBack by mutableStateOf<(() -> Unit)?>(null)
        composeRule.setContent {
            EasyPickTheme { EasyPickTopBar(title = "Title", onBack = onBack, backDescription = "Back") }
        }
        composeRule.onNodeWithContentDescription("Back").assertDoesNotExist()
        composeRule.assertAccessible()
        var backs = 0
        onBack = { backs++ }
        composeRule.onNodeWithContentDescription("Back").performClick()
        assertThat(backs).isEqualTo(1)
        composeRule.assertAccessible()
    }

    @Test
    fun `the search field reports typing and submit`() {
        val queries = mutableListOf<String>()
        var submits = 0
        composeRule.setContent {
            EasyPickTheme {
                SearchField(query = "", actions = SearchActions({ queries += it }, { submits++ }), label = "Search")
            }
        }
        composeRule.onNode(hasSetTextAction()).performTextInput("north")
        composeRule.onNode(hasSetTextAction()).performImeAction()
        assertThat(queries).containsExactly("north")
        assertThat(submits).isEqualTo(1)
        composeRule.assertAccessible()
    }

    @Test
    fun `a late echo of an older query keeps the newer text`() {
        var query by mutableStateOf("")
        composeRule.setContent {
            EasyPickTheme { SearchField(query = query, actions = SearchActions({}, {}), label = "Search") }
        }
        composeRule.onNode(hasSetTextAction()).performTextInput("a")
        composeRule.waitForIdle()
        composeRule.onNode(hasSetTextAction()).performTextInput("b")
        composeRule.waitForIdle()
        query = "a"
        composeRule.onNode(hasSetTextAction()).assertTextContains("ab")
        composeRule.assertAccessible()
    }

    @Test
    fun `a query set by the caller replaces the text`() {
        var query by mutableStateOf("north")
        composeRule.setContent {
            EasyPickTheme { SearchField(query = query, actions = SearchActions({}, {}), label = "Search") }
        }
        query = ""
        composeRule.waitForIdle()
        composeRule.onNode(hasSetTextAction()).assertTextContains("")
        query = "harbour"
        composeRule.onNode(hasSetTextAction()).assertTextContains("harbour")
        composeRule.assertAccessible()
    }

    @Test
    fun `a spoken row is one node that can still be clicked`() {
        var clicks = 0
        composeRule.setContent {
            EasyPickTheme {
                val target = EasyPickTheme.spacing.touchTarget
                val row =
                    Modifier
                        .sizeIn(minWidth = target, minHeight = target)
                        .clickable(role = Role.Button) { clicks++ }
                Column(row.spokenRow("Route 129, open")) {
                    Text("129", Modifier.clearAndSetSemantics {})
                    Text("Open", Modifier.clearAndSetSemantics {})
                }
            }
        }
        composeRule
            .onNodeWithContentDescription("Route 129, open")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        composeRule.onNodeWithText("Open").assertDoesNotExist()
        assertThat(clicks).isEqualTo(1)
        composeRule.assertAccessible()
    }

    @Test
    fun `a dialog is announced by its title`() {
        composeRule.setContent {
            EasyPickTheme {
                EasyPickDialog(
                    text = DialogText("Discard changes?", "Your changes are not saved.", "Discard", "Cancel"),
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }
        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Discard changes?"))
            .assertExists()
        composeRule.assertAccessible()
    }

    @Test
    fun `loading is announced politely`() {
        composeRule.setContent { EasyPickTheme { LoadingState(text = "Loading") } }
        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assertExists()
        composeRule.assertAccessible()
    }

    @Test
    fun `the filter button says how many filters are active`() {
        var count by mutableIntStateOf(0)
        composeRule.setContent {
            EasyPickTheme { FilterButton(activeCount = count, onClick = {}, contentDescription = "Filter") }
        }
        composeRule.onNodeWithContentDescription("Filter").assertExists()
        composeRule.assertAccessible()

        count = 2

        composeRule.onNodeWithContentDescription("Filter, Active filters: 2").assertExists()
        composeRule.onNodeWithText("2").assertDoesNotExist()
        composeRule.assertAccessible()
    }

    @Test
    @Config(qualifiers = "+ar")
    fun `the active filters are said in Arabic`() {
        composeRule.setContent {
            EasyPickTheme { FilterButton(activeCount = 3, onClick = {}, contentDescription = "التصفية") }
        }

        composeRule.onNodeWithContentDescription("التصفية، عوامل التصفية المفعّلة:", substring = true).assertExists()
        composeRule.assertAccessible()
    }
}
