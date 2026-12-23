package com.mohammeduzair.easypick.feature.tickets

internal class FakePictureAccess : PictureAccess {
    val held = mutableSetOf<String>()

    override fun keep(addresses: List<String>) {
        held += addresses
    }

    override fun releaseAllExcept(addresses: List<String>) {
        held.retainAll(addresses.toSet())
    }
}
