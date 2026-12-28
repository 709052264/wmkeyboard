package com.wasimaster.wmkeyboard.ime.ui.files

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FileOpen
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Folder
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.GridView
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Lock
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.MoreVert
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Search
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.SwapHoriz
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.UnfoldLess
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.UnfoldMore
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.VerticalSplit
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ViewAgenda
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.files.FileAction
import com.wasimaster.wmkeyboard.ime.files.FileManagerCallbacks
import com.wasimaster.wmkeyboard.ime.files.FileManagerUi
import com.wasimaster.wmkeyboard.ime.files.FilePane
import com.wasimaster.wmkeyboard.ime.files.FileView
import com.wasimaster.wmkeyboard.ime.files.FilesTextField
import com.wasimaster.wmkeyboard.ime.ui.FullBleedTool
import com.wasimaster.wmkeyboard.ime.ui.LocalInFloatingBox
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.PanelFocusTarget
import com.wasimaster.wmkeyboard.ime.ui.ToolPanelChip
import com.wasimaster.wmkeyboard.ime.ui.clock.EmptyState
import com.wasimaster.wmkeyboard.ime.ui.clock.PillButton
import com.wasimaster.wmkeyboard.ime.ui.gallery.trimGalleryImageMemory
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelField
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderButton
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderGap
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelMetrics
import com.wasimaster.wmkeyboard.ime.ui.kit.panelHeaderField

/** The header: what the panel is for, and its own buttons: search, grid or rows, two lists (and swap), taller, ⋮. */
@Composable
private fun RowScope.Header(ui: FileManagerUi, browsable: Boolean, act: (FileAction) -> Unit, onMore: () -> Unit) {
    val kb = LocalKbTheme.current
    val request = ui.request
    val title = when {
        request == null -> R.string.ime_tool_files
        request.mimes == listOf("image/*") && request.limit == 1 -> R.string.ime_files_title_picture
        request.limit == 1 -> R.string.ime_files_title_one
        else -> R.string.ime_files_title_many
    }
    Text(
        stringResource(title),
        color = kb.suggestionText,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f).padding(start = PanelMetrics.TitleInset),
    )
    if (browsable) {
        HeaderButton(Icons.Outlined.Search, stringResource(R.string.ime_files_search_desc)) { act(FileAction.SearchFocus) }
        HeaderButton(
            if (ui.grid) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
            stringResource(if (ui.grid) R.string.ime_files_list_view_desc else R.string.ime_files_grid_view_desc),
        ) { act(FileAction.ToggleLayout) }
        if (ui.twoPanes) HeaderButton(Icons.Outlined.SwapHoriz, stringResource(R.string.ime_files_swap_desc)) { act(FileAction.SwapPanes) }
        HeaderButton(
            Icons.Outlined.VerticalSplit,
            stringResource(if (ui.twoPanes) R.string.ime_files_one_pane_desc else R.string.ime_files_two_panes_desc),
        ) { act(FileAction.TogglePanes) }
    }
    if (request != null) {
        HeaderButton(Icons.Outlined.FileOpen, stringResource(R.string.ime_files_system_picker_desc)) { act(FileAction.UseSystemPicker) }
    }
    // A floating box and the tool's own screen have their size already.
    if (!LocalInFloatingBox.current) {
        HeaderButton(
            if (ui.expanded) Icons.Outlined.UnfoldLess else Icons.Outlined.UnfoldMore,
            stringResource(if (ui.expanded) R.string.ime_files_collapse_desc else R.string.ime_files_expand_desc),
        ) { act(FileAction.ToggleExpanded) }
    }
    if (browsable) HeaderButton(Icons.Outlined.MoreVert, stringResource(R.string.ime_files_more_desc)) { onMore() }
}

@Composable
private fun HeaderButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    PanelHeaderGap(crowded = true)
    PanelHeaderButton(icon, description, crowded = true, onClick = onClick)
}

/** While a box has the keys, the header is the box and a Done. */
@Composable
private fun RowScope.TypingHeader(text: String, placeholder: String, pending: Boolean, act: (FileAction) -> Unit) {
    val kb = LocalKbTheme.current
    PanelField(
        query = text,
        placeholder = placeholder,
        active = true,
        textColor = kb.suggestionText,
        placeholderColor = kb.secondaryText,
        modifier = panelHeaderField(),
    ) {
        if (pending) {
            CircularProgressIndicator(
                Modifier.padding(start = 6.dp).size(14.dp),
                color = kb.secondaryText,
                strokeWidth = 1.5.dp,
            )
        }
    }
    ToolPanelChip(stringResource(R.string.ime_files_done), selected = true) { act(FileAction.TextDone) }
    PanelHeaderGap()
}

