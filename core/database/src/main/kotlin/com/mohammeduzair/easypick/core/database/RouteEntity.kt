package com.mohammeduzair.easypick.core.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus

/** Server data. A refresh replaces it. */
@Entity(tableName = "routes")
data class RouteEntity(
    @PrimaryKey val number: Int,
    val name: String,
    val nameArabic: String?,
    val groups: Set<ProductGroup>,
    val status: RouteStatus,
    val lock: RouteLock,
    val productCount: Int,
)
