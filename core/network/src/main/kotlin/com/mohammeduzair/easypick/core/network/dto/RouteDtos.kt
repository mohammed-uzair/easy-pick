package com.mohammeduzair.easypick.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class HealthDto(
    val status: String,
)

@Serializable
internal data class RouteListDto(
    val routes: List<RouteDto>,
)

@Serializable
internal data class RouteDto(
    val number: Int,
    val name: String,
    val nameArabic: String? = null,
    val groups: List<ProductGroupDto>,
    val status: RouteStatusDto,
    val lock: RouteLockDto,
    val productCount: Int,
)

@Serializable
internal data class RouteStatusListDto(
    val statuses: List<RouteStateDto>,
)

@Serializable
internal data class RouteStateDto(
    val number: Int,
    val status: RouteStatusDto,
    val lock: RouteLockDto,
)
