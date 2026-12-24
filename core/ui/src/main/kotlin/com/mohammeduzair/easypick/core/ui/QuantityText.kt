package com.mohammeduzair.easypick.core.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.formattedNumber
import com.mohammeduzair.easypick.core.designsystem.tabular
import com.mohammeduzair.easypick.core.model.Quantity
import java.util.Locale

/** Shows crates and pieces as "4 / 15" and reads them out in words. */
@Composable
fun QuantityText(
    quantity: Quantity,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    val locale = LocalConfiguration.current.locales[0]
    val description = quantityDescription(quantity)
    Text(
        text = quantityFigures(quantity, locale),
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        // Crates stay first in right-to-left layouts, where the two numbers would otherwise swap places.
        style = style.tabular().copy(textDirection = TextDirection.Ltr),
    )
}

// Left-to-right marks: without them the slash joins Arabic-Indic digits in a right-to-left run and the numbers swap.
internal fun quantityFigures(
    quantity: Quantity,
    locale: Locale,
): String = "${formattedNumber(quantity.crates, locale)}\u200E / \u200E${formattedNumber(quantity.pieces, locale)}"

/** The quantity in words, such as "4 crates, 15 pieces". */
@Composable
@ReadOnlyComposable
fun quantityDescription(quantity: Quantity): String {
    val locale = LocalConfiguration.current.locales[0]
    return stringResource(
        R.string.quantity_spoken,
        pluralStringResource(R.plurals.quantity_crates, quantity.crates, formattedNumber(quantity.crates, locale)),
        pluralStringResource(R.plurals.quantity_pieces, quantity.pieces, formattedNumber(quantity.pieces, locale)),
    )
}

@PreviewLightDark
@Composable
private fun QuantityTextPreview() {
    EasyPickTheme { Surface { QuantityText(Quantity(crates = 4, pieces = 15)) } }
}
