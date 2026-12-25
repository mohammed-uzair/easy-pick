package com.mohammeduzair.easypick.core.mockapi

import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.Route
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// Written by hand, not with the app's DTOs, so that a wrong DTO is noticed. The names are those of the static files.

internal fun Route.toJson(): JsonObject =
    buildJsonObject {
        put("number", number)
        put("name", name)
        put("nameArabic", nameArabic)
        put("groups", groups.toJson())
        put("status", status.name)
        put("lock", lock.name)
        put("productCount", productCount)
    }

internal fun Route.toStatusJson(): JsonObject =
    buildJsonObject {
        put("number", number)
        put("status", status.name)
        put("lock", lock.name)
    }

internal fun Product.toJson(): JsonObject =
    buildJsonObject {
        put("number", number)
        put("name", name)
        put("nameArabic", nameArabic)
        put("groups", groups.toJson())
        put("unitsPerCrate", unitsPerCrate)
        put("barcode", barcode)
        put("truckStock", truckStock.toJson())
        put("freshLoad", freshLoad.toJson())
        put("totalStock", totalStock.toJson())
        put("picked", pick?.quantity?.toJson() ?: JsonNull)
    }

internal fun papersSavedJson(days: List<DailyPapersSaved>): JsonObject =
    buildJsonObject {
        put("total", days.sumOf { it.sheets })
        put(
            "days",
            JsonArray(
                days.map { day ->
                    buildJsonObject {
                        put("date", day.date.toString())
                        put("sheets", day.sheets)
                    }
                },
            ),
        )
    }

private fun Quantity.toJson(): JsonObject =
    buildJsonObject {
        put("crates", crates)
        put("pieces", pieces)
    }

private fun Set<ProductGroup>.toJson() = JsonArray(map { JsonPrimitive(it.name) })
