package com.mohammeduzair.easypick.feature.routes

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.Category
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.testing.testPendingSubmission
import com.mohammeduzair.easypick.core.testing.testRoute
import org.junit.Test

class RoutesStateTest {
    private val bakery = testRoute(number = 140, status = RouteStatus.SERVED)
    private val dairy = testRoute(number = 141, groups = setOf(ProductGroup.DAIRY), status = RouteStatus.SERVING)
    private val otherDairy = testRoute(number = 250, groups = setOf(ProductGroup.DAIRY))
    private val routes = listOf(bakery, dairy, otherDairy)
    private val dairyOnly = ListFilter(categories = setOf(Category.Dairy))

    private fun RoutesState.numbers() = this.routes.map { it.number }

    @Test
    fun `search applies on top of the filter`() {
        val state = routesState(routes, emptyList(), RoutesInput(query = "14", filter = dairyOnly))

        assertThat(state.numbers()).containsExactly(141)
    }

    @Test
    fun `served and serving counts count the full list, not the shown one`() {
        val state = routesState(routes, emptyList(), RoutesInput(query = "250", filter = dairyOnly))

        assertThat(state.servedCount).isEqualTo(1)
        assertThat(state.servingCount).isEqualTo(1)
        assertThat(state.totalCount).isEqualTo(3)
    }

    @Test
    fun `search matches the Arabic name only while Arabic names are shown`() {
        val named = listOf(testRoute(number = 140, name = "Harbour").copy(nameArabic = "الميناء"))

        val arabic = routesState(named, emptyList(), RoutesInput(query = "الميناء", arabic = true))
        val english = routesState(named, emptyList(), RoutesInput(query = "الميناء"))

        assertThat(arabic.numbers()).containsExactly(140)
        assertThat(english.numbers()).isEmpty()
    }

    @Test
    fun `a route carries the name of the shown language`() {
        val named = listOf(testRoute(number = 140, name = "Harbour").copy(nameArabic = "الميناء"))

        val arabic = routesState(named, emptyList(), RoutesInput(arabic = true))
        val english = routesState(named, emptyList(), RoutesInput())

        assertThat(arabic.routes.single().name).isEqualTo("الميناء")
        assertThat(english.routes.single().name).isEqualTo("Harbour")
    }

    @Test
    fun `a route with a waiting submission says so`() {
        val state = routesState(routes, listOf(testPendingSubmission(routeNumber = 141)), RoutesInput())

        assertThat(state.routes.map { it.submission })
            .containsExactly(null, SubmissionState.PENDING, null)
            .inOrder()
    }

    @Test
    fun `a refresh without content is loading and behind content is refreshing`() {
        val empty = routesState(emptyList(), emptyList(), RoutesInput(isRefreshing = true))
        val filled = routesState(routes, emptyList(), RoutesInput(isRefreshing = true))

        assertThat(empty.isLoading).isTrue()
        assertThat(empty.isRefreshing).isFalse()
        assertThat(filled.isLoading).isFalse()
        assertThat(filled.isRefreshing).isTrue()
    }

    @Test
    fun `an error keeps the content`() {
        val state = routesState(routes, emptyList(), RoutesInput(error = AppError.Offline))

        assertThat(state.numbers()).containsExactly(140, 141, 250).inOrder()
        assertThat(state.error).isEqualTo(AppError.Offline)
    }
}
