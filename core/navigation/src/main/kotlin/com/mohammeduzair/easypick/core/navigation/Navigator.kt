package com.mohammeduzair.easypick.core.navigation

import androidx.navigation3.runtime.NavKey

class Navigator(
    private val state: NavigationState,
) {
    fun navigate(key: NavKey) {
        if (key in state.backStacks.keys) {
            state.topLevelKey = key
        } else {
            state.backStacks.getValue(state.topLevelKey).add(key)
        }
    }

    fun goBack() {
        val stack = state.backStacks.getValue(state.topLevelKey)
        if (stack.last() == state.topLevelKey) {
            state.topLevelKey = state.startKey
        } else {
            stack.removeLastOrNull()
        }
    }
}
