package com.wasimaster.wmkeyboard.ime.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ErrorOutline
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ExpandMore
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Handyman
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Language
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Psychology
import com.wasimaster.wmkeyboard.core.tools.AiMemoryNote
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Search
import com.wasimaster.wmkeyboard.core.tools.AiPhase
import com.wasimaster.wmkeyboard.core.tools.AiToolActivity
import com.wasimaster.wmkeyboard.core.tools.AiToolApproval
import com.wasimaster.wmkeyboard.core.tools.AiToolSource
import com.wasimaster.wmkeyboard.core.tools.AiTools
import com.wasimaster.wmkeyboard.core.tools.AiResearch
import com.wasimaster.wmkeyboard.core.tools.AiResearchText
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.CheckBox
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.CheckBoxOutlineBlank
import com.wasimaster.wmkeyboard.core.tools.TranslateClient
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.R

/**
 * One save to the AI memory: what was kept, and Undo while it can still be
 * taken back. Drawn whether or not the record is unfolded, since the point
 * of it is that the user sees what the model decided to remember.
 */
@Composable
internal fun MemorySaveLine(note: AiMemoryNote, colors: ChatMarkdownColors, fontSize: TextUnit, onUndo: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .padding(top = 3.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, colors.dim.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(start = 7.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Psychology, contentDescription = null, tint = colors.dim, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(5.dp))
        val label = when {
            note.undone -> stringResource(R.string.ime_ai_memory_undone)
            note.added -> stringResource(R.string.ime_ai_memory_saved)
            else -> stringResource(R.string.ime_ai_memory_updated)
        }
        Text(
            "$label · ${note.text}",
            color = colors.dim,
            fontSize = fontSize,
            lineHeight = fontSize * LINE_HEIGHT,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(vertical = 4.dp),
        )
        if (onUndo != null && !note.undone) {
            Text(
                stringResource(R.string.ime_ai_memory_undo),
                color = colors.text,
                fontSize = fontSize,
                lineHeight = fontSize * LINE_HEIGHT,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onUndo)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        } else {
            Spacer(Modifier.width(6.dp))
        }
    }
}

/** One page: its title, and where it is. Tap opens it, a long press copies the address. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SourceLine(
    source: AiToolSource,
    fullAddress: Boolean,
    colors: ChatMarkdownColors,
    fontSize: TextUnit,
    onOpen: (String) -> Unit,
    onCopy: (String) -> Unit,
) {
    val openable = AiToolActivity.openableUrl(source.url)
    val small = fontSize * SMALL
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .combinedClickable(
                onClickLabel = stringResource(
                    if (openable != null) R.string.ime_ai_chat_tool_open_desc else R.string.ime_ai_chat_tool_copy_desc,
                ),
                onClick = { if (openable != null) onOpen(openable) else onCopy(source.url) },
                onLongClick = { onCopy(source.url) },
            )
            .padding(vertical = 2.dp, horizontal = 2.dp),
    ) {
        Text(
            source.title.ifBlank { source.domain },
            color = colors.text,
            fontSize = small,
            lineHeight = small * LINE_HEIGHT,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            if (fullAddress) source.url else source.domain,
            color = colors.dim,
            fontSize = small * 0.92f,
            lineHeight = small * LINE_HEIGHT,
            maxLines = if (fullAddress) 3 else 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * One call in a line: what is happening while it runs, what happened once it
 * has, and what did not happen when it failed.
 */
