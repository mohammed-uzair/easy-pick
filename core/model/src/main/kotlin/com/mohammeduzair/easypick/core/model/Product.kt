package com.mohammeduzair.easypick.core.model

data class Product(
    val number: Int,
    val name: String,
    val nameArabic: String?,
    val barcode: String?,
    val groups: Set<ProductGroup>,
    val unitsPerCrate: Int,
    val truckStock: Quantity,
    val freshLoad: Quantity,
    val totalStock: Quantity,
    /** Null while the product has not been touched. */
    val pick: Pick?,
)

data class Pick(
    val quantity: Quantity,
    val status: PickStatus,
    /** True when this pick was already submitted. */
    val sent: Boolean,
)

enum class PickStatus { NOT_PICKED, PARTIALLY_PICKED, PICKED }
