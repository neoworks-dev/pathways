package dev.neoworks.pathways.core.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.DoubleArraySerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** Encodes a [BoundingBox] as `[west, south, east, north]`. */
internal object BoundingBoxSerializer : KSerializer<BoundingBox> {
    private val delegate = DoubleArraySerializer()

    override val descriptor: SerialDescriptor = SerialDescriptor("BoundingBox", delegate.descriptor)

    override fun serialize(encoder: Encoder, value: BoundingBox) {
        encoder.encodeSerializableValue(delegate, doubleArrayOf(value.west, value.south, value.east, value.north))
    }

    override fun deserialize(decoder: Decoder): BoundingBox {
        val values = decoder.decodeSerializableValue(delegate)
        require(values.size == 4) { "bbox needs 4 numbers [west, south, east, north], got ${values.size}" }
        return BoundingBox(west = values[0], south = values[1], east = values[2], north = values[3])
    }
}