@Composable
internal fun toolLine(use: AiToolActivity): String {
    if (use.isMcp) {
        return when {
            use.awaitingApproval -> stringResource(R.string.ime_ai_chat_tool_mcp_waiting, use.tool, use.server)
            use.running -> stringResource(R.string.ime_ai_chat_tool_mcp_running, use.tool, use.server)
            use.failed -> stringResource(R.string.ime_ai_chat_tool_mcp_failed, use.tool, use.server)
            else -> stringResource(R.string.ime_ai_chat_tool_mcp_done, use.tool, use.server)
        }
    }
    builtInLabels[use.tool]?.let { return builtInLine(use, it) }
    val target = use.target
    val page = when {
        use.tool != AiTools.WEB_FETCH -> ""
        use.sources.isNotEmpty() -> use.sources.first().domain
        target.isNotEmpty() -> AiToolActivity.domainOf(target)
        else -> ""
    }
    return when (use.tool) {
        AiTools.WEB_SEARCH -> when {
            target.isEmpty() && use.running -> stringResource(AiPhase.USING_TOOL.labelRes)
            target.isEmpty() -> stringResource(
                R.string.ime_ai_chat_tool_use_failed,
                stringResource(R.string.ime_ai_chat_tool_name_search),
            )
            use.running -> stringResource(R.string.ime_ai_chat_tool_searching, target)
            use.failed -> stringResource(R.string.ime_ai_chat_tool_search_failed, target)
            else -> stringResource(R.string.ime_ai_chat_tool_searched, target)
        }
        AiTools.WEB_FETCH -> when {
            page.isEmpty() && use.running -> stringResource(AiPhase.USING_TOOL.labelRes)
            page.isEmpty() -> stringResource(
                R.string.ime_ai_chat_tool_use_failed,
                stringResource(R.string.ime_ai_chat_tool_name_fetch),
            )
            use.running -> stringResource(R.string.ime_ai_chat_tool_reading, page)
            use.failed -> stringResource(R.string.ime_ai_chat_tool_read_failed, page)
            else -> stringResource(R.string.ime_ai_chat_tool_read, page)
        }
        // A tool the model made up: there is nothing to say but its name.
        else -> if (use.running) {
            stringResource(AiPhase.USING_TOOL.labelRes)
        } else {
            stringResource(R.string.ime_ai_chat_tool_use_failed, use.tool)
        }
    }
}

/** What the chat calls one of the keyboard's own tools (#698), and says while and after it runs. */
private class ToolLabels(
    @StringRes val name: Int,
    /** While it runs; %1$s is [AiToolActivity.target]. */
    @StringRes val running: Int,
    /** Once it has run; %1$s is [AiToolActivity.target]. */
    @StringRes val done: Int,
)

