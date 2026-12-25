package com.mohammeduzair.easypick.feature.picking.pick

import com.mohammeduzair.easypick.core.analytics.AnalyticsTracker
import com.mohammeduzair.easypick.core.ui.FeedbackPlayer
import com.mohammeduzair.easypick.feature.picking.VisibleProductOrder
import javax.inject.Inject
import kotlin.time.Clock

/** What the pick sheet uses besides the products and its own saved state. */
internal class PickSheetServices
    @Inject
    constructor(
        val visibleOrder: VisibleProductOrder,
        val feedback: FeedbackPlayer,
        val tracker: AnalyticsTracker,
        val clock: Clock,
    )
