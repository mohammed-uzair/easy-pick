package com.mohammeduzair.easypick.core.ui

/** Tells a picker who is not looking at the screen how an action went. */
interface FeedbackPlayer {
    /** A vibration, and a tone unless sounds are switched off. */
    suspend fun positive()

    /** A double vibration, and a tone unless sounds are switched off. */
    suspend fun negative()
}
