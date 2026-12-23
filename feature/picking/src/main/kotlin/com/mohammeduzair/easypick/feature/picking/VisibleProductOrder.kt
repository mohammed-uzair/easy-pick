package com.mohammeduzair.easypick.feature.picking

import dagger.hilt.android.scopes.ActivityRetainedScoped
import javax.inject.Inject

/**
 * The product numbers of each route in the order the list showed them when a product was opened, so that
 * "next" and "previous" follow what the picker saw. Empty after the process was recreated.
 */
@ActivityRetainedScoped
internal class VisibleProductOrder
    @Inject
    constructor() {
        private val orders = mutableMapOf<Int, List<Int>>()

        operator fun get(routeNumber: Int): List<Int> = orders[routeNumber].orEmpty()

        operator fun set(
            routeNumber: Int,
            productNumbers: List<Int>,
        ) {
            orders[routeNumber] = productNumbers
        }
    }
