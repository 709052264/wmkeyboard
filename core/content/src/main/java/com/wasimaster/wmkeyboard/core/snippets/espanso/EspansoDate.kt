package com.wasimaster.wmkeyboard.core.snippets.espanso

/**
 * Translation between Espanso's date format and this app's.
 *
 * Espanso's `date` extension takes a chrono strftime string (`%d/%m/%Y`); a
 * snippet here takes a `java.text.SimpleDateFormat` pattern (`dd/MM/yyyy`).
 * Neither is a superset of the other, so both directions drop what they cannot
 * say and the caller reports it.
 *
 * The detail that bites is quoting. In a `SimpleDateFormat` pattern every
 * unescaped letter is a field, so the literal text between two specifiers has
 * to be wrapped in single quotes on the way in: `%H hours` becomes
 * `HH ' hours'`, not `HH  hours`, which would read the h, o, u, r and s as five
 * fields. Going the other way the quotes come off again.
 */
object EspansoDate {

    /**
     * strftime specifier to `SimpleDateFormat` pattern.
     *
     * `%s` is deliberately absent: epoch seconds are not a date pattern at all,
     * and [toPattern] turns them into the app's own `{timestamp}` token.
     */
    private val TO_PATTERN = mapOf(
        'Y' to "yyyy", 'y' to "yy", 'C' to "yy",
        'm' to "MM", 'B' to "MMMM", 'b' to "MMM", 'h' to "MMM",
        'd' to "dd", 'e' to "d", 'j' to "DDD",
        'A' to "EEEE", 'a' to "EEE", 'u' to "u", 'w' to "E",
        'H' to "HH", 'k' to "H", 'I' to "hh", 'l' to "h",
        'M' to "mm", 'S' to "ss", 'f' to "SSSSSSSSS", 'L' to "SSS",
        'p' to "a", 'P' to "a",
        'Z' to "zzz", 'z' to "Z", 'V' to "ww", 'U' to "ww", 'W' to "ww",
        // Compound specifiers, spelled out rather than recursed into.
        'F' to "yyyy-MM-dd", 'T' to "HH:mm:ss", 'X' to "HH:mm:ss",
        'D' to "MM/dd/yy", 'x' to "MM/dd/yy", 'R' to "HH:mm", 'r' to "hh:mm:ss a",
        'c' to "EEE MMM d HH:mm:ss yyyy",
    )

    /** What a conversion could not carry across, for the caller's note list. */
    class Result(val value: String, val dropped: List<String>)

    /**
     * A strftime string as a `SimpleDateFormat` pattern.
     *
     * `%%` is a literal percent. An unknown specifier is dropped and named in
     * [Result.dropped]; the rest of the pattern still converts, because a date
     * missing its week number is far better than a snippet that refuses to
     * import.
     */
    fun toPattern(strftime: String): Result {
        val out = StringBuilder(strftime.length * 2)
        val literal = StringBuilder()
        val dropped = ArrayList<String>()

        fun flushLiteral() {
            if (literal.isEmpty()) return
            out.append(quote(literal.toString()))
            literal.setLength(0)
        }

        var i = 0
        while (i < strftime.length) {
            val c = strftime[i]
            if (c != '%') {
                literal.append(c)
                i++
                continue
            }
            // chrono allows padding modifiers between the % and the letter.
            var j = i + 1
            while (j < strftime.length && strftime[j] in "-_0^#") j++
            val spec = strftime.getOrNull(j)
            if (spec == null) {
                literal.append('%')
                i++
                continue
            }
            if (spec == '%') {
                literal.append('%')
                i = j + 1
                continue
            }
            val mapped = TO_PATTERN[spec]
            if (mapped == null) {
                dropped.add("%$spec")
            } else {
                flushLiteral()
                out.append(mapped)
            }
            i = j + 1
        }
        flushLiteral()
        return Result(out.toString(), dropped)
    }

    /**
     * [text] as a literal run inside a `SimpleDateFormat` pattern.
     *
     * Only letters and apostrophes need the treatment; wrapping punctuation and
     * spaces as well would turn `dd/MM` into an unreadable thicket of quotes.
     */
    private fun quote(text: String): String {
        if (text.none { it.isLetter() || it == '\'' }) return text
        return "'" + text.replace("'", "''") + "'"
    }

}
