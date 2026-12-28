package com.wasimaster.wmkeyboard.ime.ui

import android.text.format.DateUtils
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.Input
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.OpenInNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ArrowUpward
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AttachFile
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Psychology
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AudioFile
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Description
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FormatQuote
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PhotoCamera
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PhotoLibrary
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Image
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PictureAsPdf
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Screenshot
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.VideoFile
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Check
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.CheckBox
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.CheckBoxOutlineBlank
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.DriveFileRenameOutline
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.SelectAll
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentCopy
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Edit
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.OutlinedFlag
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Refresh
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentPaste
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ExpandMore
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Image
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.wasimaster.wmkeyboard.app.ChannelFeatures
import com.wasimaster.wmkeyboard.config.BuildConfig
import com.wasimaster.wmkeyboard.app.AiChatPickActivity
import com.wasimaster.wmkeyboard.core.aichat.AiChatConversation
import com.wasimaster.wmkeyboard.core.aichat.AiChatFile
import com.wasimaster.wmkeyboard.core.aichat.AiChatMessage
import com.wasimaster.wmkeyboard.core.aichat.AiChatStore
import com.wasimaster.wmkeyboard.core.settings.AiProvider
import com.wasimaster.wmkeyboard.core.settings.ToolbarTool
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.tools.AiThinking
import com.wasimaster.wmkeyboard.core.tools.AiToolActivity
import com.wasimaster.wmkeyboard.core.tools.AiAnswerFormat
import com.wasimaster.wmkeyboard.core.tools.AiChatMode
import com.wasimaster.wmkeyboard.core.tools.AiFollowUps
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Share
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Tune
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.AiChatAction
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.aichat.AiChatController
import com.wasimaster.wmkeyboard.ime.aichat.AiChatController.ModelChoice
import com.wasimaster.wmkeyboard.ime.aichat.AiChatImages
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.ime.ui.kit.LocalPanelHeader
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderButton
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderGap
import com.wasimaster.wmkeyboard.ime.ui.kit.panelTabHeight

/*
 * The AI panel's chat mode (#280): a conversation with the model, on the
 * keyboard, next to the field the answer is for.
 *
 * What it draws is AiChatController's — the saved transcript and the one live
 * answer — read here exactly as the chat screen in the settings app reads them,
 * so the two are one chat on two surfaces. What it adds is what only a keyboard
 * has: a composer its own keys write into, the field behind it to quote from,
 * and Insert, which is the point of chatting here at all.
 *
 * No SelectionContainer anywhere. Selection handles and the copy toolbar are
 * popup windows, and a popup over an IME window is the untrusted-touch trap;
 * a whole answer, or one code block, is copied by a button instead.
 */

/**
 * How tall the panel asks to stand while the composer has the keys under it.
 * More than the other panels ask for: a conversation is read, not glanced at
 * (#352). What the screen cannot spare comes off the panel, never off the
 * keys: the body clamps it to the room left above them.
 */
internal val AiChatCompactHeight = 320.dp

/** How far the chat grows the keyboard while nothing is being typed; was 120dp before #352. */
internal val AiChatExtraHeight = 200.dp

/** How many ACTIONS slots [AiChatHeaderActions] draws, after the mode switch. */
internal const val AiChatHeaderActionCount = 3

/**
 * The rest of the header in chat mode: which conversation this is (a tap opens
 * the list), a new chat, and the way over to the app. Slots [base]..[base]+2 of
 * the ACTIONS region; [activateAiChatHeader] is the same three for Enter.
 */
