package com.wasimaster.wmkeyboard.core.voice

/**
 * Intelligent spacing rules for voice dictation.
 * Determines when leading or trailing spaces are needed based on the
 * character context immediately preceding and following the insertion point / selection.
 */
object VoiceSpacing {

    /**
     * Formats dictated [text] by prepending a leading space and/or appending a trailing space
     * according to [needsLeading] and [needsTrailing]. A phrase that opens
     * with a closing mark (a spoken comma or full stop) gets no space in front
     * of it, and nor does one in a script written without spaces.
     */
    fun format(text: String, needsLeading: Boolean, needsTrailing: Boolean): String {
        if (text.isEmpty()) return text
        var result = text
        val first = text.codePointAt(0)
        if (needsLeading && !Character.isWhitespace(first) && !spaceless(first) && !closes(first)) {
            result = " $result"
        }
        if (needsTrailing && text.last().isLetterOrDigit() && !spaceless(text.last().code)) {
            result = "$result "
        }
        return result
    }

    /** A mark that belongs to the word in front of it: closing punctuation in any script, and the plain quotes. */
    private fun closes(codePoint: Int): Boolean = when (Character.getType(codePoint).toByte()) {
        Character.OTHER_PUNCTUATION -> codePoint !in OPENING_MARKS
        Character.END_PUNCTUATION, Character.FINAL_QUOTE_PUNCTUATION, Character.DASH_PUNCTUATION,
        Character.CONNECTOR_PUNCTUATION,
        -> true
        else -> false
    }

    /** Chinese, Japanese, Thai and their like: phrases follow each other with nothing between them. */
    private fun spaceless(codePoint: Int): Boolean = Character.UnicodeScript.of(codePoint) in SPACELESS

    private val SPACELESS = setOf(
        Character.UnicodeScript.HAN, Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA,
        Character.UnicodeScript.BOPOMOFO, Character.UnicodeScript.THAI, Character.UnicodeScript.LAO,
        Character.UnicodeScript.KHMER, Character.UnicodeScript.MYANMAR, Character.UnicodeScript.TIBETAN,
    )

    /** What a word follows directly. The plain quotes are left out: they may close as well as open. */
    private const val OPENERS = "([{“‘«„‚¿¡@#/\\。、，！？「『（"

    /** Marks of the general class that open a word rather than close one. */
    private val OPENING_MARKS = setOf('¿'.code, '¡'.code, '@'.code, '#'.code, '&'.code, '"'.code)
}
