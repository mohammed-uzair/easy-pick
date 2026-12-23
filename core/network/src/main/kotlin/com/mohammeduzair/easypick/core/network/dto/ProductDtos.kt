package com.mohammeduzair.easypick.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class ProductListDto(
    val routeNumber: Int,
    val products: List<ProductDto>,
)

@Serializable
internal data class ProductDto(
    val number: Int,
    val name: String,
    val nameArabic: String? = null,
    val barcode: String? = null,
    val groups: List<ProductGroupDto>,
    val unitsPerCrate: Int,
    val truckStock: QuantityDto,
    val freshLoad: QuantityDto,
    val totalStock: QuantityDto,
    val picked: QuantityDto? = null,
)

@Serializable
internal data class QuantityDto(
    val crates: Int,
    val pieces: Int,
)

@Serializable
internal data class PickListDto(
    val picks: List<PickDto>,
)

@Serializable
internal data class PickDto(
    val productNumber: Int,
    val crates: Int,
    val pieces: Int,
)

@Serializable
internal data class SubmitResultDto(
    val routeNumber: Int,
    val status: RouteStatusDto,
    val pickedCount: Int,
    val productCount: Int,
    val submittedAt: String,
)
