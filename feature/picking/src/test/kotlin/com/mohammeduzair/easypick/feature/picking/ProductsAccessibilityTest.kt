package com.mohammeduzair.easypick.feature.picking

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.testing.assertAccessible
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp")
class ProductsAccessibilityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf(ProductsSamples.content)

    private fun show(first: ProductsState = ProductsSamples.content) {
        state = first
        composeRule.setContent { EasyPickTheme { ProductsScreen(state, onIntent = {}) } }
    }

    private fun change(next: ProductsState) {
        state = next
        composeRule.waitForIdle()
    }

    private val politeLiveRegion =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun assertOneRow(spoken: String) {
        composeRule.onNode(hasContentDescription(spoken) and hasClickAction()).assertExists()
    }

    @Test
    fun `every state has labelled controls of a touchable size`() {
        show()

        with(ProductsSamples) {
            listOf(
                loading,
                content,
                noMatch,
                empty,
                offline,
                failed,
                waiting,
                notSent,
                nothingPicked,
                confirmFinish,
                confirmLeave,
                confirmDiscard,
                content.copy(isFilterOpen = true),
            )
        }.forEach {
            change(it)
            composeRule.assertAccessible()
        }
    }

    @Test
    fun `a product row is read as one sentence`() {
        show()

        assertOneRow(
            "Product 1001, Butter Croissant, Done. Truck stock: 2 crates, 0 pieces. " +
                "Fresh load: 4 crates, 15 pieces. Total: 6 crates, 15 pieces",
        )
        composeRule
            .onNodeWithText("Butter Croissant", substring = true, useUnmergedTree = true)
            .assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "+ar-rEG")
    fun `a product row is read as one sentence in Arabic`() {
        show(ProductsSamples.arabicContent)

        assertOneRow(
            "منتج ١٠٠١، كرواسون بالزبدة، مكتمل. مخزون الشاحنة: صندوقان (٢)، ٠ قطعة. " +
                "الحمولة الطازجة: ٤ صناديق، ١٥ قطعة. الإجمالي: ٦ صناديق، ١٥ قطعة",
        )
    }

    @Test
    fun `every dialog announces its title`() {
        show()

        with(ProductsSamples) {
            listOf(
                nothingPicked to "Nothing picked",
                confirmFinish to "Finish route",
                confirmLeave to "Leave the route?",
                confirmDiscard to "Discard the picks?",
            )
        }.forEach { (dialog, title) ->
            change(dialog)
            composeRule
                .onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title))
                .assertExists()
        }
    }

    @Test
    fun `the progress and the sync state are announced politely`() {
        show()

        composeRule.onNodeWithText("1 of 3 picked").assert(politeLiveRegion)
        change(ProductsSamples.waiting)
        composeRule.onNodeWithText("Waiting to sync").assert(politeLiveRegion)
        change(ProductsSamples.notSent)
        composeRule.onNodeWithText("The picks were not sent").assert(politeLiveRegion)
    }
}
