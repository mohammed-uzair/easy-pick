package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.database.RouteEntity
import com.mohammeduzair.easypick.core.model.Route

internal fun Route.toEntity() =
    RouteEntity(
        number = number,
        name = name,
        nameArabic = nameArabic,
        groups = groups,
        status = status,
        lock = lock,
        productCount = productCount,
    )

internal fun RouteEntity.toModel() =
    Route(
        number = number,
        name = name,
        nameArabic = nameArabic,
        groups = groups,
        status = status,
        lock = lock,
        productCount = productCount,
    )
