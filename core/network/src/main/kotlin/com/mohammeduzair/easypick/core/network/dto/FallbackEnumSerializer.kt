package com.mohammeduzair.easypick.core.network.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.util.logging.Logger

/** Reads a value this version does not know as [fallback], so a newer server does not break a whole answer. */
internal open class FallbackEnumSerializer<E : Enum<E>>(
    private val generated: KSerializer<E>,
    private val entries: List<E>,
    private val fallback: E,
) : KSerializer<E> {
    override val descriptor: SerialDescriptor = generated.descriptor

    override fun serialize(
        encoder: Encoder,
        value: E,
    ) = generated.serialize(encoder, value)

    override fun deserialize(decoder: Decoder): E {
        val name = decoder.decodeString()
        return entries.getOrElse(descriptor.getElementIndex(name)) {
            Logger.getLogger(descriptor.serialName).warning("Unknown value: $name")
            fallback
        }
    }
}
