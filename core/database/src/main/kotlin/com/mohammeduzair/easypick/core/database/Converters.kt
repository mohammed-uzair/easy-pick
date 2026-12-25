package com.mohammeduzair.easypick.core.database

import androidx.room3.ColumnTypeConverter
import com.mohammeduzair.easypick.core.model.ProductGroup
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

internal class Converters {
    @ColumnTypeConverter
    fun groupsToText(groups: Set<ProductGroup>): String = groups.joinToString(SEPARATOR) { it.name }

    @ColumnTypeConverter
    fun textToGroups(text: String): Set<ProductGroup> =
        text
            .split(SEPARATOR)
            .filter { it.isNotEmpty() }
            .mapTo(mutableSetOf()) { ProductGroup.valueOf(it) }

    @ColumnTypeConverter
    fun instantToMillis(instant: Instant): Long = instant.toEpochMilliseconds()

    @ColumnTypeConverter
    fun millisToInstant(millis: Long): Instant = Instant.fromEpochMilliseconds(millis)

    @ColumnTypeConverter
    fun dateToText(date: LocalDate): String = date.toString()

    @ColumnTypeConverter
    fun textToDate(text: String): LocalDate = LocalDate.parse(text)

    private companion object {
        const val SEPARATOR = ","
    }
}
