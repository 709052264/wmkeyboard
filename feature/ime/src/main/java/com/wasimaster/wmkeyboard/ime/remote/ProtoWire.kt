package com.wasimaster.wmkeyboard.ime.remote

import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream

internal fun writeVarint(out: OutputStream, value: Long) {
    var v = value
    while (true) {
        if (v and 0x7FL.inv() == 0L) {
            out.write(v.toInt())
            return
        }
        out.write(((v and 0x7F) or 0x80).toInt())
        v = v ushr 7
    }
}

/** One length-prefixed message off [input], as the TV frames them. Null at the end of the stream. */
internal fun readFrame(input: InputStream): ByteArray? {
    var shift = 0
    var length = 0L
    while (true) {
        val b = input.read()
        if (b < 0) return null
        length = length or ((b and 0x7F).toLong() shl shift)
        if (b and 0x80 == 0) break
        shift += 7
        if (shift > 28) throw EOFException("frame length too long")
    }
    if (length > MAX_FRAME) throw EOFException("frame too large")
    val buffer = ByteArray(length.toInt())
    var read = 0
    while (read < buffer.size) {
        val n = input.read(buffer, read, buffer.size - read)
        if (n < 0) throw EOFException("frame cut short")
        read += n
    }
    return buffer
}

/** [message], prefixed with its length. */
internal fun writeFrame(output: OutputStream, message: ByteArray) {
    val framed = ByteArrayOutputStream(message.size + 5)
    writeVarint(framed, message.size.toLong())
    framed.write(message)
    output.write(framed.toByteArray())
    output.flush()
}

private const val MAX_FRAME = 1 shl 20