@Composable
internal fun AiChatHeaderActions(
    state: KeyboardUiState,
    focusedAction: Int?,
    base: Int,
    onChat: (AiChatAction) -> Unit,
) {
    val kb = LocalKbTheme.current
    val context = LocalContext.current
    val version by AiChatController.storeVersion.collectAsState()
    val title = remember(version, state.aiChat.conversationId) {
        AiChatController.store(context).get(state.aiChat.conversationId)?.title.orEmpty()
    }.ifBlank { stringResource(R.string.ime_ai_chat_untitled) }
    val shape = kb.chipShape()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = LocalPanelHeader.current.crowdedGap)
                .clip(shape)
                .background(if (state.aiChat.showSessions) kb.chipActive else kb.chip)
                .chipBorder(kb, shape)
                .focusRing(focusedAction == base, shape)
                .clickable { onChat(AiChatAction.ToggleSessions) }
                .heightIn(min = panelTabHeight())
                .padding(start = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val ink = if (state.aiChat.showSessions) kb.chipActiveText else kb.chipText
            Text(
                title,
                color = ink,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                Icons.Outlined.ExpandMore,
                contentDescription = stringResource(R.string.ime_ai_chat_sessions_desc),
                tint = ink,
                modifier = Modifier.size(16.dp),
            )
        }
        PanelHeaderButton(
            Icons.Outlined.Add,
            stringResource(R.string.ime_ai_chat_new),
            crowded = true,
            focused = focusedAction == base + 1,
        ) { onChat(AiChatAction.NewChat) }
        PanelHeaderGap(crowded = true)
        PanelHeaderButton(
            Icons.AutoMirrored.Outlined.OpenInNew,
            stringResource(R.string.ime_ai_chat_open_in_app_desc),
            crowded = true,
            focused = focusedAction == base + 2,
        ) { onChat(AiChatAction.OpenInApp()) }
    }
}

@Composable
private fun modelLabel(choice: ModelChoice): String =
    if (choice.provider == AiProvider.ON_DEVICE) {
        AiChatController.localModelLabel(choice.localModelId)
    } else {
        choice.name.ifEmpty { stringResource(choice.provider.labelRes) }
    }

