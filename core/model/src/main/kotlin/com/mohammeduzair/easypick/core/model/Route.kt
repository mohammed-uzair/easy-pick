package com.mohammeduzair.easypick.core.model

data class Route(
    val number: Int,
    val name: String,
    val nameArabic: String?,
    val groups: Set<ProductGroup>,
    val status: RouteStatus,
    val lock: RouteLock,
    val productCount: Int,
)

enum class RouteStatus { NOT_SERVED, SERVING, PARTIALLY_SERVED, SERVED }

enum class RouteLock { FREE, HELD_BY_ME, HELD_BY_OTHER }
