package com.mohammeduzair.easypick.core.domain

import com.mohammeduzair.easypick.core.model.Pick
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus

internal fun route(
    number: Int,
    name: String = "Route $number",
    nameArabic: String? = null,
    groups: Set<ProductGroup> = emptySet(),
) = Route(number, name, nameArabic, groups, RouteStatus.NOT_SERVED, RouteLock.FREE, productCount = 1)

internal fun product(
    number: Int,
    name: String = "Product $number",
    nameArabic: String? = null,
    groups: Set<ProductGroup> = emptySet(),
    status: PickStatus? = null,
) = Product(
    number = number,
    name = name,
    nameArabic = nameArabic,
    barcode = null,
    groups = groups,
    unitsPerCrate = 12,
    truckStock = Quantity(0, 0),
    freshLoad = Quantity(1, 0),
    totalStock = Quantity(1, 0),
    pick = status?.let { Pick(Quantity(0, 0), it, sent = false) },
)
