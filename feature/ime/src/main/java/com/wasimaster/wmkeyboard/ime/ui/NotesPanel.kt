package com.wasimaster.wmkeyboard.ime.ui

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.Subject
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Alarm
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AttachFile
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Check
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentCopy
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Edit
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Folder
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FormatQuote
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Inventory2
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Label
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Lock
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.MoreHoriz
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.OpenInNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PushPin
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Restore
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Search
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Share
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.UnfoldLess
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.UnfoldMore
import com.wasimaster.wmkeyboard.core.notes.Note
import com.wasimaster.wmkeyboard.core.notes.NoteChecklist
import com.wasimaster.wmkeyboard.core.notes.NoteSort
import com.wasimaster.wmkeyboard.core.notes.NoteTag
import com.wasimaster.wmkeyboard.core.notes.NoteTagPalette
import com.wasimaster.wmkeyboard.core.notes.assist.NoteHighlight
import com.wasimaster.wmkeyboard.core.notes.assist.NoteReminder
import com.wasimaster.wmkeyboard.core.notes.assist.RelatedHit
import com.wasimaster.wmkeyboard.core.settings.NotesPanelLayout
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.ui.SwipeAction
import com.wasimaster.wmkeyboard.core.ui.SwipeTone
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.NoteEdit
import com.wasimaster.wmkeyboard.ime.NoteEditField
import com.wasimaster.wmkeyboard.ime.NoteMarkdownAction
import com.wasimaster.wmkeyboard.ime.NotePassageHit
import com.wasimaster.wmkeyboard.ime.NotesConfirm
import com.wasimaster.wmkeyboard.ime.NotesFilter
import com.wasimaster.wmkeyboard.ime.NotesPanelUi
import com.wasimaster.wmkeyboard.ime.NotesUndo
import com.wasimaster.wmkeyboard.ime.NotesUndoKind
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.aichat.AskAiContext
import com.wasimaster.wmkeyboard.ime.ui.kit.ActionBar
import com.wasimaster.wmkeyboard.ime.ui.kit.KitAction
import com.wasimaster.wmkeyboard.ime.ui.kit.LocalPanelHeader
import com.wasimaster.wmkeyboard.ime.ui.kit.MiniRing
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelField
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelMetrics
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelTabs
import com.wasimaster.wmkeyboard.ime.ui.kit.kitSpringGentle
import com.wasimaster.wmkeyboard.ime.ui.kit.panelHeaderField
import com.wasimaster.wmkeyboard.ime.ui.kit.panelTabHeight
import com.wasimaster.wmkeyboard.ime.ui.kit.popIn
import com.wasimaster.wmkeyboard.ime.ui.kit.pressScale
import java.util.Calendar

/**
 * The Notes panel's service callbacks (#560), bundled into one value for the
 * reason [VocabCallbacks] is: the callers sit against the JVM's 64K
 * method-size ceiling, so a new panel may not add parameters to them. The
 * bundle rides [ToolHoldCallbacks.notes].
 */