/** One of [MessageActions]' icons: no fill, no border, the answer's own ink. */
@Composable
private fun MessageAction(icon: ImageVector, description: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val kb = LocalKbTheme.current
    IconHint(description, modifier) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = description,
                tint = answerInk(kb).copy(alpha = 0.75f),
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

/** [ChatChain] in the answer's colours, its links opened and copied the keyboard's way. */
@Composable
private fun Chain(
    reasoning: String,
    live: Boolean,
    uses: List<AiToolActivity>,
    colors: ChatMarkdownColors,
    onChat: (AiChatAction) -> Unit,
    /** Undo for a memory save; only a stored answer has one to take back. */
    onUndoMemory: ((Int) -> Unit)? = null,
) {
    val context = LocalContext.current
    ChatChain(
        reasoning = reasoning,
        reasoningLive = live,
        uses = uses,
        colors = colors,
        errorColor = LocalKbTheme.current.accent,
        onOpen = { openToolLink(context, it) },
        onCopy = { onChat(AiChatAction.Copy(it)) },
        // Only a running call ever asks, so a stored answer's record never
        // shows the buttons.
        onApproval = { onChat(AiChatAction.ToolApproval(it)) },
        animate = LocalKbTheme.current.motion.any,
        onUndoMemory = onUndoMemory,
    )
}

/**
 * Pictures and files can be added here (#698, #882): never in incognito,
 * whose chats are not kept, and never over a password field, the same rule
 * the field's own text keeps.
 */
private fun picturesOffered(state: KeyboardUiState): Boolean = !state.incognitoOn && !state.secureField

/** One button of the composer's "+" menu (#882), in the order the menu draws them. */
private enum class AttachItem { IMAGE, FILE, PHOTO, CLIPBOARD, SCREENSHOT, FIELD, PASTE }

/**
 * The "+" menu's buttons for this field. The picture and file sources are left
 * out where pictures are not offered; a Play build declares no photos
 * permission, so it has no screenshots to offer.
 */
private fun attachItems(state: KeyboardUiState): List<AttachItem> = buildList {
    if (picturesOffered(state)) {
        add(AttachItem.IMAGE)
        add(AttachItem.FILE)
        add(AttachItem.PHOTO)
        add(AttachItem.CLIPBOARD)
        if (ChannelFeatures.SCREENSHOT_CLIPS) add(AttachItem.SCREENSHOT)
    }
    add(AttachItem.FIELD)
    add(AttachItem.PASTE)
}

private fun attachAction(item: AttachItem): AiChatAction = when (item) {
    AttachItem.IMAGE -> AiChatAction.PickFromSystem(AiChatPickActivity.MODE_IMAGES)
    AttachItem.FILE -> AiChatAction.PickFromSystem(AiChatPickActivity.MODE_FILES)
    AttachItem.PHOTO -> AiChatAction.PickFromSystem(AiChatPickActivity.MODE_PHOTO)
    AttachItem.CLIPBOARD -> AiChatAction.AddPicture(fromClipboard = true)
    AttachItem.SCREENSHOT -> AiChatAction.AddPicture(fromClipboard = false)
    AttachItem.FIELD -> AiChatAction.ToggleAttachment
    AttachItem.PASTE -> AiChatAction.Paste
}

/**
 * The composer's ring slots, in the order [Composer] draws them: the field,
 * then its controls along the bottom (the Reasoning switch where [reasoning]
 * says the model has one, "+", Send), then the menu's buttons while it is up;
 * -1 is a slot not on screen.
 */
private class ComposerSlots(state: KeyboardUiState, reasoning: Boolean) {
    val field = 0
    val reasoning = if (reasoning) 1 else -1
    private val shift = if (reasoning) 1 else 0
    val options = 1 + shift
    val plus = 2 + shift
    val send = 3 + shift
    val menu: List<AttachItem> = if (state.aiChat.attachMenu) attachItems(state) else emptyList()
    fun of(item: AttachItem): Int = menu.indexOf(item).let { if (it < 0) -1 else 4 + shift + it }
}

/**
 * Pictures in a row (#698): the ones waiting to go with the next message, each
 * with a cross to take it back off, or the ones a sent message carried. A
 * picture whose file has gone shows as an empty tile rather than not at all,
 * so the numbers a model uses still line up with what is on screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatPictures(
    names: List<String>,
    size: Dp,
    modifier: Modifier = Modifier,
    onRemove: ((String) -> Unit)? = null,
) {
    val kb = LocalKbTheme.current
    val context = LocalContext.current
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        names.forEach { name ->
            key(name) {
                val file = remember(name) { AiChatImages.file(context, name) }
                Box {
                    AsyncImage(
                        model = file,
                        contentDescription = stringResource(R.string.ime_ai_chat_picture_item_desc),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(size)
                            .clip(RoundedCornerShape(8.dp))
                            .background(kb.chip),
                    )
                    onRemove?.let { remove ->
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(kb.chip)
                                .clickable { remove(name) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.ime_ai_chat_picture_remove_desc),
                                tint = kb.chipText,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The composer's "+" menu (#882), over it: a row of icons, each named by a
 * long press. Not a sheet: a popup over an input method's window is the
 * untrusted-touch trap, so it opens in place, the way the old picture row
 * did. Image, File and Photo go through the system's own pickers, which take
 * the field away for as long as they are up; the clipboard's picture and the
 * newest screenshot are the reply tool's sources, which do not. The line
 * under it says why the last one asked for did not arrive.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttachMenu(state: KeyboardUiState, slots: ComposerSlots, onChat: (AiChatAction) -> Unit) {
    val kb = LocalKbTheme.current
    val chat = state.aiChat
    val focused = state.focusedIndex(FocusRegion.CHIPS)
    Column(Modifier.fillMaxWidth().padding(bottom = 5.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            slots.menu.forEach { item ->
                val (icon, label) = when (item) {
                    AttachItem.IMAGE -> Icons.Outlined.PhotoLibrary to R.string.ime_ai_chat_attach_image
                    AttachItem.FILE -> Icons.Outlined.AttachFile to R.string.ime_ai_chat_attach_file
                    AttachItem.PHOTO -> Icons.Outlined.PhotoCamera to R.string.ime_ai_chat_attach_photo
                    AttachItem.CLIPBOARD -> Icons.Outlined.Image to R.string.ime_ai_chat_picture_clipboard
                    AttachItem.SCREENSHOT -> Icons.Outlined.Screenshot to R.string.ime_ai_chat_picture_screenshot
                    AttachItem.FIELD -> Icons.Outlined.FormatQuote to
                        if (chat.attachment != null) R.string.ime_ai_chat_attach_remove_desc else R.string.ime_ai_chat_attach_desc
                    AttachItem.PASTE -> Icons.Outlined.ContentPaste to CommonR.string.common_paste
                }
                val enabled = when (item) {
                    AttachItem.IMAGE, AttachItem.PHOTO, AttachItem.CLIPBOARD, AttachItem.SCREENSHOT ->
                        chat.images.size < AiChatStore.MAX_IMAGES
                    AttachItem.FILE -> chat.files.size < AiChatStore.MAX_FILES
                    // Nothing to quote from an empty field, and never from a password.
                    AttachItem.FIELD -> chat.attachment != null || (state.aiHasText && !state.secureField)
                    AttachItem.PASTE -> true
                }
                ChatIconButton(
                    icon,
                    stringResource(label),
                    active = item == AttachItem.FIELD && chat.attachment != null,
                    enabled = enabled,
                    size = 38.dp,
                    modifier = Modifier.focusRing(focused == slots.of(item), CircleShape),
                ) { onChat(attachAction(item)) }
            }
        }
        chat.pictureNotice?.let { notice ->
            Text(
                stringResource(notice),
                color = kb.secondaryText,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/**
 * The files of a message (#882): one chip each, with its name, waiting over
 * the composer with a cross to take it back off, or in a sent bubble.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatFiles(
    files: List<AiChatFile>,
    ink: Color,
    modifier: Modifier = Modifier,
    onRemove: ((AiChatFile) -> Unit)? = null,
) {
    val kb = LocalKbTheme.current
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        files.forEach { file ->
            val shape = RoundedCornerShape(8.dp)
            Row(
                modifier = Modifier
                    .clip(shape)
                    .background(ink.copy(alpha = 0.10f))
                    .padding(start = 7.dp, end = if (onRemove != null) 2.dp else 8.dp, top = 3.dp, bottom = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(fileIcon(file), contentDescription = null, tint = ink, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    file.name,
                    color = ink,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                    modifier = Modifier.widthIn(max = 160.dp),
                )
                onRemove?.let { remove ->
                    Box(
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .clickable { remove(file) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.ime_ai_chat_file_remove_desc),
                            tint = kb.chipText,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

/** The mark a file's chip wears, by what it is. */
fun fileIcon(file: AiChatFile): ImageVector = when {
    file.mime.startsWith("audio/") -> Icons.Outlined.AudioFile
    file.mime.startsWith("video/") -> Icons.Outlined.VideoFile
    file.mime == "application/pdf" -> Icons.Outlined.PictureAsPdf
    else -> Icons.Outlined.Description
}

@Composable
private fun Composer(
    state: KeyboardUiState,
    generating: Boolean,
    reasoning: Boolean,
    canSend: Boolean,
    onChat: (AiChatAction) -> Unit,
    /** Why the next message cannot be sent in this mode, as a string resource. */
    notice: Int? = null,
) {
    val kb = LocalKbTheme.current
    val chat = state.aiChat
    val focused = state.focusedIndex(FocusRegion.CHIPS)
    val slots = ComposerSlots(state, reasoning)
    val shape = kb.cardShape()
    val mode = AiChatMode.of(chat.mode)
    val format = AiAnswerFormat.of(chat.format)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 5.dp),
    ) {
        if (chat.attachMenu) AttachMenu(state, slots, onChat)
        if (chat.optionsMenu) OptionsMenu(mode, format, onChat)
        notice?.let {
            Text(
                stringResource(it),
                color = kb.accent,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 4.dp, start = 4.dp),
            )
        }
        // Shown wherever they were picked: a picture already chosen is not taken
        // back because the field behind turned into a password.
        if (chat.images.isNotEmpty()) {
            ChatPictures(
                chat.images,
                DRAFT_PICTURE_SIZE,
                Modifier.padding(bottom = 5.dp),
                onRemove = { onChat(AiChatAction.RemovePicture(it)) },
            )
        }
        if (chat.files.isNotEmpty()) {
            ChatFiles(
                chat.files,
                kb.chipText,
                Modifier.padding(bottom = 5.dp),
                onRemove = { onChat(AiChatAction.RemoveFile(it)) },
            )
        }
        // One box (#882): what is being written, and under it the controls
        // that belong to it, the Reasoning switch at the start and "+" and
        // Send at the end. A tap on the box anywhere but a control is a tap
        // on the field.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .focusRing(focused == slots.field, shape)
                .frostGlass(kb, shape, FrostSurface.CHIPS)
                .background(kb.chip)
                .chipBorder(kb, shape)
                .clickable(enabled = !chat.composing, indication = null, interactionSource = null) {
                    onChat(AiChatAction.FocusComposer)
                }
                .padding(start = 10.dp, end = 5.dp, top = 7.dp, bottom = 5.dp),
        ) {
            chat.attachment?.let { attachment ->
                Text(
                    when {
                        // A tool's text is named by the tool it came from (#352).
                        attachment.label.isNotEmpty() -> stringResource(
                            if (attachment.fromSelection) {
                                R.string.ime_ai_chat_attached_tool_selection
                            } else {
                                R.string.ime_ai_chat_attached_tool
                            },
                            attachment.label,
                        )
                        else -> pluralStringResource(
                            if (attachment.fromSelection) {
                                R.plurals.ime_ai_chat_attached_selection
                            } else {
                                R.plurals.ime_ai_chat_attached_field
                            },
                            attachment.text.length,
                            attachment.text.length,
                        )
                    },
                    color = kb.accent,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 3.dp, end = 5.dp),
                )
            }
            val hint = stringResource(mode.hintRes)
            if (chat.composing) {
                // The caret, and a tap that moves it, come from the capture
                // ladder's own editor; this field is one of its buffers.
                ClipEditText(
                    text = chat.draft,
                    placeholder = hint,
                    textColor = kb.chipText,
                    placeholderColor = kb.secondaryText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 5.dp)
                        .heightIn(min = 20.dp, max = COMPOSER_MAX_HEIGHT),
                )
            } else {
                Text(
                    chat.draft.ifEmpty { hint },
                    color = if (chat.draft.isEmpty()) kb.secondaryText else kb.chipText,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 5.dp),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (reasoning) {
                    ReasoningSwitch(
                        on = state.settings.ai.chatReasoning,
                        modifier = Modifier.focusRing(focused == slots.reasoning, CircleShape),
                    ) { onChat(AiChatAction.ToggleReasoning) }
                }
                Spacer(Modifier.weight(1f))
                // The mode and format, named on the button while either is
                // not the plain chat's, so a research run is never a surprise.
                val custom = mode != AiChatMode.CHAT || format != AiAnswerFormat.AUTO
                if (custom) {
                    Text(
                        listOfNotNull(
                            stringResource(mode.labelRes).takeIf { mode != AiChatMode.CHAT },
                            stringResource(format.labelRes).takeIf { format != AiAnswerFormat.AUTO },
                        ).joinToString(" · "),
                        color = kb.accent,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false).padding(end = 4.dp),
                    )
                }
                ChatIconButton(
                    if (mode == AiChatMode.CHAT) Icons.Outlined.Tune else mode.icon,
                    stringResource(R.string.ime_ai_chat_mode_desc),
                    active = chat.optionsMenu || custom,
                    modifier = Modifier.focusRing(focused == slots.options, CircleShape),
                ) { onChat(AiChatAction.ToggleOptions) }
                Spacer(Modifier.width(6.dp))
                ChatIconButton(
                    Icons.Outlined.Add,
                    stringResource(R.string.ime_ai_chat_attach_menu_desc),
                    active = chat.attachMenu,
                    modifier = Modifier.focusRing(focused == slots.plus, CircleShape),
                ) { onChat(AiChatAction.ToggleAttachMenu) }
                Spacer(Modifier.width(6.dp))
                ChatIconButton(
                    if (generating) Icons.Outlined.Stop else Icons.Outlined.ArrowUpward,
                    stringResource(if (generating) R.string.ime_ai_chat_stop else R.string.ime_ai_chat_send),
                    active = true,
                    enabled = generating || canSend,
                    modifier = Modifier.focusRing(focused == slots.send, CircleShape),
                ) { onChat(if (generating) AiChatAction.Stop else AiChatAction.Send) }
            }
        }
    }
}

