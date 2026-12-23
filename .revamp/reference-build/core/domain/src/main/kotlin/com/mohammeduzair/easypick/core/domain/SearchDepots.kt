package com.mohammeduzair.easypick.core.domain

import com.mohammeduzair.easypick.core.model.Depot

/** Matches the start of the code or any part of the name. A blank query matches everything. */
fun List<Depot>.matching(query: String): List<Depot> {
    val text = query.trim()
    if (text.isEmpty()) return this
    return filter { it.code.startsWith(text) || it.name.contains(text, ignoreCase = true) }
}
