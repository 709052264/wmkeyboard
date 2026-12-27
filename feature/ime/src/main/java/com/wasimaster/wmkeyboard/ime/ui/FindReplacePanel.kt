package com.wasimaster.wmkeyboard.ime.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.FindOption
import com.wasimaster.wmkeyboard.ime.FindReplaceField
import com.wasimaster.wmkeyboard.ime.FindReplaceUi
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.MatchPreview
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.ui.kit.panelFieldBox

/** What the Find and replace panel hands back; one bundle, see [ToolHoldCallbacks]. */
data class FindReplaceCallbacks(
    val onFocusField: (FindReplaceField) -> Unit = {},
    val onToggle: (FindOption) -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onReplace: () -> Unit = {},
    val onReplaceAll: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onHistoryPick: (String) -> Unit = {},
    val onHistoryClear: () -> Unit = {},
    /** A field's ×: empty it. */
    val onClear: (FindReplaceField) -> Unit = {},
)

private const val COUNT_TICK_MS = 160

/** Recent searches as chips, newest first, and one that forgets them. */
@Composable
private fun HistoryRow(history: List<String>, callbacks: FindReplaceCallbacks) {
    val description = stringResource(R.string.ime_find_history_desc)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        history.forEach { query ->
            ToolPanelChip(
                query,
                modifier = Modifier.semantics { contentDescription = "$description: $query" },
            ) { callbacks.onHistoryPick(query) }
        }
        ToolPanelChip(stringResource(R.string.ime_find_history_clear)) { callbacks.onHistoryClear() }
    }
}

@Composable
private fun Toggle(labelRes: Int, descRes: Int, on: Boolean, ringed: Boolean, onClick: () -> Unit) {
    val description = stringResource(descRes)
    ToolPanelChip(
        stringResource(labelRes),
        selected = on,
        modifier = Modifier
            .focusRing(ringed, RoundedCornerShape(12.dp))
            .semantics { contentDescription = description },
        onClick = onClick,
    )
}
