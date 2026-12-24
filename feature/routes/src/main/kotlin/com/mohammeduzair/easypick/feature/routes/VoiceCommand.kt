package com.mohammeduzair.easypick.feature.routes

import com.mohammeduzair.easypick.core.domain.asciiDigits

/** What was said into the route search. */
internal sealed interface VoiceCommand {
    data class Serve(
        val number: Int,
    ) : VoiceCommand

    data object ServeWithoutNumber : VoiceCommand

    data class Search(
        val text: String,
    ) : VoiceCommand
}

/**
 * "start serving", or in Arabic "serve route" as the noun or the order to do it. The Arabic words are
 * bounded by letters, because what `\b` counts as a word differs between Java versions.
 */
private val SERVE_COMMAND =
    Regex("""\bstart\s+serving\b|(?<!\p{L})(?:تجهيز|جهّ?ز)\s+(?:ال)?مسار(?!\p{L})""", RegexOption.IGNORE_CASE)

/** Recognisers may write a number digit by digit, with spaces in between. */
private val SPOKEN_NUMBER = Regex("""\d[\d\s]*""")

internal fun parseVoiceCommand(spoken: String): VoiceCommand {
    val command = SERVE_COMMAND.find(spoken) ?: return VoiceCommand.Search(spoken)
    val number =
        SPOKEN_NUMBER
            .find(spoken.asciiDigits(), command.range.last + 1)
            ?.value
            ?.filterNot(Char::isWhitespace)
            ?.toIntOrNull()
    return number?.let(VoiceCommand::Serve) ?: VoiceCommand.ServeWithoutNumber
}
