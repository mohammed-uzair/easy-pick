package com.mohammeduzair.easypick.core.network

import com.mohammeduzair.easypick.core.domain.pickStatus
import com.mohammeduzair.easypick.core.model.Pick
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.network.dto.ProductDto
import com.mohammeduzair.easypick.core.network.dto.QuantityDto

internal fun ProductDto.toModel() =
    Product(
        number = number,
        name = name,
        nameArabic = nameArabic,
        barcode = barcode,
        groups = groups.toModel(),
        unitsPerCrate = unitsPerCrate,
        truckStock = truckStock.toModel(),
        freshLoad = freshLoad.toModel(),
        totalStock = totalStock.toModel(),
        pick = picked?.let { toPick(it.toModel()) },
    )

/** What the server reports as picked has been sent by definition. */
private fun ProductDto.toPick(quantity: Quantity) =
    Pick(quantity = quantity, status = pickStatus(quantity, freshLoad.toModel(), unitsPerCrate), sent = true)

internal fun QuantityDto.toModel() = Quantity(crates = crates, pieces = pieces)
