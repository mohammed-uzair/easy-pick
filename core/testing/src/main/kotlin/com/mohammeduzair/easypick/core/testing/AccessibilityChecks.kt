package com.mohammeduzair.easypick.core.testing

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.unit.dp

private val minimumTarget = 48.dp

/**
 * Fails when a control on screen now, in dialogs and sheets too, has no label or is laid out smaller
 * than 48 dp. It checks nothing else, such as contrast or reading order.
 * Call it once for each state a test builds.
 */
fun ComposeContentTestRule.assertAccessible() {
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

/**
 * Measures the layout, because touch bounds are always padded to the minimum. A node that is partly
 * scrolled out of sight is left out.
 */
private fun SemanticsNode.isTooSmall(): Boolean {
    val visible = boundsInRoot
    if (visible.width < size.width - 1 || visible.height < size.height - 1) return false
    val minimum = with(layoutInfo.density) { minimumTarget.toPx() } - 1
    return layoutInfo.width < minimum || layoutInfo.height < minimum
}