data class NotesCallbacks(
    val onFilter: (NotesFilter) -> Unit = {},
    val onSearchToggle: () -> Unit = {},
    val onSearchClear: () -> Unit = {},
    val onOpen: (Long) -> Unit = {},
    /** Out of the editor, then out of the note, then out of the panel. */
    val onBack: () -> Unit = {},
    val onReadExpand: () -> Unit = {},
    /** A new note, born with this tag when one is given. */
    val onNew: (String?) -> Unit = {},
    /** Edit a note, the caret at the start of this source line when one is given. */
    val onEditStart: (Long, Int?) -> Unit = { _, _ -> },
    /** One of the editor's fields takes the keys, the caret at this offset when given. */
    val onEditFocus: (NoteEditField, Int?) -> Unit = { _, _ -> },
    val onEditDone: () -> Unit = {},
    val onEditCancel: () -> Unit = {},
    val onMarkdown: (NoteMarkdownAction) -> Unit = {},
    /** A block style picked from the slash list (#1586): the typed `/name` goes first. */
    val onSlash: (NoteMarkdownAction) -> Unit = {},
    /** The editor's Paste chip: the clipboard's text into the body at the caret. */
    val onPaste: () -> Unit = {},
    /** A chip of the rich-text bar (#1586): a format, a style, an insert, a table edit or a move. */
    val onRich: (com.wasimaster.wmkeyboard.ime.NoteRichAction) -> Unit = {},
    /** The rich-text bar's Undo (false) or Redo (true). */
    val onRichUndo: (Boolean) -> Unit = {},
    /** This note in the other editor for this visit: Markdown or rich text. */
    val onEditorFlip: () -> Unit = {},
    /** The note saved and opened in the app to add a photo, a camera shot, a drawing or a scan (`ADD_*`). */
    val onAddInApp: (String) -> Unit = {},
    /** A tag on or off a note; the palette index is what a suggested tag is born with. */
    val onTagToggle: (Long, String, Int) -> Unit = { _, _, _ -> },
    val onTagPickerToggle: () -> Unit = {},
    val onTagTypeStart: () -> Unit = {},
    val onTagCommit: () -> Unit = {},
    val onTagTypeCancel: () -> Unit = {},
    val onInsert: (Long) -> Unit = {},
    /** A passage the search found (#1099), typed into the field as the note has it. */
    val onPassageInsert: (NotePassageHit) -> Unit = {},
    /** A passage held: its note in the editor, the caret on the match (#1099). */
    val onPassageOpen: (NotePassageHit) -> Unit = {},
    val onCopy: (Long) -> Unit = {},
    val onShare: (Long) -> Unit = {},
    val onPin: (Long, Boolean) -> Unit = { _, _ -> },
    val onArchive: (Long, Boolean) -> Unit = { _, _ -> },
    val onLock: (Long) -> Unit = {},
    val onTrash: (Long) -> Unit = {},
    val onRestore: (Long) -> Unit = {},
    val onDeleteForever: (Long) -> Unit = {},
    val onEmptyTrash: () -> Unit = {},
    val onConfirmDismiss: () -> Unit = {},
    /** A task box tapped: the note, and the source line of the box. */
    val onTaskToggle: (Long, Int) -> Unit = { _, _ -> },
    /** A row long-pressed shows its action chips; null puts them away. */
    val onHold: (Long?) -> Unit = {},
    val onUndo: () -> Unit = {},
    val onUndoDismiss: () -> Unit = {},
    /** A chip on the Quick note row (#864): a note to add to, or null for a new one. */
    val onQuickPick: (Long?) -> Unit = {},
    /** The jot pill's attach button: a new note holding the field's text (its selection, else all of it). */
    val onNewFromField: () -> Unit = {},
    /** The assistant's suggested heading becomes the note's title (#1293). */
    val onAssistHeading: (Long) -> Unit = {},
    /** The suggested heading waved away. */
    val onAssistHeadingDismiss: (Long) -> Unit = {},
    /** Summarise the note now, or again. */
    val onAssistSummarize: (Long) -> Unit = {},
    /** A key detail tapped: typed into the field. */
    val onAssistDetail: (NoteHighlight) -> Unit = {},
    /** "Remind me" for a deadline or a birthday. */
    val onAssistRemind: (NoteReminder) -> Unit = {},
    /** A related note opens; a related pinned clip pastes. */
    val onAssistRelated: (RelatedHit) -> Unit = {},
    /** Make a study deck out of the note. */
    val onAssistDeck: (Long) -> Unit = {},
    /** Organise: the model rewrites the note under headings and lists, to be looked at first (#1453). */
    val onAssistOrganise: (Long) -> Unit = {},
    /** The rewrite kept: over the note (false), or as a new note beside it (true). */
    val onAssistOrganiseKeep: (Long, Boolean) -> Unit = { _, _ -> },
    /** The rewrite waved away. */
    val onAssistOrganiseDrop: (Long) -> Unit = {},
    /** The note's text from before its rewrite, back. */
    val onAssistPutBack: (Long) -> Unit = {},
)

/** Settings routes the panel links to; `SettingsRoutesTest` scans these constants. */
internal const val NOTES_ROUTE = "notes"

// ---- headers ----

// ---- the filter chips ----

// ---- the list ----

// ---- the shelf ----

/** A section's name in small caps with its icon beside it: "PINNED", "PASSAGES"; the clipboard's "FROM NOTES" too (#1104). */
@Composable
internal fun ShelfLabel(icon: ImageVector, text: String) {
    val kb = LocalKbTheme.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 2.dp, top = 2.dp)) {
        Icon(icon, contentDescription = null, tint = kb.accent, modifier = Modifier.size(11.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text.uppercase(),
            color = kb.secondaryText,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            maxLines = 1,
        )
    }
}

/** A passage's list key: a note gives a few, so its id alone would repeat. */
private fun passageKey(passages: List<NotePassageHit>, index: Int): String = "passage-${passages[index].noteId}-$index"

// ---- the timeline ----

/** Midnight at the start of [stamp]'s day, in the device's zone. */
private fun dayStart(stamp: Long): Long {
    val c = Calendar.getInstance()
    c.timeInMillis = stamp
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}

/** Today, Yesterday, or the date without its year. */
@Composable
private fun dayLabel(day: Long, today: Long): String = when (day) {
    today -> stringResource(R.string.ime_notes_day_today)
    dayStart(today - DateUtils.DAY_IN_MILLIS / 2) -> stringResource(R.string.ime_notes_day_yesterday)
    else -> DateUtils.formatDateTime(LocalContext.current, day, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR)
}

// ---- the ways to a new note ----

// ---- what a note looks like in a list ----

// ---- the read view ----

// ---- shared pieces ----

/** Whether [tag] is one of [tags], ignoring case. */
internal fun List<NoteTag>.hasTag(tag: String): Boolean = any { it.name.equals(tag, ignoreCase = true) }

/** The timeline's rail of days, and where its line starts under the first label. */
private val RailWidth = 44.dp

/** How far a card's tint and a tag pill's fill go: a wash, not a fill. */
private const val TINT_ALPHA = 0.16f
private val STRIPE = 4.dp

/** Past this many beats the stagger stops growing, so a long grid never waits on its tail. */
private const val POP_STAGGER_CAP = 7

private const val PILL_MS = 180

