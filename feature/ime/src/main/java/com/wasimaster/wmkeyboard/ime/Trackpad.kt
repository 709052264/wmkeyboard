package com.wasimaster.wmkeyboard.ime

import kotlin.math.abs

/**
 * The arithmetic behind the trackpad tool (issue #39), pulled out of the
 * surface's pointer handler so it can be checked without a keyboard.
 *
 * Two pieces. [TrackpadAxis] turns finger travel along one axis into whole
 * caret steps and keeps the change, so a slow drag that never covers a full
 * step in one frame still adds up to a move. [TrackpadTapCounter] reads one,
 * two and three taps off the surface by their spacing, the ladder the
 * Selection mode tool already uses, with a distance test added because a
 * surface is wide and a second tap across the board is a new tap.
 */

/**
 * Keeps a point inside a band: the pointer's tip never leaves the strip of
 * screen above the keyboard, where a click reaches the app.
 */
fun clampToBand(value: Float, min: Float, max: Float): Float =
    if (max <= min) min else value.coerceIn(min, max - 1f)