private val builtInLabels: Map<String, ToolLabels> = mapOf(
    AiTools.IMAGE_SEARCH to ToolLabels(
        R.string.ime_ai_tool_name_image_search,
        R.string.ime_ai_tool_image_search_running,
        R.string.ime_ai_tool_image_search_done,
    ),
    AiTools.WEATHER to ToolLabels(
        R.string.ime_ai_tool_name_weather,
        R.string.ime_ai_tool_weather_running,
        R.string.ime_ai_tool_weather_done,
    ),
    AiTools.WM_DOCS to ToolLabels(
        R.string.ime_ai_tool_name_wm_docs,
        R.string.ime_ai_tool_wm_docs_running,
        R.string.ime_ai_tool_wm_docs_done,
    ),
    AiTools.WIKIPEDIA to ToolLabels(
        R.string.ime_ai_tool_name_wikipedia,
        R.string.ime_ai_tool_wikipedia_running,
        R.string.ime_ai_tool_wikipedia_done,
    ),
    AiTools.DEFINE_WORD to ToolLabels(
        R.string.ime_ai_tool_name_define_word,
        R.string.ime_ai_tool_define_word_running,
        R.string.ime_ai_tool_define_word_done,
    ),
    AiTools.TRANSLATE to ToolLabels(
        R.string.ime_ai_tool_name_translate,
        R.string.ime_ai_tool_translate_running,
        R.string.ime_ai_tool_translate_done,
    ),
    AiTools.CONVERT_CURRENCY to ToolLabels(
        R.string.ime_ai_tool_name_convert_currency,
        R.string.ime_ai_tool_convert_running,
        R.string.ime_ai_tool_convert_done,
    ),
    AiTools.CONVERT_UNITS to ToolLabels(
        R.string.ime_ai_tool_name_convert_units,
        R.string.ime_ai_tool_convert_running,
        R.string.ime_ai_tool_convert_done,
    ),
    AiTools.CALCULATE to ToolLabels(
        R.string.ime_ai_tool_name_calculate,
        R.string.ime_ai_tool_calculate_running,
        R.string.ime_ai_tool_calculate_done,
    ),
    AiTools.CALENDAR_EVENTS to ToolLabels(
        R.string.ime_ai_tool_name_calendar_events,
        R.string.ime_ai_tool_calendar_events_running,
        R.string.ime_ai_tool_calendar_events_done,
    ),
    AiTools.SEARCH_NOTES to ToolLabels(
        R.string.ime_ai_tool_name_search_notes,
        R.string.ime_ai_tool_search_notes_running,
        R.string.ime_ai_tool_search_notes_done,
    ),
    AiTools.SEARCH_SNIPPETS to ToolLabels(
        R.string.ime_ai_tool_name_search_snippets,
        R.string.ime_ai_tool_search_snippets_running,
        R.string.ime_ai_tool_search_snippets_done,
    ),
    AiTools.SEARCH_CLIPBOARD to ToolLabels(
        R.string.ime_ai_tool_name_search_clipboard,
        R.string.ime_ai_tool_search_clipboard_running,
        R.string.ime_ai_tool_search_clipboard_done,
    ),
    AiTools.CURRENT_LOCATION to ToolLabels(
        R.string.ime_ai_tool_name_current_location,
        R.string.ime_ai_chat_tool_builtin_running,
        R.string.ime_ai_chat_tool_builtin_done,
    ),
    AiTools.HOME_ASSISTANT to ToolLabels(
        R.string.ime_ai_tool_name_home_assistant,
        R.string.ime_ai_tool_home_assistant_running,
        R.string.ime_ai_tool_home_assistant_done,
    ),
    AiTools.HOME_ASSISTANT_STATES to ToolLabels(
        R.string.ime_ai_tool_name_home_assistant_states,
        R.string.ime_ai_tool_home_assistant_states_running,
        R.string.ime_ai_tool_home_assistant_states_done,
    ),
    AiTools.ADD_CALENDAR_EVENT to ToolLabels(
        R.string.ime_ai_tool_name_add_calendar_event,
        R.string.ime_ai_tool_add_calendar_event_running,
        R.string.ime_ai_tool_add_calendar_event_done,
    ),
    AiTools.REMEMBER to ToolLabels(
        R.string.ime_ai_tool_name_remember,
        R.string.ime_ai_tool_remember_running,
        R.string.ime_ai_tool_remember_done,
    ),
    AiTools.FORGET to ToolLabels(
        R.string.ime_ai_tool_name_forget,
        R.string.ime_ai_tool_forget_running,
        R.string.ime_ai_tool_forget_done,
    ),
    AiTools.ADD_NOTE to ToolLabels(
        R.string.ime_ai_tool_name_add_note,
        R.string.ime_ai_tool_add_note_running,
        R.string.ime_ai_tool_add_note_done,
    ),
    AiTools.SET_ALARM to ToolLabels(
        R.string.ime_ai_tool_name_set_alarm,
        R.string.ime_ai_tool_set_alarm_running,
        R.string.ime_ai_tool_set_alarm_done,
    ),
    AiTools.START_TIMER to ToolLabels(
        R.string.ime_ai_tool_name_start_timer,
        R.string.ime_ai_tool_start_timer_running,
        R.string.ime_ai_tool_start_timer_done,
    ),
    AiTools.OPEN_APP to ToolLabels(
        R.string.ime_ai_tool_name_open_app,
        R.string.ime_ai_tool_open_app_running,
        R.string.ime_ai_tool_open_app_done,
    ),
    AiTools.MEDIA_CONTROL to ToolLabels(
        R.string.ime_ai_tool_name_media_control,
        R.string.ime_ai_chat_tool_builtin_running,
        R.string.ime_ai_chat_tool_builtin_done,
    ),
    AiTools.SEND_TO_PC to ToolLabels(
        R.string.ime_ai_tool_name_send_to_pc,
        R.string.ime_ai_tool_send_to_pc_running,
        R.string.ime_ai_tool_send_to_pc_done,
    ),
    AiTools.READ_IMAGE_TEXT to ToolLabels(
        R.string.ime_ai_tool_name_read_image_text,
        R.string.ime_ai_tool_read_image_text_running,
        R.string.ime_ai_tool_read_image_text_done,
    ),
    AiTools.DESCRIBE_IMAGE to ToolLabels(
        R.string.ime_ai_tool_name_describe_image,
        R.string.ime_ai_tool_describe_image_running,
        R.string.ime_ai_tool_describe_image_done,
    ),
    AiTools.REVERSE_IMAGE_SEARCH to ToolLabels(
        R.string.ime_ai_tool_name_reverse_image_search,
        R.string.ime_ai_tool_reverse_image_search_running,
        R.string.ime_ai_tool_reverse_image_search_done,
    ),
    AiTools.RENAME_CHAT to ToolLabels(
        R.string.ime_ai_tool_name_rename_chat,
        R.string.ime_ai_tool_rename_chat_running,
        R.string.ime_ai_tool_rename_chat_done,
    ),
    // Deep research's own steps, drawn among its searches and pages.
    AiTools.RESEARCH_PLAN to ToolLabels(
        R.string.ime_ai_tool_name_research_plan,
        R.string.ime_ai_tool_research_plan_running,
        R.string.ime_ai_tool_research_plan_done,
    ),
    AiTools.RESEARCH_REVIEW to ToolLabels(
        R.string.ime_ai_tool_name_research_review,
        R.string.ime_ai_tool_research_review_running,
        R.string.ime_ai_tool_research_review_done,
    ),
)

