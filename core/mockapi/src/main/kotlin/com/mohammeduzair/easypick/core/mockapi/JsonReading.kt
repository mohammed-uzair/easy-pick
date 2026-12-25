package com.mohammeduzair.easypick.core.mockapi

import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.Quantity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal fun JsonObject.int(key: String): Int = getValue(key).jsonPrimitive.int

internal fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

internal fun JsonObject.textOrNull(key: String): String? = get(key)?.jsonPrimitive?.contentOrNull

internal fun JsonObject.quantity() = Quantity(crates = int("crates"), pieces = int("pieces"))

internal fun JsonObject.groups(): Set<ProductGroup> =
    getValue("groups").jsonArray.map { ProductGroup.valueOf(it.jsonPrimitive.content) }.toSet()

/** The picked amount by product number, or null when the body is not a pick list. */
internal fun parsePicks(body: String): Map<Int, Quantity>? =
    try {
        Json.parseToJsonElement(body).jsonObject.getValue("picks").jsonArray.associate { element ->
            val pick = element.jsonObject
            val quantity = pick.quantity()
            require(quantity.crates >= 0 && quantity.pieces >= 0)
            pick.int("productNumber") to quantity
        }
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: NoSuchElementException) {
        null
    }
