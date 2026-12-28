package com.wasimaster.wmkeyboard.ime.ui.wmchroma

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.icons.IconSlots
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Colorize
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Download
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.OpenInNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Palette
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Refresh
import com.wasimaster.wmkeyboard.core.settings.ToolbarTool
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.ui.FullBleedTool
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.ToolCircle
import com.wasimaster.wmkeyboard.ime.ui.ToolPanelChip
import com.wasimaster.wmkeyboard.ime.ui.clock.EmptyState
import com.wasimaster.wmkeyboard.ime.ui.clock.PillButton
import com.wasimaster.wmkeyboard.ime.ui.clock.SectionLabel
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderChips
import com.wasimaster.wmkeyboard.ime.wmchroma.ChromaAction
import com.wasimaster.wmkeyboard.ime.wmchroma.ChromaCallbacks
import com.wasimaster.wmkeyboard.ime.wmchroma.ChromaColour
import com.wasimaster.wmkeyboard.ime.wmchroma.ChromaDescribed
import com.wasimaster.wmkeyboard.ime.wmchroma.ChromaLibrary
import com.wasimaster.wmkeyboard.ime.wmchroma.ChromaPhase

@Composable
private fun RowScope.Header(ready: Boolean, act: (ChromaAction) -> Unit) {
    PanelHeaderChips {
        ToolPanelChip(stringResource(R.string.ime_wmchroma_pick), enabled = ready) { act(ChromaAction.Pick) }
        ToolPanelChip(stringResource(R.string.ime_wmchroma_open), enabled = ready) { act(ChromaAction.OpenApp) }
    }
    ToolCircle(
        slot = IconSlots.forTool(ToolbarTool.SETTINGS),
        description = stringResource(R.string.ime_wmchroma_settings_desc),
        active = false,
    ) { act(ChromaAction.OpenSettings) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Swatch(colour: ChromaColour, act: (ChromaAction) -> Unit) {
    val kb = LocalKbTheme.current
    val said = listOf(colour.name, colour.text).filter { it.isNotBlank() }.joinToString(", ")
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(colour.argb))
            .border(1.dp, kb.secondaryText.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = { act(ChromaAction.Insert(colour.text)) },
                onLongClick = { act(ChromaAction.Formats(colour)) },
            )
            .semantics { contentDescription = said },
    )
}

