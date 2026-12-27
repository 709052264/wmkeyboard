package com.wasimaster.wmkeyboard.ime.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.IconButton
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.ArrowBack
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Category
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Check
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ChevronLeft
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ChevronRight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Delete
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Edit
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Folder
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FolderOpen
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.WorkOutline
import com.wasimaster.wmkeyboard.core.settings.LauncherFolder
import com.wasimaster.wmkeyboard.core.settings.launcherFolderById
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Fullscreen
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Link
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.MoreHoriz
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PictureInPictureAlt
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.VerticalSplit
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.wasimaster.wmkeyboard.core.settings.LauncherOpenMode
import com.wasimaster.wmkeyboard.core.settings.LauncherSplitCombo
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed as rowItemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Apps
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Info
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Lock
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AppShortcut
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PushPin
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.StickyNote2
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Visibility
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.settings.LauncherIconShape
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.ime.AppCatalog
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.LauncherActivity
import com.wasimaster.wmkeyboard.ime.LauncherApp
import com.wasimaster.wmkeyboard.ime.LauncherNoteDraft
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelField
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelFieldButton
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelMetrics
import com.wasimaster.wmkeyboard.ime.ui.kit.panelHeaderField
import kotlinx.coroutines.delay

/**
 * The app-launcher panel's callbacks, bundled into one object rather than
 * seven parameters on [KeyboardScreen]: that function's argument list already
 * flirts with the JVM's 64K method-size ceiling at its call site, and the
 * launcher was the straw that crossed it.
 */
@androidx.compose.runtime.Immutable
class LauncherPanelCallbacks(
    val onAppTap: (LauncherApp) -> Unit = {},
    val onOpenDetail: (LauncherApp) -> Unit = {},
    val onActivityTap: (LauncherActivity) -> Unit = {},
    /** Takes the app's [LauncherApp.key], as [onHideToggle] does. */
    val onPinToggle: (String) -> Unit = {},
    /** Puts the app on the toolbar or takes it off (#1159), by [LauncherApp.key]. */
    val onToolbarToggle: (String) -> Unit = {},
    val onAppInfo: (LauncherApp) -> Unit = {},
    val onDetailClose: () -> Unit = {},
    val onHideToggle: (String) -> Unit = {},
    /** Resolves an app's icon through the service's LRU cache, off-main. */
    val iconFor: suspend (LauncherApp) -> ImageBitmap? = { null },
    /** Opens one app in an explicit mode, from the hold menu. */
    val onAppOpen: (LauncherApp, LauncherOpenMode) -> Unit = { _, _ -> },
    val onComboTap: (LauncherSplitCombo) -> Unit = {},
    val onComboAdd: (LauncherSplitCombo) -> Unit = {},
    val onComboRemove: (LauncherSplitCombo) -> Unit = {},
    /** Whether split-screen launches can work here; see `AppLaunchModes`. */
    val splitAvailable: () -> Boolean = { false },
    /** Whether the device has a freeform window mode at all. */
    val freeformAvailable: () -> Boolean = { false },
    val folders: LauncherFolderCallbacks = LauncherFolderCallbacks(),
    /** Opens the box for the user's note on an app (#1836). */
    val onNote: (LauncherApp) -> Unit = {},
    /** Closes it: true keeps what was typed. */
    val onNoteDone: (Boolean) -> Unit = {},
)

/** The app folders' half of [LauncherPanelCallbacks] (#919). */
@androidx.compose.runtime.Immutable
class LauncherFolderCallbacks(
    /** Opens a folder by id; null goes back to the whole grid. */
    val onOpen: (String?) -> Unit = {},
    /** A new folder holding the app, opened with its name box up. */
    val onNew: (LauncherApp) -> Unit = {},
    val onAddTo: (LauncherApp, String) -> Unit = { _, _ -> },
    val onTakeOut: (LauncherApp) -> Unit = {},
    val onRename: (String) -> Unit = {},
    val onRenameDone: () -> Unit = {},
    /** A folder one place earlier (-1) or later (+1). */
    val onMove: (String, Int) -> Unit = { _, _ -> },
    val onDelete: (String) -> Unit = {},
    val onGroupByCategory: () -> Unit = {},
)

