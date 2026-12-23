package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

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
        composeRule.onNodeWithText("Continue").performClick()
        isBusy = true
        composeRule.onNodeWithText("Continue").performClick()
        assertThat(clicks).isEqualTo(1)
    }

    @Test
    fun `the top bar has a back button only with a back action`() {
        var onBack by mutableStateOf<(() -> Unit)?>(null)
        composeRule.setContent {
            EasyPickTheme { EasyPickTopBar(title = "Title", onBack = onBack, backDescription = "Back") }
        }
        composeRule.onNodeWithContentDescription("Back").assertDoesNotExist()
        var backs = 0
        onBack = { backs++ }
        composeRule.onNodeWithContentDescription("Back").performClick()
        assertThat(backs).isEqualTo(1)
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
    }
}
