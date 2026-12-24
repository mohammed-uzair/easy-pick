package com.mohammeduzair.easypick.core.testing

import android.os.Build
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.compose.ui.unit.dp

private val minimumTarget = 48.dp

/**
 * Fails when what is on screen now, dialogs and sheets included, has an accessibility problem.
 * Call it once for each state a test builds.
 *
 * Runs the platform checks, which Robolectric supports only in part, and then asserts that every
 * control has a label and a large enough touch target.
 */
fun ComposeContentTestRule.assertAccessible() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        enableAccessibilityChecks()
        onAllNodes(isRoot()).tryPerformAccessibilityChecks()
    }
    assertControlsAreLabelledAndLargeEnough()
}

private fun ComposeContentTestRule.assertControlsAreLabelledAndLargeEnough() {
    val isControl =
        hasClickAction() or
            SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick) or
            isToggleable() or
            isSelectable() or
            hasSetTextAction()
    val problems =
        onAllNodes(isControl)
            .fetchSemanticsNodes(atLeastOneRootRequired = false)
            .filterNot { it.isHidden() }
            .flatMap { node ->
                listOfNotNull(
                    "no label".takeUnless { node.hasLabel() },
                    "touch target under $minimumTarget".takeIf { node.isTooSmall() },
                ).map { "$it: node at ${node.boundsInRoot} ${node.config}" }
            }
    if (problems.isNotEmpty()) throw AssertionError(problems.joinToString("\n"))
}

private fun SemanticsNode.isHidden() = SemanticsProperties.HideFromAccessibility in config

private fun SemanticsNode.hasLabel(): Boolean {
    val descriptions = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    val texts = config.getOrNull(SemanticsProperties.Text).orEmpty()
    return descriptions.any { it.isNotBlank() } || texts.any { it.isNotBlank() }
}

/** A node that is partly scrolled out of sight is left out: its visible size says nothing. */
private fun SemanticsNode.isTooSmall(): Boolean {
    val visible = boundsInRoot
    if (visible.width < size.width - 1 || visible.height < size.height - 1) return false
    val minimum = with(layoutInfo.density) { minimumTarget.toPx() } - 1
    return touchBoundsInRoot.width < minimum || touchBoundsInRoot.height < minimum
}
