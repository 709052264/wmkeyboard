package com.wasimaster.wmkeyboard.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.mutableStateOf
import com.wasimaster.wmkeyboard.core.tools.AiClient
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.os.SystemClock
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Check
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import com.wasimaster.wmkeyboard.core.localllm.LocalLlmCatalog
import com.wasimaster.wmkeyboard.core.localllm.LocalLlmDownloadManager
import com.wasimaster.wmkeyboard.core.localllm.LocalLlmStore
import com.wasimaster.wmkeyboard.config.BuildConfig
import com.wasimaster.wmkeyboard.core.providers.ProviderTypes
import com.wasimaster.wmkeyboard.core.settings.AiProvider
import com.wasimaster.wmkeyboard.core.settings.AiProviders
import com.wasimaster.wmkeyboard.core.settings.aiRows
import com.wasimaster.wmkeyboard.core.settings.KeyboardSettings
import com.wasimaster.wmkeyboard.core.settings.ToolbarTool
import com.wasimaster.wmkeyboard.core.tools.AiActionSpec
import com.wasimaster.wmkeyboard.core.tools.AiMarkdown
import com.wasimaster.wmkeyboard.core.tools.AiPhase
import com.wasimaster.wmkeyboard.core.tools.AiThinking
import com.wasimaster.wmkeyboard.core.tools.AiToolActivity
import com.wasimaster.wmkeyboard.core.tools.AiToolApproval
import com.wasimaster.wmkeyboard.core.tools.BuiltInAiActions
import com.wasimaster.wmkeyboard.core.tools.TranslateClient
import com.wasimaster.wmkeyboard.core.tools.visibleAiActions
import com.wasimaster.wmkeyboard.ime.AiChatAction
import com.wasimaster.wmkeyboard.ime.AiPanelAction
import com.wasimaster.wmkeyboard.ime.AiUi
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardClipboard
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.R
import kotlinx.coroutines.delay
import com.wasimaster.wmkeyboard.app.MainActivityContract
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.ui.DisabledReason

/*
 * Escapes rather than the characters themselves: both are invisible, so written
 * literally they are a pair of empty-looking string constants that no reader —
 * and no reviewer — can tell apart or verify. Lint says the same thing under
 * BidiSpoofing.
 */

/** A shipped action's translated name, or the name the user gave it. */
@Composable
internal fun aiActionLabel(spec: AiActionSpec): String =
    BuiltInAiActions.labelRes(spec)?.let { stringResource(it) } ?: spec.name

/** The AI panel's height while an instruction is typed into it: the header, a box of about three lines, and Run under it. */
internal val AiCustomCompactHeight = 208.dp

/** The least it gets on a short screen: the header and a box of one line, with Run beside it. */
internal val AiCustomCompactFloor = FullBleedHeaderHeight + 52.dp

/** Below this the box and the row of chips under it no longer both fit, and they share one line. */
private val CustomInputStackedHeight = 92.dp

/**
 * The box an instruction is typed in, with Run, the Recent list (#1758) and a
 * line on what it will run on.
 *
 * The box always has the room (#1781). It used to take what the row under it
 * left over, which once the suggestion strip had been paid for was nothing:
 * the instruction was typed unseen, and showed only with the keys put down.
 * On a panel too short for both, Run and Recent stand beside the box instead
 * and the line of explanation goes.
 */
