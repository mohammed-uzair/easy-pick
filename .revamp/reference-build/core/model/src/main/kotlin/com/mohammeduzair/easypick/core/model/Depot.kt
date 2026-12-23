package com.mohammeduzair.easypick.core.model

data class Depot(
    val code: String,
    val name: String,
    val selection: SelectionState = SelectionState.NONE,
)

/** Where the user's choice of a depot stands on its way to the server. */
enum class SelectionState { NONE, PENDING, SELECTED, FAILED }
