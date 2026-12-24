package com.mohammeduzair.easypick.core.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NavigatorTest {
    private val state =
        NavigationState(
            startKey = HomeKey,
            topLevelKey = mutableStateOf<NavKey>(HomeKey),
            backStacks = listOf(HomeKey, RoutesKey).associateWith { NavBackStack<NavKey>(it) },
        )
    private val navigator = Navigator(state)

    private fun stack(tab: NavKey): List<NavKey> = state.backStacks.getValue(tab).toList()

    @Test
    fun `a destination is added to the current tab`() {
        navigator.navigate(RoutesKey)
        navigator.navigate(ProductsKey(routeNumber = 140))

        assertThat(stack(RoutesKey)).containsExactly(RoutesKey, ProductsKey(140)).inOrder()
        assertThat(stack(HomeKey)).containsExactly(HomeKey)
    }

    @Test
    fun `a tab switch keeps the other back stacks`() {
        navigator.navigate(SettingsKey)
        navigator.navigate(RoutesKey)
        navigator.navigate(ProductsKey(routeNumber = 140))

        navigator.navigate(HomeKey)
        assertThat(state.topLevelKey).isEqualTo(HomeKey)
        navigator.navigate(RoutesKey)

        assertThat(stack(HomeKey)).containsExactly(HomeKey, SettingsKey).inOrder()
        assertThat(stack(RoutesKey)).containsExactly(RoutesKey, ProductsKey(140)).inOrder()
    }

    @Test
    fun `back removes the last destination of the tab`() {
        navigator.navigate(RoutesKey)
        navigator.navigate(ProductsKey(routeNumber = 140))

        navigator.goBack()

        assertThat(state.topLevelKey).isEqualTo(RoutesKey)
        assertThat(stack(RoutesKey)).containsExactly(RoutesKey)
    }

    @Test
    fun `back on a tab returns to Home`() {
        navigator.navigate(RoutesKey)

        navigator.goBack()

        assertThat(state.topLevelKey).isEqualTo(HomeKey)
        assertThat(stack(RoutesKey)).containsExactly(RoutesKey)
    }

    @Test
    fun `back on Home keeps Home on the stack`() {
        navigator.goBack()

        assertThat(state.topLevelKey).isEqualTo(HomeKey)
        assertThat(stack(HomeKey)).containsExactly(HomeKey)
    }

    @Test
    fun `replacing the top swaps a destination of the same kind`() {
        navigator.navigate(PickKey(routeNumber = 140, productNumber = 1))

        navigator.replaceTop(PickKey(routeNumber = 140, productNumber = 2))

        assertThat(stack(HomeKey)).containsExactly(HomeKey, PickKey(140, 2)).inOrder()
    }

    @Test
    fun `replacing the top adds to a destination of another kind`() {
        navigator.navigate(ProductsKey(routeNumber = 140))

        navigator.replaceTop(PickKey(routeNumber = 140, productNumber = 1))

        assertThat(stack(HomeKey)).containsExactly(HomeKey, ProductsKey(140), PickKey(140, 1)).inOrder()
    }

    @Test
    fun `closing from a destination removes it and everything above`() {
        navigator.navigate(RoutesKey)
        navigator.navigate(ProductsKey(routeNumber = 140))
        navigator.navigate(PickKey(routeNumber = 140, productNumber = 1))

        navigator.closeFrom(ProductsKey(routeNumber = 140))

        assertThat(stack(RoutesKey)).containsExactly(RoutesKey)
    }

    @Test
    fun `closing from an absent destination or the root changes nothing`() {
        navigator.navigate(ProductsKey(routeNumber = 140))

        navigator.closeFrom(ProductsKey(routeNumber = 7))
        navigator.closeFrom(HomeKey)

        assertThat(stack(HomeKey)).containsExactly(HomeKey, ProductsKey(140)).inOrder()
    }
}
