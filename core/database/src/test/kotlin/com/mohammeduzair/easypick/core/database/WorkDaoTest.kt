package com.mohammeduzair.easypick.core.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.seconds

@RunWith(AndroidJUnit4::class)
class WorkDaoTest : DatabaseTest() {
    private val yesterday = today.minus(1, DateTimeUnit.DAY)

    @Test
    fun `discard restores the status from before the first claim`() =
        runTest {
            routes.replaceAll(listOf(route(129, RouteStatus.PARTIALLY_SERVED)))
            work.claim(129, "101", today)
            work.claim(129, "101", today)
            picks.upsert(pick(129, 1, crates = 4))
            pending.upsert(submission(129, SubmissionState.FAILED))

            work.discard(129)

            assertThat(routes.find(129)).isEqualTo(route(129, RouteStatus.PARTIALLY_SERVED))
            assertThat(picks.forRoute(129)).isEmpty()
            assertThat(pending.find(129)).isNull()
        }

    @Test
    fun `discard of a claim without a known status removes the override`() =
        runTest {
            work.claim(129, "101", today)

            work.discard(129)

            assertThat(overrides.find(129)).isNull()
        }

    @Test
    fun `discard without a claim keeps the submitted status`() =
        runTest {
            routes.replaceAll(listOf(route(129)))
            work.completeSubmission(submission(129), RouteStatus.SERVED, emptyList())

            work.discard(129)

            assertThat(routes.find(129)).isEqualTo(route(129, RouteStatus.SERVED))
        }

    @Test
    fun `a completed submission moves the picks, frees the route and counts the paper`() =
        runTest {
            routes.replaceAll(listOf(route(129)))
            work.claim(129, "101", today)
            picks.upsert(pick(129, 1, crates = 4))
            picks.upsert(pick(140, 1, crates = 2))
            pending.upsert(submission(129))

            work.completeSubmission(submission(129), RouteStatus.PARTIALLY_SERVED, listOf(sentPick(129, 1, 4)))

            assertThat(routes.find(129)).isEqualTo(route(129, RouteStatus.PARTIALLY_SERVED))
            assertThat(overrides.find(129)?.statusBeforeClaim).isNull()
            assertThat(submitted.forRoute(129)).containsExactly(sentPick(129, 1, 4))
            assertThat(picks.forRoute(129)).isEmpty()
            assertThat(picks.forRoute(140)).containsExactly(pick(140, 1, crates = 2))
            assertThat(pending.find(129)).isNull()
            assertThat(papers.all()).containsExactly(SavedPaperEntity(today, 129, 1))
        }

    @Test
    fun `a completed submission keeps picks saved or changed while it was being sent`() =
        runTest {
            picks.upsert(pick(129, 1, crates = 4))
            picks.upsert(pick(129, 2, crates = 5))
            picks.upsert(pick(129, 3, crates = 6).copy(pieces = 1))
            picks.upsert(pick(129, 4, crates = 7))
            val sent = listOf(sentPick(129, 1, 4), sentPick(129, 2, 2), sentPick(129, 3, 6))

            work.completeSubmission(submission(129), RouteStatus.PARTIALLY_SERVED, sent)

            assertThat(picks.forRoute(129).map { it.productNumber }).containsExactly(2, 3, 4).inOrder()
        }

    @Test
    fun `a completed submission keeps a newer waiting submission of the route`() =
        runTest {
            val newer = submission(129).copy(createdAt = now + 1.seconds)
            pending.upsert(newer)

            work.completeSubmission(submission(129), RouteStatus.SERVED, emptyList())

            assertThat(pending.find(129)).isEqualTo(newer)
        }

    @Test
    fun `a new work day forgets old overrides and sent picks, but not of waiting routes`() =
        runTest {
            listOf(1, 2).forEach {
                work.claim(it, "101", yesterday)
                submitted.upsertAll(listOf(sentPick(it, 1, 1, date = yesterday)))
            }
            work.claim(3, "202", today)
            submitted.upsertAll(listOf(sentPick(3, 1, 1, depot = "202")))
            work.claim(4, "101", today)
            submitted.upsertAll(listOf(sentPick(4, 1, 1)))
            pending.upsert(submission(2))

            work.deleteOtherWorkDays("101", today)

            assertThat((1..4).filter { overrides.find(it) != null }).containsExactly(2, 4)
            assertThat((1..4).filter { submitted.forRoute(it).isNotEmpty() }).containsExactly(2, 4)
        }

