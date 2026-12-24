package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.PreviewLightDark

/**
 * @param activeCount number of filters in use; the badge is hidden at zero.
 * @param contentDescription the name of the button. A screen reader also hears [activeCount] after it.
 */
@Composable
fun FilterButton(
    activeCount: Int,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val count = formattedNumber(activeCount)
    val description =
        if (activeCount > 0) {
            stringResource(R.string.filter_button_active, contentDescription, count)
        } else {
            contentDescription
        }
    IconButton(onClick = onClick, modifier = modifier.size(EasyPickTheme.spacing.touchTarget)) {
        BadgedBox(
            badge = {
                // The description of the icon already says the number.
                if (activeCount > 0) Badge { Text(count, Modifier.clearAndSetSemantics {}) }
            },
        ) {
            Icon(painterResource(R.drawable.ic_filter), contentDescription = description)
        }
    }
}

@PreviewLightDark
@Composable
private fun FilterButtonPreview() {
    EasyPickTheme { FilterButton(activeCount = 2, onClick = {}, contentDescription = "Filter") }
}