/**
 * The row of modes and answer formats over the composer, in place of a
 * popup for the reason [AttachMenu] gives: chips that scroll sideways, the
 * mode's first, the one in force lit.
 */
@Composable
private fun OptionsMenu(mode: AiChatMode, format: AiAnswerFormat, onChat: (AiChatAction) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            items(AiChatMode.entries) { option ->
                ToolPanelChip(stringResource(option.labelRes), selected = option == mode) {
                    onChat(AiChatAction.SetChatMode(option.id))
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            items(AiAnswerFormat.entries) { option ->
                ToolPanelChip(stringResource(option.labelRes), selected = option == format) {
                    onChat(AiChatAction.SetAnswerFormat(option.id))
                }
            }
        }
    }
}

/**
 * The Reasoning switch at the start of the composer's controls (#882): a
 * small pill, lit while the model is asked to reason. It is the chat's own
 * setting, the same one the app's chat shows, and only here for a model it
 * does something for.
 */
@Composable
private fun ReasoningSwitch(on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val kb = LocalKbTheme.current
    val shape = RoundedCornerShape(50)
    val ink = if (on) kb.chipActiveText else kb.chipText.copy(alpha = kb.chipText.alpha * 0.75f)
    val label = stringResource(R.string.ime_ai_chat_reasoning)
    val state = stringResource(if (on) R.string.ime_ai_chat_reasoning_on_desc else R.string.ime_ai_chat_reasoning_off_desc)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (on) kb.chipActive else Color.Transparent)
            .border(1.dp, ink.copy(alpha = if (on) 0f else 0.35f), shape)
            .toggleable(value = on, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = { onClick() })
            .semantics { stateDescription = state }
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Psychology, contentDescription = null, tint = ink, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = ink, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** A round icon button in the chip colours: the composer's and the header's. */
@Composable
private fun ChatIconButton(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    size: androidx.compose.ui.unit.Dp = 32.dp,
    onClick: () -> Unit,
) {
    val kb = LocalKbTheme.current
    // Scaled from the theme's own alpha, as ToolPanelChip dims: some themes
    // draw chips translucent to begin with.
    fun Color.dim() = if (enabled) this else copy(alpha = alpha * 0.4f)
    IconHint(description, modifier) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .frostGlass(kb, CircleShape, FrostSurface.CHIPS)
                .background((if (active) kb.chipActive else kb.chip).dim())
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = description,
                tint = (if (active) kb.chipActiveText else kb.chipText).dim(),
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

/**
 * An answer's ink. It stands on the panel itself rather than on a chip, so it
 * takes the colour the panel's own headlines are drawn in.
 */
private fun answerInk(kb: KbTheme): Color = kb.modifierKeyText

private val COMPOSER_MAX_HEIGHT = 78.dp
private val DRAFT_PICTURE_SIZE = 48.dp

