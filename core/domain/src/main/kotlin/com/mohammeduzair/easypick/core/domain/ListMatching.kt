package com.mohammeduzair.easypick.core.domain

import com.mohammeduzair.easypick.core.model.Category
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.ProductType
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.model.SortField

/** Filters, searches by number or displayed name, then sorts. */
fun List<Route>.matching(
    query: String,
    filter: ListFilter,
    arabic: Boolean,
): List<Route> =
    matching(query, filter) { route ->
        Listed(
            number = route.number,
            name = displayedName(route.name, route.nameArabic, arabic),
            groups = route.groups,
            statusRank = route.status.rank(),
        )
    }

/** Filters, searches by number or displayed name, then sorts. */
@JvmName("matchingProducts")
fun List<Product>.matching(
    query: String,
    filter: ListFilter,
    arabic: Boolean,
): List<Product> =
    matching(query, filter) { product ->
        Listed(
            number = product.number,
            name = displayedName(product.name, product.nameArabic, arabic),
            groups = product.groups,
            statusRank = (product.pick?.status ?: PickStatus.NOT_PICKED).rank(),
        )
    }

/** What search, filter and sort look at, the same for routes and products. */
private data class Listed(
    val number: Int,
    val name: String,
    val groups: Set<ProductGroup>,
    val statusRank: Int,
)

private fun <T> List<T>.matching(
    query: String,
    filter: ListFilter,
    describe: (T) -> Listed,
): List<T> {
    val text = query.trim()
    val order = filter.order()
    return map { it to describe(it) }
        .filter { (_, listed) -> listed.passes(filter) && listed.contains(text) }
        .sortedWith { first, second -> order.compare(first.second, second.second) }
        .map { it.first }
}

/** The name a list shows, and so the one it searches and sorts by. */
fun displayedName(
    name: String,
    nameArabic: String?,
    arabic: Boolean,
): String = nameArabic?.takeIf { arabic && it.isNotBlank() } ?: name

private fun Listed.contains(text: String): Boolean =
    number.toString().contains(text.asciiDigits()) || name.contains(text, ignoreCase = true)

private fun Listed.passes(filter: ListFilter): Boolean =
    (filter.categories.isEmpty() || filter.categories.any { it.group() in groups }) &&
        (filter.types.isEmpty() || filter.types.any { it.group() in groups }) &&
        (!filter.customerOnly || ProductGroup.CUSTOMER in groups)

/** Ties are always in ascending number order, also when the sort is descending. */
private fun ListFilter.order(): Comparator<Listed> {
    val byField: Comparator<Listed> =
        when (sortField) {
            SortField.Number -> compareBy { it.number }
            SortField.Description -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            SortField.Status -> compareBy { it.statusRank }
        }
    return (if (descending) byField.reversed() else byField).thenBy { it.number }
}

private fun Category.group(): ProductGroup =
    when (this) {
        Category.Bakery -> ProductGroup.BAKERY
        Category.Poultry -> ProductGroup.POULTRY
        Category.Dairy -> ProductGroup.DAIRY
    }

private fun ProductType.group(): ProductGroup =
    when (this) {
        ProductType.IPNC -> ProductGroup.IPNC
        ProductType.NonIPNC -> ProductGroup.NON_IPNC
    }

/** Ascending order: open, partial, in progress, done. */
private fun RouteStatus.rank(): Int =
    when (this) {
        RouteStatus.NOT_SERVED -> 0
        RouteStatus.PARTIALLY_SERVED -> 1
        RouteStatus.SERVING -> 2
        RouteStatus.SERVED -> 3
    }

private fun PickStatus.rank(): Int =
    when (this) {
        PickStatus.NOT_PICKED -> 0
        PickStatus.PARTIALLY_PICKED -> 1
        PickStatus.PICKED -> 2
    }
