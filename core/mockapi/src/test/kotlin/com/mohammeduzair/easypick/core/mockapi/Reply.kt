package com.mohammeduzair.easypick.core.mockapi

import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.Quantity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

private val client = OkHttpClient()

internal class Reply(
    val status: Int,
    val contentType: String?,
    val body: String,
) {
    val json: JsonObject get() = Json.parseToJsonElement(body).jsonObject

    fun text(key: String): String = json.getValue(key).jsonPrimitive.content

    /** The entry with this number in the list under [key]. */
    fun entry(
        key: String,
        number: Int,
    ): JsonObject =
        json
            .getValue(key)
            .jsonArray
            .map { it.jsonObject }
            .single { it.text("number") == number.toString() }
}

internal fun MockApi.send(
    method: String,
    path: String,
    body: String = "",
): Reply {
    val requestBody = if (method == "GET") null else body.toRequestBody()
    val request =
        Request
            .Builder()
            .url(baseUrl + path)
            .method(method, requestBody)
            .build()
    return client.newCall(request).execute().use {
        Reply(it.code, it.header("Content-Type"), it.body.string())
    }
}

internal fun MockApi.claim(route: Int) = send("PUT", "depots/101/routes/$route/lock")

internal fun MockApi.unlock(route: Int) = send("DELETE", "depots/101/routes/$route/lock")

/** Each pick is a product number and its number of crates. */
internal fun MockApi.submit(
    route: Int,
    vararg picks: Pair<Int, Int>,
): Reply {
    val list = picks.joinToString { (number, crates) -> """{"productNumber":$number,"crates":$crates,"pieces":0}""" }
    return send("PUT", "depots/101/routes/$route/picks", """{"picks":[$list]}""")
}

/** A product with a fresh load of two crates. */
internal fun product(number: Int) =
    Product(
        number = number,
        name = "Product $number",
        nameArabic = null,
        barcode = null,
        groups = setOf(ProductGroup.DAIRY),
        unitsPerCrate = 12,
        truckStock = Quantity(0, 0),
        freshLoad = Quantity(2, 0),
        totalStock = Quantity(2, 0),
        pick = null,
    )
