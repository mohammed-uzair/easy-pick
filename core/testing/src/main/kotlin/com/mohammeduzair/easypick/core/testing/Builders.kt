package com.mohammeduzair.easypick.core.testing

import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.PendingSubmission
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.Pick
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Product
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.model.ThemeSetting
import kotlinx.datetime.LocalDate

// Each builder takes what tests vary most. Set any other field with `copy()`.

fun testRoute(
    number: Int = 140,
    name: String = "Route $number",
    groups: Set<ProductGroup> = setOf(ProductGroup.BAKERY),
    status: RouteStatus = RouteStatus.NOT_SERVED,
    lock: RouteLock = RouteLock.FREE,
): Route =
    Route(
        number = number,
        name = name,
        nameArabic = null,
        groups = groups,
        status = status,
        lock = lock,
        productCount = 12,
    )

fun testProduct(
    number: Int = 1001,
    name: String = "Product $number",
    unitsPerCrate: Int = 10,
    freshLoad: Quantity = Quantity(crates = 2, pieces = 0),
    pick: Pick? = null,
): Product =
    Product(
        number = number,
        name = name,
        nameArabic = null,
        barcode = null,
        groups = setOf(ProductGroup.BAKERY),
        unitsPerCrate = unitsPerCrate,
        truckStock = Quantity(crates = 0, pieces = 0),
        freshLoad = freshLoad,
        totalStock = Quantity(crates = 20, pieces = 0),
        pick = pick,
    )

fun testPick(
    quantity: Quantity = Quantity(crates = 2, pieces = 0),
    status: PickStatus = PickStatus.PICKED,
    sent: Boolean = false,
): Pick = Pick(quantity, status, sent)

fun testPendingSubmission(
    routeNumber: Int = 140,
    state: SubmissionState = SubmissionState.PENDING,
    errorCode: ApiErrorCode? = null,
): PendingSubmission = PendingSubmission(routeNumber, state, errorCode)

fun testAppSettings(
    depotCode: String = "101",
    salesDate: LocalDate? = null,
    routeGroup: ProductGroup? = null,
    theme: ThemeSetting = ThemeSetting.SYSTEM,
    onboardingCompleted: Boolean = false,
): AppSettings =
    AppSettings(
        depotCode = depotCode,
        salesDate = salesDate,
        routeGroup = routeGroup,
        theme = theme,
        onboardingCompleted = onboardingCompleted,
    )
