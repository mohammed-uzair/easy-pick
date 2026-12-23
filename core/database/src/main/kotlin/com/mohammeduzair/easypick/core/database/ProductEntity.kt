package com.mohammeduzair.easypick.core.database

import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import com.mohammeduzair.easypick.core.model.ProductGroup

/** Server data. It goes when its route goes. */
@Entity(
    tableName = "products",
    primaryKeys = ["routeNumber", "number"],
    foreignKeys = [
        ForeignKey(
            entity = RouteEntity::class,
            parentColumns = ["number"],
            childColumns = ["routeNumber"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ProductEntity(
    val routeNumber: Int,
    val number: Int,
    val name: String,
    val nameArabic: String?,
    val barcode: String?,
    val groups: Set<ProductGroup>,
    val unitsPerCrate: Int,
    @Embedded(prefix = "truck_") val truckStock: QuantityColumns,
    @Embedded(prefix = "fresh_") val freshLoad: QuantityColumns,
    @Embedded(prefix = "total_") val totalStock: QuantityColumns,
)

data class QuantityColumns(
    val crates: Int,
    val pieces: Int,
)

/** A product with the quantity to show: the pick not yet sent, else the submitted one. */
data class ProductWithPick(
    @Embedded val product: ProductEntity,
    val pickedCrates: Int?,
    val pickedPieces: Int?,
    /** True when the quantity comes from the submitted picks. */
    val sent: Boolean,
)
