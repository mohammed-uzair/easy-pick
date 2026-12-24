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

private val START_SERVING = Regex("""\bstart\s+serving\b""", RegexOption.IGNORE_CASE)

/** Recognisers may write a number digit by digit, with spaces in between. */
private val SPOKEN_NUMBER = Regex("""\d[\d\s]*""")

internal fun parseVoiceCommand(spoken: String): VoiceCommand {
    val command = START_SERVING.find(spoken) ?: return VoiceCommand.Search(spoken)
    val number =
        SPOKEN_NUMBER
            .find(spoken.asciiDigits(), command.range.last + 1)
            ?.value
            ?.filterNot(Char::isWhitespace)
            ?.toIntOrNull()
    return number?.let(VoiceCommand::Serve) ?: VoiceCommand.ServeWithoutNumber
}
