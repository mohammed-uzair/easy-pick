package com.mohammeduzair.easypick.core.ui

import androidx.annotation.StringRes
import com.mohammeduzair.easypick.core.model.Category
import com.mohammeduzair.easypick.core.model.ProductType
import com.mohammeduzair.easypick.core.model.SortField

@StringRes
internal fun SortField.label(options: FilterOptions): Int {
    val routes = options == FilterOptions.ROUTES
    return when (this) {
        SortField.Number -> if (routes) R.string.filter_route_number else R.string.filter_product_number
        SortField.Description -> if (routes) R.string.filter_route_name else R.string.filter_product_name
        SortField.Status -> R.string.filter_status
    }
}

@StringRes
internal fun Category.label(): Int =
    when (this) {
        Category.Bakery -> R.string.filter_bakery
        Category.Poultry -> R.string.filter_poultry
        Category.Dairy -> R.string.filter_dairy
    }

@StringRes
internal fun ProductType.label(): Int =
    when (this) {
        ProductType.IPNC -> R.string.filter_ipnc
        ProductType.NonIPNC -> R.string.filter_non_ipnc
    }
