package com.wasimaster.wmkeyboard.core.vocab

import android.content.Context
import androidx.core.content.edit

/**
 * The little state the Vocabulary tool keeps outside the learning record:
 * how often the word-of-the-day chip has been up in the current slot, and
 * which words have already nudged today when the cooldown is "once a day".
 *
 * Its own `SharedPreferences` file rather than fields on `KeyboardSettings`
 * (the same reasoning as `EggPrefs`): none of this is a setting, none of it
 * belongs in a backup, and the settings class is near its argument ceiling.
 * The keyboard and the settings app share a process, so both read the same
 * file. The markers are slot and day numbers, not booleans, so they re-arm
 * when the slot turns without anyone clearing them.
 */
class VocabPrefs(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    /** The slot ([WordOfDay.slot]) whose chip the user dismissed, or 0. */
    var chipDismissedSlot: Int
        get() = prefs.getInt(KEY_CHIP_DISMISSED, 0)
        set(value) = prefs.edit { putInt(KEY_CHIP_DISMISSED, value) }

    /** The typed words that have already nudged on [day]. */
    fun nudgedOn(day: Int): Set<String> {
        if (prefs.getInt(KEY_NUDGED_DAY, 0) != day) return emptySet()
        return prefs.getStringSet(KEY_NUDGED_WORDS, null).orEmpty()
    }

    private companion object {
        const val FILE_NAME = "vocab_prefs"
        const val KEY_CHIP_DISMISSED = "chip_dismissed_slot"
        const val KEY_NUDGED_DAY = "nudged_day"
        const val KEY_NUDGED_WORDS = "nudged_words"
    }
}
