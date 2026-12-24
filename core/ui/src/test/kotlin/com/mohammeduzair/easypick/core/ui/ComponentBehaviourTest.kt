package com.mohammeduzair.easypick.core.ui

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.model.Category
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.ProductType
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.RouteStatus
import com.mohammeduzair.easypick.core.model.SortField
import com.mohammeduzair.easypick.core.testing.assertAccessible
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h891dp")
class ComponentBehaviourTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val changes = mutableListOf<ListFilter>()
    private var resets = 0
    private var dismissals = 0

    private fun showSheet(filter: ListFilter) {
        composeRule.setContent {
            EasyPickTheme {
                FilterSheet(
                    filter = filter,
                    options = FilterOptions.PRODUCTS,
                    resultCount = 12,
                    actions =
                        FilterActions(
                            onChange = { changes += it },
                            onReset = { resets++ },
                            onDismiss = { dismissals++ },
                        ),
                )
            }
        }
        composeRule.assertAccessible()
    }

    private fun tap(text: String) {
        composeRule.onNodeWithText(text).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `each choice changes only its own part of the filter`() {
        val filter = ListFilter(categories = setOf(Category.Dairy))
        showSheet(filter)

        listOf("Status", "Descending", "Bakery", "Dairy", "IPNC", "Customer only").forEach(::tap)

        assertThat(changes)
            .containsExactly(
                filter.copy(sortField = SortField.Status),
                filter.copy(descending = true),
                filter.copy(categories = setOf(Category.Dairy, Category.Bakery)),
                filter.copy(categories = emptySet()),
                filter.copy(types = setOf(ProductType.IPNC)),
                filter.copy(customerOnly = true),
            ).inOrder()
        composeRule.assertAccessible()
    }

    @Test
    fun `reset and show results are separate actions`() {
        showSheet(ListFilter())

        tap("Reset")
        tap("Show 12 results")

        assertThat(resets).isEqualTo(1)
        assertThat(dismissals).isEqualTo(1)
        assertThat(changes).isEmpty()
        composeRule.assertAccessible()
    }

    @Test
    fun `a product list is sorted by product labels`() {
        showSheet(ListFilter())

        composeRule.onNodeWithText("Product number").assertIsDisplayed()
        composeRule.onNodeWithText("Route number").assertDoesNotExist()
    }

    @Test
    fun `a quantity is read out in words`() {
        composeRule.setContent {
            EasyPickTheme {
                Column {
                    QuantityText(Quantity(crates = 4, pieces = 15))
                    QuantityText(Quantity(crates = 1, pieces = 1))
                    QuantityText(Quantity(crates = 1280, pieces = 0))
                }
            }
        }

        composeRule.onNodeWithContentDescription("4 crates, 15 pieces").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("1 crate, 1 piece").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("1,280 crates, 0 pieces").assertIsDisplayed()
        composeRule.assertAccessible()
    }

    @Test
    fun `a status chip is read as part of the row around it`() {
        composeRule.setContent {
            EasyPickTheme {
                val target = EasyPickTheme.spacing.touchTarget
                Row(Modifier.sizeIn(minWidth = target, minHeight = target).clickable {}) {
                    StatusChip(RouteStatus.SERVED)
                }
            }
        }

        composeRule.onNodeWithText("Done").assertHasClickAction()
        composeRule.assertAccessible()
    }

    @Test
    fun `a row can name a status and a quantity in the same words`() {
        composeRule.setContent {
            EasyPickTheme {
                Column {
                    Text("Route: ${statusLabel(RouteStatus.SERVING)}")
                    Text("Product: ${statusLabel(PickStatus.PARTIALLY_PICKED)}")
                    Text("Total: ${quantityDescription(Quantity(crates = 2, pieces = 1))}")
                }
            }
        }

        composeRule.onNodeWithText("Route: In progress").assertIsDisplayed()
        composeRule.onNodeWithText("Product: Partial").assertIsDisplayed()
        composeRule.onNodeWithText("Total: 2 crates, 1 piece").assertIsDisplayed()
        composeRule.assertAccessible()
    }

    private fun assertSheetTitled(title: String) {
        composeRule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)).assertExists()
    }

    @Test
    fun `the filter sheet is announced by its title`() {
        showSheet(ListFilter())

        assertSheetTitled("Filter and sort")
    }

    @Test
    @Config(qualifiers = "+ar")
    fun `the filter sheet is announced by its title in Arabic`() {
        showSheet(ListFilter())

        assertSheetTitled("التصفية والترتيب")
    }
}
