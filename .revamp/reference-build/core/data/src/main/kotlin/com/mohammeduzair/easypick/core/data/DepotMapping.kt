package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.database.DepotEntity
import com.mohammeduzair.easypick.core.database.DepotWithSelection
import com.mohammeduzair.easypick.core.model.Depot
import com.mohammeduzair.easypick.core.model.SelectionState

internal fun Depot.toEntity() = DepotEntity(code = code, name = name)

internal fun DepotWithSelection.toModel() =
    Depot(code = depot.code, name = depot.name, selection = selectionState ?: SelectionState.NONE)