@Composable
private fun CustomInput(
    state: KeyboardUiState,
    ai: AiUi.CustomInput,
    recentOpen: Boolean,
    focusedResult: Int?,
    onRecent: (Boolean) -> Unit,
    onRunCustom: () -> Unit,
    onPanel: (AiPanelAction) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxHeight < CustomInputStackedHeight) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                InstructionBox(state, ai, recentOpen, onRecent, onPanel, Modifier.weight(1f).fillMaxHeight())
                Spacer(Modifier.width(6.dp))
                CustomInputChips(ai, recentOpen, focusedResult, onRecent, onRunCustom, onPanel, clear = false)
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                InstructionBox(state, ai, recentOpen, onRecent, onPanel, Modifier.weight(1f).fillMaxWidth())
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CustomInputChips(ai, recentOpen, focusedResult, onRecent, onRunCustom, onPanel, clear = true)
                    Spacer(Modifier.width(8.dp))
                    val provider = stringResource(state.settings.ai.provider.labelRes)
                    Text(
                        if (state.aiHasText) {
                            stringResource(R.string.ime_ai_custom_body, provider)
                        } else {
                            stringResource(R.string.ime_ai_custom_empty_body, provider)
                        },
                        color = LocalKbTheme.current.secondaryText,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** The instruction being typed, or the Recent list in its place while that is open. */
@Composable
private fun InstructionBox(
    state: KeyboardUiState,
    ai: AiUi.CustomInput,
    recentOpen: Boolean,
    onRecent: (Boolean) -> Unit,
    onPanel: (AiPanelAction) -> Unit,
    modifier: Modifier,
) {
    val kb = LocalKbTheme.current
    val shape = kb.cardShape()
    Box(
        modifier = modifier
            .clip(shape)
            .frostGlass(kb, shape, FrostSurface.CHIPS)
            .background(kb.chip)
            .chipBorder(kb, shape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        if (recentOpen) {
            // The instructions run before, newest first, in the box's place
            // (#1758): a tap puts one in the box to run or change, the cross
            // takes it off the list.
            RecentInstructions(
                items = ai.history,
                onPick = {
                    onRecent(false)
                    onPanel(AiPanelAction.PickInstruction(it))
                },
                onForget = { onPanel(AiPanelAction.ForgetInstruction(it)) },
            )
        } else {
            // The shared field, whose caret shows where the keys type (#1633).
            // It draws the focus switch (#665) as well. Its lines are closer
            // together here: the box is a short one.
            CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(lineHeight = 18.sp)) {
                ClipEditText(
                    text = ai.instruction,
                    // The example has to match what the instruction will
                    // actually do: with an empty field there is no "this" to
                    // make a haiku out of.
                    placeholder = stringResource(
                        if (state.aiHasText) R.string.ime_ai_custom_hint_text else R.string.ime_ai_custom_hint_empty,
                    ),
                    textColor = kb.chipText,
                    placeholderColor = kb.secondaryText,
                    placeholderLines = 2,
                )
            }
        }
    }
}

/** Run, then Recent once there is a list, then Clear list while it is open and there is room ([clear]). */
@Composable
private fun CustomInputChips(
    ai: AiUi.CustomInput,
    recentOpen: Boolean,
    focusedResult: Int?,
    onRecent: (Boolean) -> Unit,
    onRunCustom: () -> Unit,
    onPanel: (AiPanelAction) -> Unit,
    clear: Boolean,
) {
    val blank = ai.instruction.isEmpty()
    // Only the instruction is required: with an empty field Custom writes from
    // scratch rather than transforming.
    ToolPanelChip(
        stringResource(R.string.ime_ai_run_action),
        selected = !blank,
        enabled = !blank,
        modifier = Modifier.focusRing(focusedResult == 0),
    ) { onRunCustom() }
    if (ai.history.isEmpty()) return
    // The drop-down of past instructions (#1758).
    Spacer(Modifier.width(6.dp))
    ToolPanelChip(
        stringResource(R.string.ime_ai_recent_action),
        selected = recentOpen,
        mark = Icons.Outlined.ExpandMore,
        modifier = Modifier.focusRing(focusedResult == 1),
    ) { onRecent(!recentOpen) }
    if (recentOpen && clear) {
        Spacer(Modifier.width(6.dp))
        ToolPanelChip(stringResource(R.string.ime_ai_recent_clear)) {
            onRecent(false)
            onPanel(AiPanelAction.ClearInstructions)
        }
    }
}

/**
 * The Recent list (#1758): instructions run before with the action whose box
 * is open, newest first, one per line. It scrolls in the box's own space,
 * which is short while the key rows are up.
 */
@Composable
private fun RecentInstructions(
    items: List<String>,
    onPick: (String) -> Unit,
    onForget: (String) -> Unit,
) {
    val kb = LocalKbTheme.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        for (item in items) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    item,
                    color = kb.chipText,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onPick(item) }
                        .padding(vertical = 6.dp),
                )
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.ime_ai_recent_forget),
                    tint = kb.secondaryText,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onForget(item) }
                        .padding(6.dp),
                )
            }
        }
    }
}

/** The one-line "what's happening" above [AiProgress]'s bar. */
@Composable
private fun headline(ai: AiUi.Loading, onDevice: Boolean): String {
    val action = aiActionLabel(ai.action)
    // A running tool says what it is doing: "Searching the web for …".
    ai.tools.lastOrNull { it.running }?.let { return toolLine(it) }
    return when {
        ai.phase == AiPhase.THINKING -> stringResource(R.string.ime_ai_progress_thinking)
        onDevice -> stringResource(R.string.ime_ai_progress_on_device, action)
        ai.phase == AiPhase.WAITING -> stringResource(R.string.ime_ai_progress_waiting, action)
        else -> stringResource(R.string.ime_ai_progress_running, action)
    }
}

/**
 * The sub-line under the steps: elapsed time, plus the reasoning size while
 * thinking. Suppressed for the first second, where a timer reading "0s" is
 * noise on a request that is about to come straight back.
 */
@Composable
private fun detail(ai: AiUi.Loading, elapsedSeconds: Int): String? {
    val time = if (elapsedSeconds >= 1) {
        stringResource(R.string.ime_ai_progress_elapsed, elapsedSeconds)
    } else {
        null
    }
    if (ai.phase != AiPhase.THINKING || ai.thinkingChars <= 0) return time
    val reasoning = pluralStringResource(
        R.plurals.ime_ai_progress_reasoning_chars,
        ai.thinkingChars,
        ai.thinkingChars,
    )
    return if (time == null) {
        reasoning
    } else {
        stringResource(R.string.ime_ai_progress_detail, reasoning, time)
    }
}
