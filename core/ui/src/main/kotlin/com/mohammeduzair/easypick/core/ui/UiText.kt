package com.mohammeduzair.easypick.core.ui

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.LocalResources

/** Text chosen outside a composition, turned into words only where it is shown. */
@Immutable
sealed interface UiText {
    data class Resource(
        @param:StringRes val id: Int,
        val args: List<Any> = emptyList(),
    ) : UiText

    /** @param quantity picks the form; it is also the only argument unless [args] says otherwise. */
    data class Plural(
        @param:PluralsRes val id: Int,
        val quantity: Int,
        val args: List<Any> = listOf(quantity),
    ) : UiText

    data class Plain(
        val text: String,
    ) : UiText
}

fun UiText.resolve(resources: Resources): String =
    when (this) {
        is UiText.Resource -> resources.getString(id, *Array(args.size, args::get))
        is UiText.Plural -> resources.getQuantityString(id, quantity, *Array(args.size, args::get))
        is UiText.Plain -> text
    }

@Composable
fun UiText.asString(): String = resolve(LocalResources.current)
