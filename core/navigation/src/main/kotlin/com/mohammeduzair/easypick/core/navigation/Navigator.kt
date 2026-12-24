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

    /** Like [navigate], but takes the place of a last destination of the same kind. */
    fun replaceTop(key: NavKey) {
        val stack = state.backStacks.getValue(state.topLevelKey)
        if (stack.last()::class == key::class) {
            stack[stack.lastIndex] = key
        } else {
            stack.add(key)
        }
    }

    /** Removes [key] and everything above it. The root of a tab stays. */
    fun closeFrom(key: NavKey) {
        val stack = state.backStacks.getValue(state.topLevelKey)
        val index = stack.lastIndexOf(key)
        if (index > 0) {
            while (stack.size > index) stack.removeLastOrNull()
        }
    }

    /**
     * Shows the tab named by the first of [keys] with exactly this back stack. Destinations that are
     * already there stay, so they keep their saved state.
     */
    fun openStack(keys: List<NavKey>) {
        val tab = keys.first()
        val stack = state.backStacks.getValue(tab)
        val kept = stack.zip(keys).takeWhile { (old, new) -> old == new }.size
        while (stack.size > kept) stack.removeLastOrNull()
        stack.addAll(keys.drop(kept))
        state.topLevelKey = tab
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
