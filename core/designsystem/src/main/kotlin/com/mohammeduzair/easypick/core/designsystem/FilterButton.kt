package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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
    Box(modifier, contentAlignment = Alignment.Center) {
        IconButton(onClick = onClick, modifier = Modifier.size(EasyPickTheme.spacing.touchTarget)) {
            Icon(painterResource(R.drawable.ic_filter), contentDescription = description)
        }
        // Outside the button, which clips its content and would cut a badge that grows with the font size.
        if (activeCount > 0) {
            // The description of the icon already says the number.
            BadgedBox(badge = { Badge { Text(count, Modifier.clearAndSetSemantics {}) } }) {
                // As large as the icon, so the badge sits on its corner.
                Spacer(Modifier.size(EasyPickTheme.spacing.large))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun FilterButtonPreview() {
    EasyPickTheme { FilterButton(activeCount = 2, onClick = {}, contentDescription = "Filter") }
}
