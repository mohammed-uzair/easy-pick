package com.mohammeduzair.easypick.core.testing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccessibilityChecksTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a labelled button passes`() {
        composeRule.setContent { Button(onClick = {}) { Text("Send") } }

        composeRule.assertAccessible()
    }

    @Test
    fun `an icon button passes, because its layout is padded to the minimum`() {
        composeRule.setContent { IconButton(onClick = {}) { Text("x") } }

        composeRule.assertAccessible()
    }

    @Test
    fun `a control without a label fails`() {
        composeRule.setContent { Box(Modifier.size(64.dp).clickable {}) }

        assertFailsWith("no label")
    }

    @Test
    fun `a control smaller than the minimum fails`() {
        composeRule.setContent {
            Box(Modifier.size(24.dp).clickable {}.semantics { contentDescription = "Small" })
        }

        assertFailsWith("touch target under")
    }

    private fun assertFailsWith(problem: String) {
        val failure = runCatching { composeRule.assertAccessible() }.exceptionOrNull()

        assertThat(failure).isInstanceOf(AssertionError::class.java)
        assertThat(failure).hasMessageThat().contains(problem)
    }
}
