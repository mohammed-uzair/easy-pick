package com.mohammeduzair.easypick.core.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RefreshTest : DatabaseTest() {
    @Test
    fun `a stored route and product come back unchanged`() =
        runTest {
            routes.replaceAll(listOf(route(129)))
            products.replaceForRoute(129, listOf(product(129, 1)))

            assertThat(routes.find(129)).isEqualTo(route(129))
            assertThat(shown(129).single().product).isEqualTo(product(129, 1))
        }

    @Test
    fun `routes and their products are listed by number`() =
        runTest {
            routes.replaceAll(listOf(route(140), route(129)))
            products.replaceForRoute(129, listOf(product(129, 2), product(129, 1)))

            assertThat(routes.observeAll().first()).containsExactly(route(129), route(140)).inOrder()
            assertThat(routes.observe(140).first()).isEqualTo(route(140))
            assertThat(shown(129).map { it.product.number }).containsExactly(1, 2).inOrder()
            assertThat(products.count(129)).isEqualTo(2)
        }

    @Test
    fun `replace all keeps the products of kept routes and removes those of missing routes`() =
        runTest {
            routes.replaceAll(listOf(route(129), route(140)))
            products.replaceForRoute(129, listOf(product(129, 1)))
            products.replaceForRoute(140, listOf(product(140, 1)))

            routes.replaceAll(listOf(route(129).copy(name = "Renamed")))

            assertThat(routes.observeAll().first()).containsExactly(route(129).copy(name = "Renamed"))
            assertThat(products.count(129)).isEqualTo(1)
            assertThat(products.count(140)).isEqualTo(0)
        }

    @Test
    fun `replace all with an empty list clears routes and products`() =
        runTest {
            routes.replaceAll(listOf(route(129)))
            products.replaceForRoute(129, listOf(product(129, 1)))

            routes.replaceAll(emptyList())

            assertThat(routes.observeAll().first()).isEmpty()
            assertThat(products.count(129)).isEqualTo(0)
        }

    @Test
    fun `a product refresh removes only the missing products of its route and keeps picks`() =
        runTest {
            routes.replaceAll(listOf(route(129), route(140)))
            products.replaceForRoute(129, listOf(product(129, 1), product(129, 2)))
            products.replaceForRoute(140, listOf(product(140, 2)))
            picks.upsert(pick(129, 2, crates = 4))

            products.replaceForRoute(129, listOf(product(129, 1)))

            assertThat(shown(129).map { it.product.number }).containsExactly(1)
            assertThat(products.count(140)).isEqualTo(1)
            assertThat(picks.forRoute(129)).containsExactly(pick(129, 2, crates = 4))
        }

    @Test
    fun `a route refresh keeps picks, also when the route is gone for a while`() =
        runTest {
            routes.replaceAll(listOf(route(129)))
            picks.upsert(pick(129, 1, crates = 4))

            routes.replaceAll(emptyList())
            routes.replaceAll(listOf(route(129)))
            products.replaceForRoute(129, listOf(product(129, 1)))

            assertThat(shown(129).single().pickedCrates).isEqualTo(4)
        }

    @Test
    fun `a product shows the unsent pick, else the submitted one, and says which`() =
        runTest {
            routes.replaceAll(listOf(route(129)))
            products.replaceForRoute(129, listOf(product(129, 1), product(129, 2), product(129, 3)))
            picks.upsert(pick(129, 1, crates = 4))
            submitted.upsertAll(listOf(sentPick(129, 1, crates = 9), sentPick(129, 2, crates = 7)))

            val shown = shown(129)

            assertThat(shown.map { it.pickedCrates }).containsExactly(4, 7, null).inOrder()
            assertThat(shown.map { it.pickedPieces }).containsExactly(0, 0, null).inOrder()
            assertThat(shown.map { it.sent }).containsExactly(false, true, false).inOrder()
        }

    @Test
    fun `picks reported by a refresh keep the local pick and the submitted one`() =
        runTest {
            routes.replaceAll(listOf(route(129)))
            products.replaceForRoute(129, listOf(product(129, 1), product(129, 2), product(129, 3)))
            picks.upsert(pick(129, 1, crates = 4))
            submitted.upsertAll(listOf(sentPick(129, 2, crates = 7)))

            submitted.insertIfAbsent((1..3).map { sentPick(129, it, crates = 1) })

            assertThat(shown(129).map { it.pickedCrates }).containsExactly(4, 7, 1).inOrder()
        }

    @Test
    fun `a refresh after a claim keeps status and lock`() =
        runTest {
            routes.replaceAll(listOf(route(129)))
            work.claim(129, "101", today)

            routes.replaceAll(listOf(route(129)))
            routes.updateStatus(129, RouteStatus.NOT_SERVED, RouteLock.FREE)

            val expected = route(129, RouteStatus.SERVING, RouteLock.HELD_BY_ME)
            assertThat(routes.find(129)).isEqualTo(expected)
            assertThat(routes.observe(129).first()).isEqualTo(expected)
            assertThat(routes.observeAll().first()).containsExactly(expected)
        }

    @Test
    fun `a refresh after a submit shows the server's status and lock and keeps sent picks`() =
        runTest {
            routes.replaceAll(listOf(route(129)))
            products.replaceForRoute(129, listOf(product(129, 1)))
            pending.upsert(submission(129))
            work.completeSubmission(submission(129), RouteStatus.SERVED, listOf(sentPick(129, 1, crates = 3)))

            assertThat(routes.find(129)).isEqualTo(route(129, RouteStatus.SERVED))

            val taken = route(129, RouteStatus.SERVING, RouteLock.HELD_BY_OTHER)
            routes.replaceAll(listOf(taken))
            products.replaceForRoute(129, listOf(product(129, 1)))
            submitted.insertIfAbsent(listOf(sentPick(129, 1, crates = 1)))

            assertThat(routes.find(129)).isEqualTo(taken)
            assertThat(shown(129).single().pickedCrates).isEqualTo(3)
            assertThat(shown(129).single().sent).isTrue()
        }

    @Test
    fun `route replace all changes nothing when one of its steps fails`() =
        runTest {
            routes.replaceAll(listOf(route(129), route(140)))
            failOn("DELETE", "routes")

            assertFails { routes.replaceAll(listOf(route(129).copy(name = "Renamed"))) }

            assertThat(routes.observeAll().first()).containsExactly(route(129), route(140))
        }

    @Test
    fun `product replace changes nothing when one of its steps fails`() =
        runTest {
            routes.replaceAll(listOf(route(129)))
            products.replaceForRoute(129, listOf(product(129, 1), product(129, 2)))
            failOn("DELETE", "products")

            assertFails { products.replaceForRoute(129, listOf(product(129, 1).copy(name = "Renamed"))) }

            assertThat(shown(129).map { it.product }).containsExactly(product(129, 1), product(129, 2))
        }

    private suspend fun shown(routeNumber: Int) = products.observeWithPicks(routeNumber).first()
}
