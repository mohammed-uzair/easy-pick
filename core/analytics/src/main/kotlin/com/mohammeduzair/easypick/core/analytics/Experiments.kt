package com.mohammeduzair.easypick.core.analytics

/** A change that is being tried out on part of the users. */
enum class Experiment(
    internal val flagKey: String,
) {
    PICK_FILL_TARGET("pick_fill_target"),
}

fun interface Experiments {
    /** Reading it counts as exposure, so call it only when the user is about to see the feature. */
    fun isTreatment(experiment: Experiment): Boolean
}
