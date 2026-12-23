package com.mohammeduzair.easypick.feature.settings

/** The languages of the app. A null tag follows the system. */
internal enum class LanguageOption(
    val tag: String?,
) {
    SYSTEM(null),
    ENGLISH("en"),
    ARABIC("ar"),
}

/** @param tags the language tags set for this app, the preferred one first, empty when none is set. */
internal fun languageOf(tags: String): LanguageOption {
    val language = tags.substringBefore(',').substringBefore('-')
    return LanguageOption.entries.firstOrNull { it.tag == language } ?: LanguageOption.SYSTEM
}
