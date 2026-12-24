package com.mohammeduzair.easypick

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.mohammeduzair.easypick.core.navigation.BottomSheetSceneStrategy
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.HomeKey
import com.mohammeduzair.easypick.core.navigation.PickKey
import com.mohammeduzair.easypick.core.navigation.ProductsKey
import com.mohammeduzair.easypick.core.navigation.RoutesKey
import com.mohammeduzair.easypick.core.navigation.SettingsKey
import com.mohammeduzair.easypick.core.navigation.StatisticsKey
import com.mohammeduzair.easypick.core.navigation.TicketKey
import com.mohammeduzair.easypick.core.navigation.detailPane
import com.mohammeduzair.easypick.core.navigation.listPane

internal const val HOME_SCREEN = "home stand-in"
internal const val LIST_SCREEN = "list stand-in"
internal const val NO_PRODUCT = "no product stand-in"
internal const val REPORT_SCREEN = "report stand-in"

/** Stand in for the screens of the features, which need Hilt. */
internal val standInScreens: EntryBuilder = { _ ->
    entry<HomeKey> { StandIn(HOME_SCREEN) }
    entry<RoutesKey> { StandIn("routes stand-in") }
    entry<StatisticsKey> { StandIn("statistics stand-in") }
    entry<SettingsKey> { StandIn("settings stand-in") }
    entry<TicketKey> { StandIn(REPORT_SCREEN) }
    entry<ProductsKey>(metadata = listPane { StandIn(NO_PRODUCT) }) { StandIn(LIST_SCREEN) }
    entry<PickKey>(metadata = detailPane() + BottomSheetSceneStrategy.bottomSheet()) { PickStandIn() }
}

@Composable
private fun StandIn(
    text: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().safeDrawingPadding(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text)
    }
}

/** Holds a quantity that only survives if the destination keeps its saved state. */
@Composable
private fun PickStandIn(modifier: Modifier = Modifier) {
    var quantity by rememberSaveable { mutableIntStateOf(0) }
    Column(modifier) {
        Button(onClick = { quantity++ }) { Text("quantity $quantity") }
    }
}
