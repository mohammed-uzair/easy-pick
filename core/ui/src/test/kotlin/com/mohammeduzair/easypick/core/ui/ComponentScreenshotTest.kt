package com.mohammeduzair.easypick.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.LayoutDirection
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.model.Category
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.testing.ScreenshotTest
import org.junit.Test
import org.robolectric.annotation.Config

private const val LARGE_FONT = 1.5f
private const val LARGEST_FONT = 2f

class ComponentScreenshotTest : ScreenshotTest() {
    @Test
    fun statusChips() = capture("status_chips") { StatusChips() }

    @Test
    fun statusChipsLargeFont() = capture("status_chips_large", fontScale = LARGE_FONT) { StatusChips() }

    @Test
    fun quantityText() = capture("quantity_text") { Quantities() }

    @Test
    fun quantityTextLargeFont() = capture("quantity_text_large", fontScale = LARGE_FONT) { Quantities() }

    @Test
    @Config(qualifiers = "+ar-rEG-ldrtl")
    fun quantityTextArabic() = capture("quantity_text_arabic", layoutDirection = LayoutDirection.Rtl) { Quantities() }

    @Test
    fun filterSheetRoutes() = capture("filter_sheet_routes") { Sheet(FilterOptions.ROUTES) }

    @Test
    fun filterSheetProducts() = capture("filter_sheet_products") { Sheet(FilterOptions.PRODUCTS) }

    @Test
    fun filterSheetLargeFont() = capture("filter_sheet_large", fontScale = LARGE_FONT) { Sheet(FilterOptions.PRODUCTS) }

    @Test
    @Config(qualifiers = "+ar-ldrtl")
    fun filterSheetArabic() =
        capture("filter_sheet_arabic", layoutDirection = LayoutDirection.Rtl) { Sheet(FilterOptions.ROUTES) }

    @Test
    fun searchInputButtons() =
        capture("search_input_buttons") {
            Padded { SearchInputButtons(onScan = {}, onSpeak = {}, speech = SpeechInput(isAvailable = true) {}) }
        }

    @Test
    @Config(qualifiers = "+h1600dp")
    fun catalogue() = capture("component_catalogue") { ComponentCatalogue() }

    @Test
    @Config(qualifiers = "+h2200dp")
    fun catalogueLargeFont() = capture("component_catalogue_large", fontScale = LARGE_FONT) { ComponentCatalogue() }

    @Test
    @Config(qualifiers = "+h2000dp")
    fun filterSheetLargestFont() =
        capture("filter_sheet_scale2", fontScale = LARGEST_FONT) { Sheet(FilterOptions.PRODUCTS) }

    @Test
    @Config(qualifiers = "+ar-ldrtl-h2000dp")
    fun filterSheetLargestFontArabic() =
        capture("filter_sheet_scale2_arabic", fontScale = LARGEST_FONT, layoutDirection = LayoutDirection.Rtl) {
            Sheet(FilterOptions.PRODUCTS)
        }

    @Test
    @Config(qualifiers = "+h3200dp")
    fun catalogueLargestFont() =
        capture("component_catalogue_scale2", fontScale = LARGEST_FONT) { ComponentCatalogue() }

    @Test
    @Config(qualifiers = "+ar-ldrtl-h3200dp")
    fun catalogueLargestFontArabic() =
        capture(
            "component_catalogue_scale2_arabic",
            fontScale = LARGEST_FONT,
            layoutDirection = LayoutDirection.Rtl,
        ) { ComponentCatalogue() }

    @Composable
    private fun StatusChips() {
        Padded {
            RouteStatus.entries.forEach { StatusChip(it) }
            PickStatus.entries.forEach { StatusChip(it) }
        }
    }

    @Composable
    private fun Quantities() {
        Padded {
            QuantityText(Quantity(crates = 4, pieces = 15))
            QuantityText(Quantity(crates = 1280, pieces = 0))
        }
    }

    @Composable
    private fun Sheet(options: FilterOptions) {
        FilterSheetContent(
            filter = ListFilter(categories = setOf(Category.Dairy), customerOnly = true),
            options = options,
            resultCount = 12,
            actions = FilterActions({}, {}, {}),
        )
    }

    @Composable
    private fun Padded(content: @Composable () -> Unit) {
        Column(
            modifier = Modifier.padding(EasyPickTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
        ) {
            content()
        }
    }
}
