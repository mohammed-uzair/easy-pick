package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark

/** @param onBack null on a top level screen, which then has no back button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EasyPickTopBar(
    title: String,
    onBack: (() -> Unit)?,
    backDescription: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    // The bar has a fixed height: it grows only for a title that needs the second line.
    var isTall by remember(title) { mutableStateOf(false) }
    val twoLines = with(LocalDensity.current) { (MaterialTheme.typography.titleLarge.lineHeight * 2).toDp() }
    val height = TopAppBarDefaults.TopAppBarExpandedHeight
    TopAppBar(
        title = {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (it.lineCount > 1 || it.hasVisualOverflow) isTall = true },
            )
        },
        expandedHeight = if (isTall) maxOf(height, twoLines + EasyPickTheme.spacing.small) else height,
        modifier = modifier,
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = backDescription)
                }
            }
        },
        actions = actions,
    )
}

@PreviewLightDark
@Composable
private fun EasyPickTopBarPreview() {
    EasyPickTheme { EasyPickTopBar(title = "Title", onBack = {}, backDescription = "Back") }
}
