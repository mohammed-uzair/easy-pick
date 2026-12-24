package com.mohammeduzair.easypick.feature.routes

import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

/** One state per thing the screen can look like. Previews and screenshot tests both use them. */
internal object RoutesSamples {
    private val routes =
        persistentListOf(
            RouteItem(129, "Harbour Bakeries", RouteStatus.NOT_SERVED, RouteLock.FREE, null),
            RouteItem(140, "North Market", RouteStatus.SERVING, RouteLock.HELD_BY_ME, null),
            RouteItem(
                152,
                "Old Town Cafés and Corner Shops",
                RouteStatus.PARTIALLY_SERVED,
                RouteLock.FREE,
                SubmissionState.PENDING,
            ),
            RouteItem(
                163,
                "Airport",
                RouteStatus.SERVED,
                RouteLock.FREE,
                SubmissionState.FAILED,
            ),
        )

    private val arabicNames = listOf("مخابز الميناء", "سوق الشمال", "مقاهي المدينة القديمة", "المطار")

    val loading = RoutesState()
    val content =
        RoutesState(isLoading = false, routes = routes, servedCount = 1, servingCount = 1, totalCount = 4)
    val noMatch =
        content.copy(
            routes = persistentListOf(),
            query = "999",
            filter = ListFilter(customerOnly = true),
        )
    val empty = RoutesState(isLoading = false)
    val offline = content.copy(error = AppError.Offline)
    val arabic =
        offline.copy(routes = routes.zip(arabicNames) { route, name -> route.copy(name = name) }.toImmutableList())
    val failed = RoutesState(isLoading = false, error = AppError.Offline)
    val claiming = content.copy(claimingRoute = 129)
    val confirm = content.copy(dialog = RoutesDialog.ConfirmClaim(129))
    val served = content.copy(dialog = RoutesDialog.AlreadyServed(163))
    val locked = content.copy(dialog = RoutesDialog.LockedByOther(140))
}
