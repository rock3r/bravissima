package dev.sebastiano.bravissima.protocol.wire

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * Splits a byte stream of concatenated JSON objects into complete [JsonObject]s.
 *
 * The soundbar's TCP control protocol (port 33336) sends reply/notify objects back-to-back
 * with no reliable delimiter — one read may contain half an object, one object, or several
 * objects (and unsolicited notifications can sit between a request's result and the next
 * read). UTF-8 multi-byte sequences never contain JSON structural bytes, so scanning at the
 * byte level and decoding complete objects is safe.
 */
class JsonObjectStreamDecoder(
    private val maxObjectBytes: Int = DEFAULT_MAX_OBJECT_BYTES,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    private var buffer = ByteArray(512)
    private var length = 0
    private var objectStart = -1
    private var depth = 0
    private var inString = false
    private var escaped = false
    private var skippingGarbage = false

    /** Feed raw bytes; returns every complete top-level JSON object that became available. */
    fun feed(chunk: ByteArray, offset: Int = 0, count: Int = chunk.size): List<JsonObject> {
        val out = ArrayList<JsonObject>()
        var i = offset
        val end = offset + count
        while (i < end) {
            val b = chunk[i++].toInt() and 0xFF
            append(b)
            if (objectStart < 0) {
                // Outside an object: only '{' starts one; whitespace is ignored.
                if (b == BRACE_OPEN) {
                    objectStart = length - 1
                    depth = 1
                    inString = false
                    escaped = false
                    skippingGarbage = false
                } else if (b != SPACE && b != TAB && b != LF && b != CR) {
                    // Tolerate stray bytes/noise between objects instead of wedging the stream.
                    skippingGarbage = true
                }
                continue
            }
            if (inString) {
                when {
                    escaped -> escaped = false
                    b == BACKSLASH -> escaped = true
                    b == QUOTE -> inString = false
                }
                continue
            }
            when (b) {
                QUOTE -> inString = true
                BRACE_OPEN -> depth += 1
                BRACE_CLOSE -> {
                    depth -= 1
                    if (depth == 0) {
                        val raw = buffer.copyOfRange(objectStart, length)
                        objectStart = -1
                        if (raw.size > maxObjectBytes) {
                            reset()
                        } else {
                            runCatching { json.parseToJsonElement(raw.decodeToString()) as? JsonObject }
                                .getOrNull()
                                ?.let(out::add)
                            // Drop consumed bytes while preserving any bytes after the object.
                            compact()
                        }
                    }
                }
            }
            if (objectStart >= 0 && (length - objectStart) > maxObjectBytes) {
                reset()
            }
        }
        return out
    }

    /** Clear any partial object and buffered noise. */
    fun reset() {
        length = 0
        objectStart = -1
        depth = 0
        inString = false
        escaped = false
        skippingGarbage = false
    }

    private fun append(b: Int) {
        if (length == buffer.size) {
            buffer = buffer.copyOf(maxOf(buffer.size * 2, length + 1))
        }
        buffer[length++] = b.toByte()
    }

    private fun compact() {
        if (objectStart < 0) {
            length = 0
        } else if (objectStart > 0) {
            val remaining = length - objectStart
            System.arraycopy(buffer, objectStart, buffer, 0, remaining)
            length = remaining
            objectStart = 0
            // depth/inString/escaped belong to the object being parsed; they survive compaction.
            // If there is no object in progress, reset length (handled above).
        }
    }

    private companion object {
        const val DEFAULT_MAX_OBJECT_BYTES = 64 * 1024
        const val BRACE_OPEN = 0x7B
        const val BRACE_CLOSE = 0x7D
        const val QUOTE = 0x22
        const val BACKSLASH = 0x5C
        const val SPACE = 0x20
        const val TAB = 0x09
        const val LF = 0x0A
        const val CR = 0x0D
    }
}
