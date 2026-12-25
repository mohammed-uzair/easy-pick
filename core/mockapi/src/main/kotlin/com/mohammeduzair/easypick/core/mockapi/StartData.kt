package com.mohammeduzair.easypick.core.mockapi

import com.mohammeduzair.easypick.core.domain.pickStatus
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import com.mohammeduzair.easypick.core.model.Pick
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

private const val DEPOT = "depots/101"

internal fun startRoutes(): List<Route> =
    checkNotNull(resource("$DEPOT/routes.json")).getValue("routes").jsonArray.map { it.jsonObject.toRoute() }

/** Empty for a route the files don't know. */
internal fun startProducts(routeNumber: Int): List<Product> =
    resource("$DEPOT/routes/$routeNumber/products.json")
        ?.getValue("products")
        ?.jsonArray
        ?.map { it.jsonObject.toProduct() }
        .orEmpty()

internal fun startPapersSaved(): List<DailyPapersSaved> =
    checkNotNull(resource("$DEPOT/statistics/papers-saved.json")).getValue("days").jsonArray.map {
        val day = it.jsonObject
        DailyPapersSaved(LocalDate.parse(day.text("date")), day.getValue("sheets").jsonPrimitive.long)
    }

private fun resource(path: String): JsonObject? =
    MockApi::class.java.getResourceAsStream("/$path")?.use { stream ->
        Json.parseToJsonElement(stream.reader().readText()).jsonObject
    }

private fun JsonObject.toRoute() =
    Route(
        number = int("number"),
        name = text("name"),
        nameArabic = textOrNull("nameArabic"),
        groups = groups(),
        status = RouteStatus.valueOf(text("status")),
        lock = RouteLock.valueOf(text("lock")),
        productCount = int("productCount"),
    )

private fun JsonObject.toProduct(): Product {
    val unitsPerCrate = int("unitsPerCrate")
    val freshLoad = getValue("freshLoad").jsonObject.quantity()
    val picked = (get("picked") as? JsonObject)?.quantity()
    return Product(
        number = int("number"),
        name = text("name"),
        nameArabic = textOrNull("nameArabic"),
        barcode = textOrNull("barcode"),
        groups = groups(),
        unitsPerCrate = unitsPerCrate,
        truckStock = getValue("truckStock").jsonObject.quantity(),
        freshLoad = freshLoad,
        totalStock = getValue("totalStock").jsonObject.quantity(),
        pick = picked?.let { Pick(it, pickStatus(it, freshLoad, unitsPerCrate), sent = true) },
    )
}
