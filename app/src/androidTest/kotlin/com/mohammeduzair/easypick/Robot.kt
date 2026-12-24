package com.mohammeduzair.easypick

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkQuery
import androidx.work.testing.WorkManagerTestInitHelper

private const val TIMEOUT_MILLIS = 10_000L

/** What a journey does on screen. It waits for what it needs and never sleeps. */
internal class Robot(
    private val composeRule: ComposeTestRule,
    private val context: Context,
) {
    fun text(
        @StringRes id: Int,
        vararg args: Any,
    ): String = context.getString(id, *args)

    fun waitFor(text: String) {
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    fun click(text: String) {
        val target = hasText(text) and hasClickAction()
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodes(target).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(target).onFirst().performClick()
    }

    /** Waits until work is queued, then lets all of it run as if the network had returned. */
    fun runQueuedWork() {
        composeRule.waitUntil(TIMEOUT_MILLIS) { queuedWork().isNotEmpty() }
        val driver = checkNotNull(WorkManagerTestInitHelper.getTestDriver(context))
        queuedWork().forEach { driver.setAllConstraintsMet(it.id) }
    }

    private fun queuedWork(): List<WorkInfo> =
        WorkManager.getInstance(context).getWorkInfos(WorkQuery.fromStates(WorkInfo.State.ENQUEUED)).get()
}
