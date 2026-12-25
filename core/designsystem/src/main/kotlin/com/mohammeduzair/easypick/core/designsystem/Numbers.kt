package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.format.FormatStyle
import java.util.Locale

/** A count in the digits and grouping of the app language. */
@Composable
fun formattedNumber(value: Int): String = formattedNumber(value, currentLocale())

fun formattedNumber(
    value: Int,
    locale: Locale,
): String = NumberFormat.getIntegerInstance(locale).format(value)

/** A route, product, depot or ticket number: digits of the app language, never grouped. */
@Composable
fun formattedId(id: Int): String = formattedId(id, currentLocale())

fun formattedId(
    id: Int,
    locale: Locale,
): String = formattedId(id.toString(), locale)

/** Like [formattedId] for a number; leading zeros and any other characters stay. */
@Composable
fun formattedId(id: String): String = formattedId(id, currentLocale())

fun formattedId(
    id: String,
    locale: Locale,
): String {
    val zero = DecimalFormatSymbols.getInstance(locale).zeroDigit
    return buildString {
        id.forEach { character ->
            val digit = Character.digit(character, DECIMAL)
            append(if (digit < 0) character else zero + digit)
        }
    }
}

/** A date in the words and digits of the app language. */
@Composable
fun formattedDate(
    date: LocalDate,
    style: FormatStyle,
): String = formattedDate(date, style, currentLocale())

fun formattedDate(
    date: LocalDate,
    style: FormatStyle,
    locale: Locale,
): String =
    DateTimeFormatter
        .ofLocalizedDate(style)
        .withLocale(locale)
        .withDecimalStyle(DecimalStyle.of(locale))
        .format(date.toJavaLocalDate())

private const val DECIMAL = 10

@Composable
private fun currentLocale(): Locale = LocalConfiguration.current.locales[0]
