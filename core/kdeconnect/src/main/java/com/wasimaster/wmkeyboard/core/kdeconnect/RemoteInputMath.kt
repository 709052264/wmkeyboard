package com.wasimaster.wmkeyboard.core.kdeconnect

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.truncate

/**
 * How to turn what the PC has been sent into what the keyboard's line now says:
 * press Backspace [backspaces] times, then type [insert].
 *
 * This is what lets the *whole* keyboard type on the PC rather than just its
 * letter keys. A glide, a suggestion pick, an autocorrection all rewrite the
 * word in the keyboard's own buffer; the diff replays that on the far side
 * without the PC ever knowing a word was involved. It works because the line
 * only ever changes at its end (the caret is fixed there), so the difference
 * between two states is always "a tail removed, a tail added".
 */
data class RemoteEdit(val backspaces: Int, val insert: String) {
    val isEmpty: Boolean get() = backspaces == 0 && insert.isEmpty()
}

object RemoteTextDiff {
    /**
     * Backspaces are counted in **code points**: one press on a desktop removes
     * one code point in nearly every toolkit, so an emoji outside the BMP is one
     * press, not the two its UTF-16 length would suggest. The common prefix is
     * likewise never allowed to end inside a surrogate pair.
     */
    fun between(sent: String, now: String): RemoteEdit {
        if (sent == now) return RemoteEdit(0, "")
        var common = 0
        val limit = minOf(sent.length, now.length)
        while (common < limit && sent[common] == now[common]) common++
        // A shared high surrogate followed by differing low ones: the pair
        // differs as a whole, so the prefix ends before it.
        val splitsPair = common > 0 && Character.isHighSurrogate(sent[common - 1]) &&
            (startsWithLowSurrogate(sent, common) || startsWithLowSurrogate(now, common))
        if (splitsPair) common--
        val removed = sent.substring(common)
        return RemoteEdit(removed.codePointCount(0, removed.length), now.substring(common))
    }

    private fun startsWithLowSurrogate(text: String, at: Int): Boolean =
        at < text.length && Character.isLowSurrogate(text[at])
}