    @Test
    fun `clearing the work day leaves only the saved papers`() =
        runTest {
            fillEveryTable()

            work.clearWorkDay()

            assertThat(routes.observeAll().first()).isEmpty()
            assertThat(products.count(129)).isEqualTo(0)
            assertThat(overrides.find(129)).isNull()
            assertThat(picks.forRoute(129)).isEmpty()
            assertThat(submitted.forRoute(129)).isEmpty()
            assertThat(pending.observeAll().first()).isEmpty()
            assertThat(papers.all()).hasSize(1)
        }

    @Test
    fun `routes in use are those with picks, a waiting submission or a lock of this device`() =
        runTest {
            routes.replaceAll(
                listOf(
                    route(1),
                    route(4, lock = RouteLock.HELD_BY_ME),
                    route(5, lock = RouteLock.HELD_BY_OTHER),
                    route(6, lock = RouteLock.HELD_BY_ME),
                ),
            )
            picks.upsert(pick(1, 1, crates = 1))
            pending.upsert(submission(2))
            work.claim(3, "101", today)
            work.completeSubmission(submission(6), RouteStatus.SERVED, emptyList())

            assertThat(work.routeNumbersInUse()).containsExactly(1, 2, 3, 4).inOrder()
        }

    @Test
    fun `unsent picks are a stored pick or a waiting submission`() =
        runTest {
            submitted.upsertAll(listOf(sentPick(1, 1, 1)))
            assertThat(work.hasUnsentPicks()).isFalse()

            picks.upsert(pick(1, 1, crates = 1))
            assertThat(work.hasUnsentPicks()).isTrue()

            picks.clearRoute(1)
            pending.upsert(submission(1, SubmissionState.FAILED))
            assertThat(work.hasUnsentPicks()).isTrue()
        }

    @Test
    fun `a waiting submission can be marked as failed`() =
        runTest {
            pending.upsert(submission(129))

            pending.updateState(129, SubmissionState.FAILED, "LOCK_REQUIRED")

            assertThat(pending.find(129))
                .isEqualTo(submission(129, SubmissionState.FAILED).copy(errorCode = "LOCK_REQUIRED"))
        }

    @Test
    fun `a completed submission changes nothing when one of its steps fails`() =
        runTest {
            picks.upsert(pick(129, 1, crates = 4))
            pending.upsert(submission(129))
            failOn("INSERT", "saved_papers")

            assertFails { work.completeSubmission(submission(129), RouteStatus.SERVED, listOf(sentPick(129, 1, 4))) }

            assertThat(overrides.find(129)).isNull()
            assertThat(submitted.forRoute(129)).isEmpty()
            assertThat(picks.forRoute(129)).hasSize(1)
            assertThat(pending.find(129)).isNotNull()
        }

    @Test
    fun `discard changes nothing when one of its steps fails`() =
        runTest {
            routes.replaceAll(listOf(route(129)))
            work.claim(129, "101", today)
            picks.upsert(pick(129, 1, crates = 4))
            pending.upsert(submission(129))
            failOn("UPDATE", "route_overrides")

            assertFails { work.discard(129) }

            assertThat(picks.forRoute(129)).hasSize(1)
            assertThat(pending.find(129)).isNotNull()
        }

    @Test
    fun `a new work day changes nothing when one of its steps fails`() =
        runTest {
            work.claim(129, "101", yesterday)
            submitted.upsertAll(listOf(sentPick(129, 1, 1, date = yesterday)))
            failOn("DELETE", "submitted_picks")

            assertFails { work.deleteOtherWorkDays("101", today) }

            assertThat(overrides.find(129)).isNotNull()
        }

    @Test
    fun `clearing the work day changes nothing when one of its steps fails`() =
        runTest {
            fillEveryTable()
            failOn("DELETE", "pending_submissions")

            assertFails { work.clearWorkDay() }

            assertThat(routes.observeAll().first()).hasSize(1)
            assertThat(products.count(129)).isEqualTo(1)
            assertThat(overrides.find(129)).isNotNull()
            assertThat(picks.forRoute(129)).hasSize(1)
            assertThat(submitted.forRoute(129)).hasSize(1)
        }

    private suspend fun fillEveryTable() {
        routes.replaceAll(listOf(route(129)))
        products.replaceForRoute(129, listOf(product(129, 1)))
        work.claim(129, "101", today)
        picks.upsert(pick(129, 1, crates = 1))
        submitted.upsertAll(listOf(sentPick(129, 1, 1)))
        pending.upsert(submission(129))
        papers.upsert(SavedPaperEntity(yesterday, 129, 1))
    }
}