/**
 * How far one cell is through the grid's entrance, 0 to 1, from the shared
 * clock's [progress]. Cells start [CELL_STAGGER_MS] apart, the spread capped
 * at [GRID_STAGGER_CAP_MS] so a long list does not keep the last cell waiting.
 */
private fun cellEntrance(progress: Float, index: Int): Float {
    val elapsed = progress * GRID_ENTRANCE_MS
    val delay = minOf(index * CELL_STAGGER_MS, GRID_STAGGER_CAP_MS)
    return ((elapsed - delay) / CELL_ENTER_MS).coerceIn(0f, 1f)
}

private const val CELL_STAGGER_MS = 15
private const val GRID_STAGGER_CAP_MS = 150
private const val CELL_ENTER_MS = 150f
private const val GRID_ENTRANCE_MS = GRID_STAGGER_CAP_MS + 150

private val RoundedIconShape = RoundedCornerShape(percent = 24)

/** The clip for [LauncherIconShape.SYSTEM] is none: the icon keeps its own mask. */
internal fun launcherIconShape(shape: LauncherIconShape): Shape? = when (shape) {
    LauncherIconShape.CIRCLE -> CircleShape
    LauncherIconShape.ROUNDED -> RoundedIconShape
    LauncherIconShape.SYSTEM -> null
}

/** One app's icon, resolved through the service cache, placeholder first. */
@Composable
private fun AppIcon(
    app: LauncherApp,
    sizeDp: Int,
    shape: Shape?,
    iconFor: suspend (LauncherApp) -> ImageBitmap?,
) {
    val kb = LocalKbTheme.current
    val icon by produceState<ImageBitmap?>(null, app.key, app.activityName) {
        value = iconFor(app)
    }
    // Capped at the size but square at any smaller width: eight columns of a
    // big icon on a narrow phone shrink the icon rather than stretching it
    // into an oval.
    val box = Modifier
        .sizeIn(maxWidth = sizeDp.dp, maxHeight = sizeDp.dp)
        .fillMaxWidth()
        .aspectRatio(1f)
    val bitmap = icon
    Box(box) {
        val fill = Modifier.fillMaxSize()
        if (bitmap != null) {
            Image(
                bitmap,
                contentDescription = null,
                modifier = if (shape != null) fill.clip(shape) else fill,
            )
        } else {
            val placeholder = shape ?: RoundedIconShape
            Box(
                modifier = fill
                    .clip(placeholder)
                    .background(kb.chip, placeholder),
            )
        }
        if (app.otherProfile) WorkBadge(app.paused, Modifier.align(Alignment.BottomEnd))
    }
}

/**
 * The briefcase on a work app's icon (#924), drawn outside the icon's clip
 * so a circle cannot cut it off the way it would the system's corner badge.
 */
@Composable
private fun WorkBadge(paused: Boolean, modifier: Modifier = Modifier) {
    val kb = LocalKbTheme.current
    Box(
        modifier = modifier
            .fillMaxSize(0.4f)
            .clip(CircleShape)
            .background(kb.popup, CircleShape)
            .padding(1.5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Outlined.WorkOutline,
            contentDescription = stringResource(
                if (paused) R.string.ime_launcher_work_paused_desc else R.string.ime_launcher_work_desc,
            ),
            modifier = Modifier.fillMaxSize(),
            tint = kb.popupText,
        )
    }
}

/**
 * The bar over an open folder (#919): back to the whole grid, the name (a tap
 * types a new one), move the folder earlier or later, and remove it.
 */
