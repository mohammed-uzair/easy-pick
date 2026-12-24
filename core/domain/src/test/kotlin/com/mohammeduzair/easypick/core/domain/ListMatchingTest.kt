package com.mohammeduzair.easypick.core.domain

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.Category
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.ProductType
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.model.SortField
import org.junit.Test

class ListMatchingTest {
    private val routes =
        listOf(
            route(134, "Grand Market", "السوق الكبير", setOf(ProductGroup.BAKERY, ProductGroup.IPNC)),
            route(105, "Corner Market", groups = setOf(ProductGroup.POULTRY)),
            route(110, "City Bakehouse", "  ", setOf(ProductGroup.CUSTOMER, ProductGroup.DAIRY)),
            route(143, "Lakeside Store", groups = setOf(ProductGroup.DAIRY, ProductGroup.NON_IPNC)),
        )

    private val products =
        listOf(
            product(1712, "Sliced Bread", "خبز", setOf(ProductGroup.BAKERY)),
            product(1701, "Fresh Milk", "حليب", setOf(ProductGroup.DAIRY)),
        )

    private fun routeNumbers(
        query: String = "",
        filter: ListFilter = ListFilter(),
        arabic: Boolean = false,
        list: List<Route> = routes,
    ) = list.matching(query, filter, arabic).map { it.number }

    private fun productNumbers(
        query: String = "",
        filter: ListFilter = ListFilter(),
        arabic: Boolean = false,
        list: List<Product> = products,
    ) = list.matching(query, filter, arabic).map { it.number }

    @Test
    fun `search ignores case and surrounding spaces in both lists`() {
        assertThat(routeNumbers(" mARKET ")).containsExactly(105, 134).inOrder()
        assertThat(productNumbers(" mILK ")).containsExactly(1701)
    }

    @Test
    fun `search finds part of a number`() {
        assertThat(routeNumbers("10")).containsExactly(105, 110).inOrder()
        assertThat(productNumbers("12")).containsExactly(1712)
    }

    @Test
    fun `search finds a number typed in Arabic digits`() {
        val list = listOf(route(129), route(130))

        assertThat(routeNumbers("\u0661\u0662\u0669", list = list)).containsExactly(129)
        assertThat(productNumbers("\u0661\u0662")).containsExactly(1712)
    }

    @Test
    fun `search uses the Arabic name only in Arabic and only when there is one`() {
        assertThat(routeNumbers("السوق", arabic = true)).containsExactly(134)
        assertThat(routeNumbers("Grand", arabic = true)).isEmpty()
        assertThat(routeNumbers("السوق", arabic = false)).isEmpty()
        assertThat(routeNumbers("Corner", arabic = true)).containsExactly(105)
        assertThat(routeNumbers("Bakehouse", arabic = true)).containsExactly(110)
        assertThat(productNumbers("حليب", arabic = true)).containsExactly(1701)
    }

    @Test
    fun `categories widen each other`() {
        val filter = ListFilter(categories = setOf(Category.Bakery, Category.Poultry))

        assertThat(routeNumbers(filter = filter)).containsExactly(105, 134).inOrder()
    }

    @Test
    fun `types widen each other`() {
        val filter = ListFilter(types = setOf(ProductType.IPNC, ProductType.NonIPNC))

        assertThat(routeNumbers(filter = filter)).containsExactly(134, 143).inOrder()
    }

    @Test
    fun `category, type and customer narrow each other`() {
        val dairy = setOf(Category.Dairy)

        assertThat(routeNumbers(filter = ListFilter(categories = dairy, types = setOf(ProductType.NonIPNC))))
            .containsExactly(143)
        assertThat(routeNumbers(filter = ListFilter(categories = dairy, customerOnly = true)))
            .containsExactly(110)
        assertThat(routeNumbers(filter = ListFilter(types = setOf(ProductType.IPNC), customerOnly = true)))
            .isEmpty()
    }

    @Test
    fun `search applies on top of the filter`() {
        val filter = ListFilter(categories = setOf(Category.Poultry))

        assertThat(routeNumbers("market", filter)).containsExactly(105)
        assertThat(productNumbers("milk", filter)).isEmpty()
    }

    @Test
    fun `a sort alone keeps every item`() {
        SortField.entries.forEach { field ->
            listOf(false, true).forEach { descending ->
                val filter = ListFilter(sortField = field, descending = descending)

                assertThat(routeNumbers(filter = filter)).containsExactly(105, 110, 134, 143)
                assertThat(productNumbers(filter = filter)).containsExactly(1701, 1712)
            }
        }
    }

    @Test
    fun `number sort follows the direction`() {
        assertThat(productNumbers()).containsExactly(1701, 1712).inOrder()
        assertThat(productNumbers(filter = ListFilter(descending = true))).containsExactly(1712, 1701).inOrder()
    }

    @Test
    fun `description sort uses the displayed name and ignores case`() {
        val filter = ListFilter(sortField = SortField.Description)
        val list = listOf(product(1, "beta", "أ"), product(2, "Alpha", "ب"), product(3, "gamma", "ت"))

        assertThat(productNumbers(filter = filter, list = list)).containsExactly(2, 1, 3).inOrder()
        assertThat(productNumbers(filter = filter, arabic = true, list = list)).containsExactly(1, 2, 3).inOrder()
    }

    @Test
    fun `route status sort goes open, partial, in progress, done`() {
        val list =
            listOf(
                route(1).copy(status = RouteStatus.SERVED),
                route(2).copy(status = RouteStatus.SERVING),
                route(3).copy(status = RouteStatus.PARTIALLY_SERVED),
                route(4).copy(status = RouteStatus.NOT_SERVED),
            )

        assertThat(routeNumbers(filter = ListFilter(sortField = SortField.Status), list = list))
            .containsExactly(4, 3, 2, 1)
            .inOrder()
    }

    @Test
    fun `product status sort treats an untouched product as not picked`() {
        val list =
            listOf(
                product(1, status = PickStatus.PICKED),
                product(2, status = PickStatus.PARTIALLY_PICKED),
                product(4, status = PickStatus.NOT_PICKED),
                product(3),
            )

        assertThat(productNumbers(filter = ListFilter(sortField = SortField.Status), list = list))
            .containsExactly(3, 4, 2, 1)
            .inOrder()
    }

    @Test
    fun `ties are in number order in both directions`() {
        val list = listOf(route(3, "Same"), route(1, "same"), route(2, "Same"))

        listOf(SortField.Description, SortField.Status).forEach { field ->
            listOf(false, true).forEach { descending ->
                val filter = ListFilter(sortField = field, descending = descending)

                assertThat(routeNumbers(filter = filter, list = list)).containsExactly(1, 2, 3).inOrder()
            }
        }
    }
}
