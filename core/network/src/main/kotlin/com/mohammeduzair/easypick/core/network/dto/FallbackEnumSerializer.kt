package com.mohammeduzair.easypick.core.network.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.encoding.Decoder
import java.util.logging.Logger

/** Reads a value this version does not know as [fallback], so a newer server does not break a whole answer. */
internal open class FallbackEnumSerializer<E : Enum<E>>(
    generated: KSerializer<E>,
    private val entries: List<E>,
    private val fallback: E,
) : KSerializer<E> by generated {
    override fun deserialize(decoder: Decoder): E {
        val name = decoder.decodeString()
        return entries.getOrElse(descriptor.getElementIndex(name)) {
            Logger.getLogger(descriptor.serialName).warning("Unknown value: $name")
            fallback
        }
    }
}
