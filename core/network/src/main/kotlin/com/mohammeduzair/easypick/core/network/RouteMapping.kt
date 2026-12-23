package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.network.dto.ProductGroupDto
import com.mohammeduzair.easypick.core.network.dto.RouteDto
import com.mohammeduzair.easypick.core.network.dto.RouteLockDto
import com.mohammeduzair.easypick.core.network.dto.RouteStateDto
import com.mohammeduzair.easypick.core.network.dto.RouteStatusDto

internal fun RouteDto.toModel() =
    Route(
        number = number,
        name = name,
        nameArabic = nameArabic,
        groups = groups.toModel(),
        status = status.toModel(),
        lock = lock.toModel(),
        productCount = productCount,
    )

internal fun RouteStateDto.toModel() = RouteState(number = number, status = status.toModel(), lock = lock.toModel())

/** An unknown status is shown as in progress: it claims neither that the route is open nor that it is done. */
internal fun RouteStatusDto.toModel(): RouteStatus =
    when (this) {
        RouteStatusDto.NOT_SERVED -> RouteStatus.NOT_SERVED
        RouteStatusDto.SERVING, RouteStatusDto.UNKNOWN -> RouteStatus.SERVING
        RouteStatusDto.PARTIALLY_SERVED -> RouteStatus.PARTIALLY_SERVED
        RouteStatusDto.SERVED -> RouteStatus.SERVED
    }

/** An unknown lock keeps the route closed, so two people never pick it at once. */
internal fun RouteLockDto.toModel(): RouteLock =
    when (this) {
        RouteLockDto.FREE -> RouteLock.FREE
        RouteLockDto.HELD_BY_ME -> RouteLock.HELD_BY_ME
        RouteLockDto.HELD_BY_OTHER, RouteLockDto.UNKNOWN -> RouteLock.HELD_BY_OTHER
    }

internal fun List<ProductGroupDto>.toModel(): Set<ProductGroup> = mapNotNullTo(mutableSetOf()) { it.toModel() }

private fun ProductGroupDto.toModel(): ProductGroup? =
    when (this) {
        ProductGroupDto.BAKERY -> ProductGroup.BAKERY
        ProductGroupDto.POULTRY -> ProductGroup.POULTRY
        ProductGroupDto.DAIRY -> ProductGroup.DAIRY
        ProductGroupDto.IPNC -> ProductGroup.IPNC
        ProductGroupDto.NON_IPNC -> ProductGroup.NON_IPNC
        ProductGroupDto.CUSTOMER -> ProductGroup.CUSTOMER
        ProductGroupDto.UNKNOWN -> null
    }
