package com.mohammeduzair.easypick.core.model

/** Choices within one set widen the result, different conditions narrow it. An empty set restricts nothing. */
data class ListFilter(
    val sortField: SortField = SortField.Number,
    val descending: Boolean = false,
    val categories: Set<Category> = emptySet(),
    val types: Set<ProductType> = emptySet(),
    val customerOnly: Boolean = false,
)

enum class SortField { Number, Description, Status }

enum class Category { Bakery, Poultry, Dairy }

enum class ProductType { IPNC, NonIPNC }