/**
 * One of the keyboard's own tools as people call it: "Weather", "Calculator".
 * The name the model used, for anything this keyboard did not hand out.
 */
@Composable
fun aiToolName(tool: String): String = builtInLabels[tool]?.let { stringResource(it.name) } ?: tool

/** [toolLine] for one of the keyboard's own tools. */
@Composable
private fun builtInLine(use: AiToolActivity, labels: ToolLabels): String {
    val name = stringResource(labels.name)
    // A model writes the language as a code; the line reads it as a name.
    val target = if (use.tool == AiTools.TRANSLATE && use.target.isNotEmpty()) {
        TranslateClient.languageName(use.target)
    } else {
        use.target
    }
    // Labels that are the generic pair take the tool's name, not a target.
    val generic = labels.running == R.string.ime_ai_chat_tool_builtin_running
    return when {
        use.awaitingApproval -> stringResource(R.string.ime_ai_chat_tool_builtin_waiting, name)
        use.tool == AiTools.RESEARCH_PLAN && use.error == AiResearch.DECLINED -> stringResource(R.string.ime_ai_research_plan_declined)
        use.failed -> stringResource(R.string.ime_ai_chat_tool_use_failed, name)
        (target.isEmpty() || generic) && use.running -> stringResource(R.string.ime_ai_chat_tool_builtin_running, name)
        target.isEmpty() || generic -> stringResource(R.string.ime_ai_chat_tool_builtin_done, name)
        use.running -> stringResource(labels.running, target)
        else -> stringResource(labels.done, target)
    }
}

/**
 * The question an MCP call asks before it runs (#573): which tool, on which
 * server, with which values, and the three answers. The values are shown in
 * full, as the model wrote them, because they are what the user is agreeing
 * to send.
 */
@Composable
internal fun ApprovalCard(
    use: AiToolActivity,
    colors: ChatMarkdownColors,
    fontSize: TextUnit,
    onApproval: ((AiToolApproval) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val small = fontSize * SMALL
    // A chat's new name (#882) is a yes or a no about one name, so the card
    // asks just that, with no "always".
    val rename = use.tool == AiTools.RENAME_CHAT && !use.isMcp
    // A research plan (the Review-the-plan setting) is a yes or a no about
    // the whole plan, which is shown as its checklist.
    val plan = use.tool == AiTools.RESEARCH_PLAN && !use.isMcp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.codeBackground)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (rename) {
            Text(
                stringResource(R.string.ime_ai_chat_rename_ask, use.details),
                color = colors.text,
                fontSize = fontSize,
                lineHeight = fontSize * LINE_HEIGHT,
                fontWeight = FontWeight.Medium,
            )
            if (onApproval != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ApprovalButton(stringResource(R.string.ime_ai_chat_rename_decline), colors, small, strong = false) {
                        onApproval(AiToolApproval.DENY)
                    }
                    ApprovalButton(stringResource(R.string.ime_ai_chat_rename_accept), colors, small, strong = true) {
                        onApproval(AiToolApproval.ONCE)
                    }
                }
            }
            return@Column
        }
        if (plan) {
            Text(
                stringResource(R.string.ime_ai_research_plan_ask),
                color = colors.text,
                fontSize = fontSize,
                lineHeight = fontSize * LINE_HEIGHT,
                fontWeight = FontWeight.Medium,
            )
            ResearchChecklist(use.details, colors, small)
            if (onApproval != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ApprovalButton(stringResource(R.string.ime_ai_research_plan_cancel), colors, small, strong = false) {
                        onApproval(AiToolApproval.DENY)
                    }
                    ApprovalButton(stringResource(R.string.ime_ai_research_plan_start), colors, small, strong = true) {
                        onApproval(AiToolApproval.ONCE)
                    }
                }
            }
            return@Column
        }
        Text(
            if (use.isMcp) {
                stringResource(R.string.ime_ai_chat_tool_mcp_ask, use.tool, use.server)
            } else {
                stringResource(R.string.ime_ai_chat_tool_builtin_ask, aiToolName(use.tool))
            },
            color = colors.text,
            fontSize = fontSize,
            lineHeight = fontSize * LINE_HEIGHT,
            fontWeight = FontWeight.Medium,
        )
        Text(
            use.details.ifEmpty { stringResource(R.string.ime_ai_chat_tool_mcp_ask_no_values) },
            color = colors.dim,
            fontSize = small,
            lineHeight = small * LINE_HEIGHT,
            fontFamily = if (use.details.isEmpty()) null else FontFamily.Monospace,
            maxLines = APPROVAL_LINES,
            overflow = TextOverflow.Ellipsis,
        )
        if (onApproval != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ApprovalButton(stringResource(R.string.ime_ai_chat_tool_mcp_deny), colors, small, strong = false) {
                    onApproval(AiToolApproval.DENY)
                }
                ApprovalButton(stringResource(R.string.ime_ai_chat_tool_mcp_allow_once), colors, small, strong = true) {
                    onApproval(AiToolApproval.ONCE)
                }
                ApprovalButton(stringResource(R.string.ime_ai_chat_tool_mcp_allow_always), colors, small, strong = false) {
                    onApproval(AiToolApproval.ALWAYS)
                }
            }
        }
    }
}

