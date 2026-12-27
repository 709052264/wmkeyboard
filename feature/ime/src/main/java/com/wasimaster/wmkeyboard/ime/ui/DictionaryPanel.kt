package com.wasimaster.wmkeyboard.ime.ui

import com.wasimaster.wmkeyboard.core.netlog.OfflineBuild
import com.wasimaster.wmkeyboard.core.providers.ProviderTool
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.ArrowForward
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.VolumeUp
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.RecordVoiceOver
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.tools.DictEntry
import com.wasimaster.wmkeyboard.core.tools.DictMeaning
import com.wasimaster.wmkeyboard.core.tools.DictionarySource
import com.wasimaster.wmkeyboard.core.tools.pronounce.PronunciationPlayer
import com.wasimaster.wmkeyboard.core.tools.pronounce.PronunciationSource
import com.wasimaster.wmkeyboard.core.tools.pronounce.Recording
import com.wasimaster.wmkeyboard.core.tools.yomichan.PitchNotation
import com.wasimaster.wmkeyboard.core.netlog.InternetPermission
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.vocab.VocabLanguages
import com.wasimaster.wmkeyboard.core.vocab.VocabSpeaker
import com.wasimaster.wmkeyboard.core.vocab.spokenLocale
import com.wasimaster.wmkeyboard.ime.DictionaryUi
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.aichat.AskAiContext
import com.wasimaster.wmkeyboard.ime.lookup.SearchCompletions
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelField
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelFieldButton
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelMetrics
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelTabs
import com.wasimaster.wmkeyboard.ime.ui.kit.panelHeaderField
import kotlinx.coroutines.launch

/**
 * English dictionary lookup in the tool viewbox. Opening the tool
 * auto-fills the word at the cursor (per setting); the search chip routes
 * the key rows into the query, like emoji search. Entries render with a
 * serif display face for the headword — dictionary typography, not
 * keyboard typography.
 */
/**
 * Header-row search field for the full-bleed dictionary: sits next to the
 * back button and takes the row's free width. Tapping it routes the key
 * rows into the query, like emoji search.
 */
@Composable
internal fun RowScope.DictionaryHeaderSearchBar(
    state: KeyboardUiState,
    onSearchToggle: () -> Unit,
    onLookup: (String) -> Unit,
) {
    val kb = LocalKbTheme.current
    val searching = state.dictionarySearchActive
    PanelField(
        query = state.dictionaryQuery,
        placeholder = stringResource(if (searching) R.string.ime_dict_search_active_hint else R.string.ime_dict_search_hint),
        active = searching,
        textColor = kb.modifierKeyText,
        placeholderColor = kb.toolbarIcon,
        modifier = panelHeaderField(),
        icon = Icons.Outlined.Search,
        onClick = onSearchToggle,
        endInset = if (searching) PanelMetrics.FieldButtonInset else PanelMetrics.FieldInset,
    ) {
        if (searching) {
            PanelFieldButton(
                Icons.AutoMirrored.Outlined.ArrowForward,
                stringResource(R.string.ime_dict_lookup_desc),
                tint = kb.accent,
            ) { onLookup(state.dictionaryQuery) }
        }
    }
    // Pick mode (#727): which dictionary answers.
    if (!searching) {
        ProviderChooser(ProviderTool.DICTIONARY, state.settings, Modifier.padding(end = PanelMetrics.ChipGap))
    }
    // Ask AI about everything the lookup found (#352), or copy it (#348); a
    // long press on a definition does either for just that.
    val ready = state.dictionary as? DictionaryUi.Ready
    if (ready != null && !state.dictionarySearchActive && ready.entries.isNotEmpty()) {
        val word = ready.entries.first().word
        AskAiChip(
            stringResource(R.string.ime_ask_ai_label_dict, word),
            modifier = Modifier.padding(end = PanelMetrics.ChipGap),
        ) { AskAiContext.dictionary(ready.entries) }
        // The same text, to the clipboard (#348).
        CopyTextChip(Modifier.padding(end = PanelMetrics.HeaderInset)) { AskAiContext.dictionary(ready.entries) }
    }
}

@Composable
private fun DictionaryChip(label: String, filled: Boolean, onClick: () -> Unit) {
    PanelTabs { ToolPanelChip(label, selected = filled, onClick = onClick) }
}

