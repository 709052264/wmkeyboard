package com.wasimaster.wmkeyboard.ime.ui.files

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.files.Clash
import com.wasimaster.wmkeyboard.core.files.FileSort
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Autorenew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Check
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentCopy
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Delete
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Deselect
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.DriveFileRenameOutline
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Folder
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FolderZip
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Info
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Link
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.LibraryAdd
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.MoreVert
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.OpenInNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.OpenWith
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Preview
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PushPin
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Replay
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.SelectAll
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Send
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Share
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Sort
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FolderOpen
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Visibility
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.VisibilityOff
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.files.ClashAsk
import com.wasimaster.wmkeyboard.ime.files.FileAction
import com.wasimaster.wmkeyboard.ime.files.FileClip
import com.wasimaster.wmkeyboard.ime.files.FileManagerUi
import com.wasimaster.wmkeyboard.ime.files.FileNotice
import com.wasimaster.wmkeyboard.ime.files.FileOpKind
import com.wasimaster.wmkeyboard.ime.files.FileOpUi
import com.wasimaster.wmkeyboard.ime.files.FileUndoUi
import com.wasimaster.wmkeyboard.ime.files.UndoKind
import com.wasimaster.wmkeyboard.ime.files.folderCrumbs
import com.wasimaster.wmkeyboard.ime.ui.IconHint
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.ToolPanelChip
import com.wasimaster.wmkeyboard.ime.ui.cardShape
import com.wasimaster.wmkeyboard.ime.ui.chipBorder
import com.wasimaster.wmkeyboard.ime.ui.clock.PillButton
import com.wasimaster.wmkeyboard.ime.ui.frostGlass
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderButton
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderGap
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelMetrics
import com.wasimaster.wmkeyboard.ime.ui.maxContrastOn

/** One slot of the action bar: an icon in a pill, its name under it. */
internal data class BarAction(
    val icon: ImageVector,
    val label: String,
    val primary: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/** The bar along the bottom (3A): labelled icons, the first in the accent when it is the one thing to do. */
@Composable
internal fun ActionStrip(actions: List<BarAction>) {
    val kb = LocalKbTheme.current
    Row(Modifier.fillMaxWidth().background(kb.popup).padding(horizontal = 4.dp)) {
        actions.forEach { action ->
            val alpha = if (action.enabled) 1f else 0.38f
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = action.enabled, onClick = action.onClick)
                    .padding(top = 6.dp, bottom = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val bg = if (action.primary) kb.accent.copy(alpha = alpha) else Color.Transparent
                val fg = if (action.primary) maxContrastOn(kb.accent) else kb.popupText.copy(alpha = alpha)
                Box(Modifier.size(width = 40.dp, height = 28.dp).clip(RoundedCornerShape(14.dp)).background(bg), contentAlignment = Alignment.Center) {
                    Icon(action.icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.height(3.dp))
                Text(action.label, color = kb.popupText.copy(alpha = alpha), fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** What the bar offers for a selection: Send first in the Files tool, Add first in a pick. */
@Composable
internal fun selectionActions(ui: FileManagerUi, act: (FileAction) -> Unit): List<BarAction> {
    val across = ui.otherFolder?.let { folderCrumbs(it, ui.volumes).lastOrNull()?.label }
    return buildList {
        if (ui.request != null) {
            add(BarAction(Icons.Outlined.Check, stringResource(R.string.ime_files_add), primary = true, enabled = ui.canPick) { act(FileAction.Add) })
        } else {
            add(BarAction(Icons.Outlined.Send, stringResource(R.string.ime_files_send), primary = true, enabled = ui.selectionIsFiles) { act(FileAction.Send) })
            add(BarAction(Icons.Outlined.Share, stringResource(R.string.ime_files_share), enabled = ui.selectionIsFiles) { act(FileAction.Share) })
        }
        add(
            BarAction(
                Icons.Outlined.ContentCopy,
                if (across != null) stringResource(R.string.ime_files_copy_to, across) else stringResource(R.string.ime_files_copy_desc),
            ) { act(FileAction.Copy) },
        )
        add(
            BarAction(
                Icons.Outlined.OpenWith,
                if (across != null) stringResource(R.string.ime_files_move_to, across) else stringResource(R.string.ime_files_move_desc),
            ) { act(FileAction.Move) },
        )
        if (ui.request == null) add(BarAction(Icons.Outlined.FolderZip, stringResource(R.string.ime_files_zip), enabled = ui.folder != null) { act(FileAction.Zip) })
        add(BarAction(Icons.Outlined.Delete, stringResource(R.string.ime_files_delete_desc)) { act(FileAction.AskDelete) })
    }
}

@Composable
private fun MenuRow(icon: ImageVector, label: String, selected: Boolean = false, onClick: () -> Unit) {
    val kb = LocalKbTheme.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) kb.accent else kb.popupText, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = if (selected) kb.accent else kb.popupText, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun undoText(u: FileUndoUi): String = when (u.kind) {
    UndoKind.COPY -> pluralStringResource(R.plurals.ime_files_notice_copied, u.count, u.count)
    UndoKind.MOVE -> pluralStringResource(R.plurals.ime_files_notice_moved, u.count, u.count)
    UndoKind.RENAME -> stringResource(R.string.ime_files_notice_renamed)
    UndoKind.NEW_FOLDER -> stringResource(R.string.ime_files_notice_folder_made)
    UndoKind.ZIP -> stringResource(R.string.ime_files_notice_zipped_one)
    UndoKind.UNZIP -> stringResource(R.string.ime_files_notice_unzipped)
    UndoKind.CONVERT -> pluralStringResource(R.plurals.ime_files_notice_converted, u.count, u.count)
    UndoKind.DUPLICATE -> pluralStringResource(R.plurals.ime_files_notice_duplicated, u.count, u.count)
}

