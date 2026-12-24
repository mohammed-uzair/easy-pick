package com.mohammeduzair.easypick.feature.picking.pick

import com.mohammeduzair.easypick.core.ui.FeedbackPlayer

internal class FakeFeedbackPlayer : FeedbackPlayer {
    var positiveCount = 0
        private set

    override suspend fun positive() {
        positiveCount++
    }

    var negativeCount = 0
        private set

    override suspend fun negative() {
        negativeCount++
    }
}
