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
import androidx.compose.ui.tooling.preview.PreviewLightDark

/** @param activeCount number of filters in use; the badge is hidden at zero. */
@Composable
fun FilterButton(
    activeCount: Int,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier.size(EasyPickTheme.spacing.touchTarget)) {
        BadgedBox(badge = { if (activeCount > 0) Badge { Text(formattedNumber(activeCount)) } }) {
            Icon(painterResource(R.drawable.ic_filter), contentDescription = contentDescription)
        }
    }
}

@PreviewLightDark
@Composable
private fun FilterButtonPreview() {
    EasyPickTheme { FilterButton(activeCount = 2, onClick = {}, contentDescription = "Filter") }
}