@Composable
private fun FolderHeader(
    folder: LauncherFolder,
    index: Int,
    count: Int,
    renaming: Boolean,
    callbacks: LauncherFolderCallbacks,
) {
    val kb = LocalKbTheme.current
    val renameDesc = stringResource(R.string.ime_launcher_folder_rename_action)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FolderHeaderButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.ime_launcher_folder_back_desc)) {
            callbacks.onOpen(null)
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = !renaming, onClickLabel = renameDesc) { callbacks.onRename(folder.id) }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = kb.toolbarIcon)
            Text(
                folder.name,
                color = kb.suggestionText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .weight(1f, fill = false),
            )
            if (!renaming) {
                Icon(Icons.Outlined.Edit, contentDescription = renameDesc, modifier = Modifier.size(14.dp), tint = kb.toolbarIcon)
            }
        }
        if (index > 0) {
            FolderHeaderButton(Icons.Outlined.ChevronLeft, stringResource(R.string.ime_launcher_folder_move_earlier_action)) {
                callbacks.onMove(folder.id, -1)
            }
        }
        if (index in 0 until count - 1) {
            FolderHeaderButton(Icons.Outlined.ChevronRight, stringResource(R.string.ime_launcher_folder_move_later_action)) {
                callbacks.onMove(folder.id, 1)
            }
        }
        FolderHeaderButton(Icons.Outlined.Delete, stringResource(R.string.ime_launcher_folder_delete_action)) {
            callbacks.onDelete(folder.id)
        }
    }
}

@Composable
private fun FolderHeaderButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val kb = LocalKbTheme.current
    IconHint(description) {
        IconButton(onClick = onClick, modifier = Modifier.size(34.dp)) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(18.dp), tint = kb.toolbarIcon)
        }
    }
}

/**
 * The header's box while a folder's name is typed (#919), in place of the
 * search: the keys type into it, and the check (or Enter) keeps the name.
 */
@Composable
internal fun RowScope.LauncherFolderNameBar(draft: String, onDone: () -> Unit) =
    LauncherTextBar(
        draft,
        hint = stringResource(R.string.ime_launcher_folder_name_hint),
        doneDesc = stringResource(R.string.ime_launcher_folder_rename_done_desc),
        onDone = onDone,
    )

/** The same box while a note on an app is typed (#1836). */
@Composable
internal fun RowScope.LauncherNoteBar(draft: String, onDone: () -> Unit) =
    LauncherTextBar(
        draft,
        hint = stringResource(R.string.ime_launcher_note_hint),
        doneDesc = stringResource(R.string.ime_launcher_note_done),
        onDone = onDone,
    )

@Composable
private fun RowScope.LauncherTextBar(draft: String, hint: String, doneDesc: String, onDone: () -> Unit) {
    val kb = LocalKbTheme.current
    PanelField(
        query = draft,
        placeholder = hint,
        active = true,
        textColor = kb.suggestionText,
        placeholderColor = kb.secondaryText,
        modifier = panelHeaderField(),
        icon = Icons.Outlined.Edit,
        iconTint = kb.toolbarIcon,
        endInset = PanelMetrics.FieldButtonInset,
    ) {
        PanelFieldButton(
            Icons.Outlined.Check,
            doneDesc,
            tint = kb.toolbarIcon,
            onClick = onDone,
        )
    }
}

/**
 * What the panel shows over the keys while a note is typed (#1836): whose it
 * is, the whole text, which runs past the one line of the header's box, and
 * the two ways out.
 */
@Composable
private fun NoteFace(
    note: LauncherNoteDraft,
    shape: Shape?,
    iconFor: suspend (LauncherApp) -> ImageBitmap?,
    onDone: (Boolean) -> Unit,
) {
    val kb = LocalKbTheme.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(28.dp)) { AppIcon(note.app, sizeDp = 28, shape = shape, iconFor = iconFor) }
            Text(
                stringResource(R.string.ime_launcher_note_title, note.app.label),
                color = kb.suggestionText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            )
            NoteButton(stringResource(R.string.ime_launcher_pair_cancel)) { onDone(false) }
            NoteButton(stringResource(R.string.ime_launcher_note_save)) { onDone(true) }
        }
        Text(
            note.text.ifEmpty { stringResource(R.string.ime_launcher_note_about) },
            color = if (note.text.isEmpty()) kb.secondaryText else kb.suggestionText,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun NoteButton(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = LocalKbTheme.current.accent,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    )
}

