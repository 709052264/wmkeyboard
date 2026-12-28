package com.wasimaster.wmkeyboard.ime.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ChevronRight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ExpandMore
import com.wasimaster.wmkeyboard.core.notes.rich.NoteFold
import com.wasimaster.wmkeyboard.core.notes.rich.NoteMarkup
import com.wasimaster.wmkeyboard.core.notes.rich.NoteOutline
import com.wasimaster.wmkeyboard.core.settings.NoteStickyHeadings
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.NotesLogic
import com.wasimaster.wmkeyboard.ime.R
import java.util.TreeMap
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/*
 * A note's folded sections and the heading kept above a long one (#1588), for
 * the keyboard's editor and read view and the app's. Both are only ways of
 * looking at the note: its text is never changed by either.
 */

/**
 * A note's lines and the sections among them, read once for its text and
 * used by everything here. A note with no heading in it, or with both
 * settings off, has none: there is nothing to fold or to keep in view.
 */
class NoteShape private constructor(val source: String, val lines: List<NoteMarkup.Line>) {
    val sections: List<NoteOutline.Section> = NoteOutline.sections(lines)

    companion object {
        fun of(source: String, wanted: Boolean = true): NoteShape =
            NoteShape(source, if (wanted && '#' in source) NoteMarkup.lines(source) else emptyList())

        /** [source] with the [lines] already read from it (#1588): all of them, or none for a shape with nothing in it. */
        fun read(source: String, lines: List<NoteMarkup.Line>): NoteShape = NoteShape(source, lines)
    }
}

/**
 * The folds of a note: the headings with something under them, and the lines
 * the folded ones hide. Off, with the setting, there are none of either.
 */
class NoteFolding private constructor(
    /** The headings an arrow goes on, by line, and whether each is folded. */
    val headings: Map<Int, Boolean>,
    private val hidden: BooleanArray,
) {
    fun hides(line: Int): Boolean = hidden.getOrElse(line) { false }

    /**
     * What an editor draws of [text], the note's lines from [firstLine] on:
     * the text left, and by line of that the headings' arrows.
     */
    fun view(text: String, firstLine: Int = 0): NoteFoldView {
        val fold = NoteFold.of(text) { hides(firstLine + it) }
        if (headings.isEmpty()) return NoteFoldView(fold, emptyMap())
        val arrows = LinkedHashMap<Int, Boolean>()
        for ((shown, line) in fold.lines.withIndex()) headings[firstLine + line]?.let { arrows[shown] = it }
        return NoteFoldView(fold, arrows)
    }

    companion object {
        fun of(shape: NoteShape, folded: Set<Int>, on: Boolean): NoteFolding =
            if (!on || shape.sections.isEmpty()) {
                NoteFolding(emptyMap(), BooleanArray(0))
            } else {
                NoteFolding(
                    shape.sections.associate { it.line to (it.line in folded) },
                    NoteOutline.hidden(shape.lines, folded),
                )
            }
    }
}

/**
 * A note's folds in the read view: which headings have an arrow and what a
 * press on it does, the lines not to draw, and where each block drawn says it
 * is. Lines are those of the text the view is given.
 */
class NoteReadFolds(
    val folding: NoteFolding,
    val spots: NoteSpots?,
    val onToggle: (Int) -> Unit,
)

/** See [NoteFolding.view]. */
class NoteFoldView(val fold: NoteFold, private val arrows: Map<Int, Boolean>) {

    /** A heading with an arrow: its line in [NoteFold.source], whether it is folded, and what it says. */
    data class Heading(val line: Int, val folded: Boolean, val words: String)

    /** The headings with arrows in [styled], which is [fold]'s text, for a screen reader. */
    fun headings(styled: NoteRichStyle.Styled): List<Heading> = arrows.mapNotNull { (shown, folded) ->
        val line = styled.read.lines.getOrNull(shown) ?: return@mapNotNull null
        val source = fold.lines.getOrNull(shown) ?: return@mapNotNull null
        Heading(source, folded, NoteMarkup.visible(styled.read, line).text.trim())
    }

}

// ---- the heading kept in view ----

/**
 * Where a note's lines are drawn, in pixels down from its top: what
 * [NoteStickyHeading] asks to know which heading to keep in view. The lines
 * are the note's own, the folded ones included.
 */
interface NoteLinePlaces {
    /** The line drawn at [y]; null when nothing is laid out there. */
    fun lineAt(y: Float): Int?

    /** Where the last line drawn up to and with [line] ends; null when none is. */
    fun bottomOf(line: Int): Float?

    /** Where [line] starts; null when it is not drawn. */
    fun topOf(line: Int): Float?
}

/**
 * The places in a column of blocks, each one a [rememberNoteSpot]: the read
 * view's, and the app editor's runs of text, pictures and tables. Asked for
 * at the time, from where each block is, so nothing is kept to go stale.
 */
@Stable
class NoteSpots : NoteLinePlaces {

    internal class Spot {
        var at: LayoutCoordinates? = null
        var inner: (() -> NoteLinePlaces?)? = null

        val top: Float? get() = at?.takeIf { it.isAttached }?.positionInParent()?.y
        val height: Float get() = at?.size?.height?.toFloat() ?: 0f
    }

    private val spots = TreeMap<Int, Spot>()

    internal fun add(line: Int, spot: Spot) {
        spots[line] = spot
    }

    internal fun remove(line: Int, spot: Spot) {
        if (spots[line] === spot) spots.remove(line)
    }

    override fun lineAt(y: Float): Int? {
        for ((line, spot) in spots.descendingMap()) {
            val top = spot.top ?: continue
            if (top <= y) return spot.inner?.invoke()?.lineAt(y - top) ?: line
        }
        return null
    }

    override fun bottomOf(line: Int): Float? {
        for ((_, spot) in spots.headMap(line, true).descendingMap()) {
            val top = spot.top ?: continue
            return top + (spot.inner?.invoke()?.bottomOf(line) ?: spot.height)
        }
        return null
    }

    override fun topOf(line: Int): Float? {
        val (first, spot) = spots.floorEntry(line) ?: return null
        val top = spot.top ?: return null
        return spot.inner?.invoke()?.topOf(line)?.let { top + it } ?: top.takeIf { first == line }
    }
}

/**
 * Says where the block that starts at the note's [line] is, to [spots], while
 * it is drawn; [inner] knows the lines inside it when it has more than one.
 * Nothing without [spots].
 */
@Composable
fun rememberNoteSpot(spots: NoteSpots?, line: Int, inner: (() -> NoteLinePlaces?)? = null): Modifier {
    if (spots == null) return Modifier
    val spot = remember { NoteSpots.Spot() }
    SideEffect { spot.inner = inner }
    DisposableEffect(spots, line) {
        spots.add(line, spot)
        onDispose { spots.remove(line, spot) }
    }
    return remember(spot) { Modifier.onPlaced { spot.at = it } }
}