/**
 * A research plan's sub-questions, one a line, each ticked once it has been
 * searched and read for: the run's to-do list, the way a coding agent shows
 * its own. [checklist] is [AiResearchText.checklist]'s text.
 */
@Composable
internal fun ResearchChecklist(checklist: String, colors: ChatMarkdownColors, fontSize: TextUnit, modifier: Modifier = Modifier) {
    val items = remember(checklist) { AiResearchText.checklistItems(checklist) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items.forEach { (question, done) ->
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    if (done) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                    contentDescription = null,
                    tint = if (done) colors.text else colors.dim,
                    modifier = Modifier.padding(top = 1.dp).size(14.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    question,
                    color = if (done) colors.dim else colors.text,
                    fontSize = fontSize,
                    lineHeight = fontSize * LINE_HEIGHT,
                )
            }
        }
    }
}

/**
 * One answer on [ApprovalCard]. Drawn here rather than as a Material button:
 * the card is shared by the keyboard, whose colours come from its theme, and
 * the app, whose colours come from Material.
 */
@Composable
private fun ApprovalButton(
    label: String,
    colors: ChatMarkdownColors,
    fontSize: TextUnit,
    strong: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Text(
        label,
        color = colors.text,
        fontSize = fontSize,
        fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = 1,
        modifier = Modifier
            .clip(shape)
            .border(1.dp, colors.text.copy(alpha = if (strong) 0.7f else 0.3f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/**
 * Opens one page from the keyboard, as the Wikipedia panel opens an article:
 * a new task, since an input method has none of its own. Only ever handed an
 * address [AiToolActivity.openableUrl] passed.
 */
internal fun openToolLink(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/**
 * A record, or a call inside one, sliding up into place as it fades in.
 * ModulateAlpha so the fade never cuts off a line drawn past the block's edge.
 */
internal fun Modifier.arrival(progress: Animatable<Float, AnimationVector1D>): Modifier = graphicsLayer {
    val p = progress.value
    if (p >= 1f) return@graphicsLayer
    alpha = p
    translationY = (1f - p) * ARRIVE_RISE.toPx()
    compositingStrategy = CompositingStrategy.ModulateAlpha
}

private const val LINE_HEIGHT = 1.35f

private val ARRIVE_RISE = 6.dp

/** The detail unrolling and rolling back up; the approval card comes and goes with it. */
private const val EXPAND_MS = 200
private const val COLLAPSE_MS = 150

/** The header's ink turning to the error colour, and a call's block easing to its new height. */
private const val MORPH_MS = 180

/** Lines of arguments the approval card shows before it cuts them. */
private const val APPROVAL_LINES = 8
private const val SMALL = 0.92f
