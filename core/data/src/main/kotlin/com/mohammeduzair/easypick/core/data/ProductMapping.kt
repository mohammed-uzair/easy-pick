package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.database.ProductEntity
import com.mohammeduzair.easypick.core.database.ProductWithPick
import com.mohammeduzair.easypick.core.database.QuantityColumns
import com.mohammeduzair.easypick.core.database.SubmittedPickEntity
import com.mohammeduzair.easypick.core.domain.pickStatus
import com.mohammeduzair.easypick.core.model.Pick
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Quantity

internal fun Product.toEntity(routeNumber: Int) =
    ProductEntity(
        routeNumber = routeNumber,
        number = number,
        name = name,
        nameArabic = nameArabic,
        barcode = barcode,
        groups = groups,
        unitsPerCrate = unitsPerCrate,
        truckStock = truckStock.toColumns(),
        freshLoad = freshLoad.toColumns(),
        totalStock = totalStock.toColumns(),
    )

internal fun ProductWithPick.toModel(): Product {
    val crates = pickedCrates
    val pieces = pickedPieces
    val freshLoad = product.freshLoad.toModel()
    val pick =
        if (crates == null || pieces == null) {
            null
        } else {
            val quantity = Quantity(crates, pieces)
            Pick(quantity, pickStatus(quantity, freshLoad, product.unitsPerCrate), sent)
        }
    return Product(
        number = product.number,
        name = product.name,
        nameArabic = product.nameArabic,
        barcode = product.barcode,
        groups = product.groups,
        unitsPerCrate = product.unitsPerCrate,
        truckStock = product.truckStock.toModel(),
        freshLoad = freshLoad,
        totalStock = product.totalStock.toModel(),
        pick = pick,
    )
}

internal fun Quantity.toSubmittedPick(
    routeNumber: Int,
    productNumber: Int,
    day: WorkDay,
) = SubmittedPickEntity(
    routeNumber = routeNumber,
    productNumber = productNumber,
    depotCode = day.depotCode,
    salesDate = day.date,
    crates = crates,
    pieces = pieces,
)

private fun Quantity.toColumns() = QuantityColumns(crates = crates, pieces = pieces)

private fun QuantityColumns.toModel() = Quantity(crates = crates, pieces = pieces)
