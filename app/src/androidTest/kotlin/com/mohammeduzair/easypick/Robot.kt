package com.mohammeduzair.easypick

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.mohammeduzair.easypick.core.designsystem.formattedDate
import kotlinx.datetime.LocalDate
import java.time.format.FormatStyle
import java.util.UUID

private const val TIMEOUT_MILLIS = 20_000L

/** What a journey does on screen. It waits for what it needs and never sleeps. */
internal class Robot(
    private val composeRule: ComposeTestRule,
    private val context: Context,
) {
    fun text(
        @StringRes id: Int,
        vararg args: Any,
    ): String = context.getString(id, *args)

    fun plural(
        @PluralsRes id: Int,
        quantity: Int,
        vararg args: Any,
    ): String = context.resources.getQuantityString(id, quantity, *args)

    /** [date] as the app writes it in the header of a screen. */
    fun fullDate(date: LocalDate): String =
        formattedDate(date, FormatStyle.FULL, context.resources.configuration.locales[0])

    fun waitFor(text: String) = waitFor(hasText(text))

    /** For something that closes: what was behind it is on screen all along. */
    fun waitUntilGone(text: String) {
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes(atLeastOneRootRequired = false).isEmpty()
        }
    }

    fun click(text: String) = click(hasText(text) and hasClickAction())

    /** For a row, which is one node with nothing but a spoken description. */
    fun clickDescribed(start: String) = click(hasContentDescription(start, substring = true) and hasClickAction())

    /** Scrolls the list until the row with exactly this spoken description is there. */
    fun scrollToDescribed(description: String) {
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            // Fails until the list is shown and has its rows.
            runCatching {
                composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasContentDescription(description))
            }.isSuccess
        }
    }

    fun type(
        label: String,
        value: String,
    ) {
        val field = hasText(label) and hasSetTextAction()
        waitFor(field)
        composeRule.onNode(field).performTextReplacement(value)
    }

    /** Presses the keyboard's action key in the field, which is how a typed value is taken. */
    fun submitField(label: String) {
        val field = hasText(label) and hasSetTextAction()
        waitFor(field)
        composeRule.onNode(field).performImeAction()
    }

    /** Like [click], for a button that may be below the visible part of a scrolling sheet. */
    fun scrollToAndClick(text: String) {
        val target = hasText(text) and hasClickAction()
        waitFor(target)
        composeRule.onNode(target).performScrollTo().performClick()
    }

    /** Closes the bottom sheet the way a screen reader does, which no open keyboard can intercept. */
    fun dismissSheet() {
        val sheet = SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss)
        waitFor(sheet)
        composeRule.onAllNodes(sheet).onFirst().performSemanticsAction(SemanticsActions.Dismiss)
        composeRule.waitUntil(TIMEOUT_MILLIS) { composeRule.onAllNodes(sheet).fetchSemanticsNodes().isEmpty() }
    }

    fun workIds(workName: String): Set<UUID> = work(workName).map { it.id }.toSet()

    /**
     * Waits for work that is none of [earlier]. A second submit replaces the finished first one later, and
     * [runQueuedWork] would take that one for it.
     */
    fun waitForNewWork(
        workName: String,
        earlier: Set<UUID>,
    ) {
        composeRule.waitUntil(TIMEOUT_MILLIS) { work(workName).any { it.id !in earlier } }
    }

    /** Waits until the submission is queued, then lets it run once and fail, so that it is queued again. */
    fun runQueuedWorkExpectingRetry(workName: String) {
        composeRule.waitUntil(TIMEOUT_MILLIS) { queued(workName).isNotEmpty() }
        queued(workName).forEach { allowToRun(it) }
        composeRule.waitUntil(TIMEOUT_MILLIS) { queued(workName).any { it.runAttemptCount > 0 } }
    }

    /** Waits until the submission is queued, then lets it run as if the network had returned. */
    fun runQueuedWork(workName: String) {
        composeRule.waitUntil(TIMEOUT_MILLIS) { work(workName).isNotEmpty() }
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            // Asked again each time: a retry that is still being scheduled would miss a single call.
            queued(workName).forEach { allowToRun(it) }
            work(workName).all { it.state == WorkInfo.State.SUCCEEDED }
        }
    }

    /** Waits until the submission is queued, then lets it run once and waits until it is sent or refused. */
    fun runQueuedWorkOnce(workName: String) {
        composeRule.waitUntil(TIMEOUT_MILLIS) { queued(workName).isNotEmpty() }
        queued(workName).forEach { allowToRun(it) }
        composeRule.waitUntil(TIMEOUT_MILLIS) { work(workName).all { it.state.isFinished } }
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            // A recreated activity, as after a change of language, has no screen for a moment.
            composeRule.onAllNodes(matcher).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
        }
    }

    private fun click(target: SemanticsMatcher) {
        waitFor(target)
        composeRule.onAllNodes(target).onFirst().performClick()
    }

    private fun allowToRun(work: WorkInfo) {
        checkNotNull(WorkManagerTestInitHelper.getTestDriver(context)).setAllConstraintsMet(work.id)
    }

    private fun work(name: String): List<WorkInfo> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork(name).get()

    private fun queued(name: String): List<WorkInfo> = work(name).filter { it.state == WorkInfo.State.ENQUEUED }
}
