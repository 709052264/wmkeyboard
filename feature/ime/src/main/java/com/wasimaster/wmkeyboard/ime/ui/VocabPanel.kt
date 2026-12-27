package com.wasimaster.wmkeyboard.ime.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.VolumeUp
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Check
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.CheckCircle
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ExpandLess
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ExpandMore
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.settings.ToolbarTool
import com.wasimaster.wmkeyboard.core.settings.usableTools
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.vocab.FieldVisibility
import com.wasimaster.wmkeyboard.core.vocab.ReviewGrade
import com.wasimaster.wmkeyboard.core.vocab.VocabCardField
import com.wasimaster.wmkeyboard.core.vocab.VocabCardFields
import com.wasimaster.wmkeyboard.core.vocab.VocabLanguages
import com.wasimaster.wmkeyboard.core.vocab.VocabMeaning
import com.wasimaster.wmkeyboard.core.vocab.VocabScheduler
import com.wasimaster.wmkeyboard.core.vocab.VocabSense
import com.wasimaster.wmkeyboard.core.vocab.VocabWord
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.VocabBrowseFilter
import com.wasimaster.wmkeyboard.ime.VocabCardUi
import com.wasimaster.wmkeyboard.ime.VocabTab
import com.wasimaster.wmkeyboard.ime.AiChatAction
import com.wasimaster.wmkeyboard.ime.aichat.AskAiContext
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderGap
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelMetrics
import com.wasimaster.wmkeyboard.ime.ui.kit.panelTabHeight

/**
 * The vocabulary panel's service callbacks, bundled into one value for the
 * reason [SnippetPanelCallbacks] is: the callers sit against the JVM's 64K
 * method-size ceiling, so a new panel may not add parameters to them. The
 * bundle rides [ToolHoldCallbacks.vocab], which already reaches both the
 * strip and the panel host.
 */
data class VocabCallbacks(
    /** Show the card for a lemma, pushing the current one onto the back stack. */
    val onOpen: (String) -> Unit = {},
    /** Pop the back stack, or close the panel when it is empty. */
    val onBack: () -> Unit = {},
    val onTab: (VocabTab) -> Unit = {},
    /** Type text into the editor. */
    val onInsert: (String) -> Unit = {},
    /** A synonym or antonym chip was tapped; the setting decides what happens. */
    val onRelated: (String) -> Unit = {},
    val onMarkLearnt: (String, Boolean) -> Unit = { _, _ -> },
    val onAddToList: (String) -> Unit = {},
    val onFlip: () -> Unit = {},
    val onReview: (ReviewGrade) -> Unit = {},
    val onSpeak: (VocabWord) -> Unit = {},
    /** The word-of-the-day chip was tapped; the caller then taps the tool. */
    val onDailyOpen: () -> Unit = {},
    val onDailyDismiss: () -> Unit = {},
    /** Hand the word to the Dictionary tool. */
    val onFullDictionary: (String) -> Unit = {},
    /** The Dictionary panel's "Add to vocab" chip. */
    val onDictionaryAddToVocab: (String) -> Unit = {},
    val onBrowsePack: (String?) -> Unit = {},
    val onBrowseFilter: (VocabBrowseFilter) -> Unit = {},
)

private fun VocabTab.labelRes(): Int = when (this) {
    VocabTab.CARD -> R.string.ime_vocab_tab_card
    VocabTab.BROWSE -> R.string.ime_vocab_tab_browse
    VocabTab.REVIEW -> R.string.ime_vocab_tab_review
}

// ---- the card ----

private inline fun <T> androidx.compose.foundation.lazy.LazyListScope.itemsIndexed(
    items: List<T>,
    crossinline content: @Composable (Int, T) -> Unit,
) {
    for (index in items.indices) {
        item(key = "sense$index") { content(index, items[index]) }
    }
}

// ---- browse ----

private fun VocabBrowseFilter.labelRes(): Int = when (this) {
    VocabBrowseFilter.ALL -> R.string.ime_vocab_filter_all
    VocabBrowseFilter.UNLEARNT -> R.string.ime_vocab_filter_unlearnt
    VocabBrowseFilter.LEARNT -> R.string.ime_vocab_filter_learnt
}

// ---- review ----

private fun ReviewGrade.labelRes(): Int = when (this) {
    ReviewGrade.AGAIN -> R.string.ime_vocab_review_again
    ReviewGrade.HARD -> R.string.ime_vocab_review_hard
    ReviewGrade.GOOD -> R.string.ime_vocab_review_good
    ReviewGrade.EASY -> R.string.ime_vocab_review_easy
}

// ---- the strip's word-of-the-day chip ----

/** A narrow accent chip like the smart chip, with a close button: shown once a day. */
@Composable
internal fun VocabDailyChip(
    word: String,
    /** Whether the word changes within the day, which changes what the chip calls itself. */
    hourly: Boolean = false,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val kb = LocalKbTheme.current
    val feedback = LocalKeyPressFeedback.current
    val tint = kb.accent
    val shape = kb.chipShape()
    Row(
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = 5.dp)
            .clip(shape)
            .background(tint.copy(alpha = if (kb.dark) 0.20f else 0.11f))
            .chipBorder(kb, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .clickable {
                    feedback()
                    onOpen()
                }
                .padding(start = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier.size(22.dp).clip(CircleShape).background(tint.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.School, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            }
            Text(
                stringResource(if (hourly) R.string.ime_smart_vocab_hourly else R.string.ime_smart_vocab_daily, word),
                color = tint,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 200.dp),
            )
        }
        IconHint(stringResource(R.string.ime_smart_vocab_daily_dismiss_desc)) {
            IconButton(onClick = { feedback(); onDismiss() }, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.ime_smart_vocab_daily_dismiss_desc),
                    tint = tint.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

