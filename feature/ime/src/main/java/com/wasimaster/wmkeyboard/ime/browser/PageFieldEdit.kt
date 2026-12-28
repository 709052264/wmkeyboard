package com.wasimaster.wmkeyboard.ime.browser

import com.wasimaster.wmkeyboard.ime.CaretText

/** One step of an edit, as a page's field is told it. */
sealed interface PageFieldStep {
    data class Select(val start: Int, val end: Int) : PageFieldStep

    /** Text in place of the selection, or at the caret. */
    data class Type(val text: String) : PageFieldStep

    /** The Backspace key, which a page can hear: one character before the caret. */
    data object Backspace : PageFieldStep

    /** [count] UTF-16 units before the caret. */
    data class Delete(val count: Int) : PageFieldStep
}

