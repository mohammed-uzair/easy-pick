package com.mohammeduzair.easypick.core.domain

private const val DECIMAL = 10

/** The same text with the digits of any script written as 0 to 9, as typed or spoken input needs. */
fun String.asciiDigits(): String =
    buildString {
        this@asciiDigits.forEach { character ->
            val digit = Character.digit(character, DECIMAL)
            append(if (digit < 0) character else '0' + digit)
        }
    }
