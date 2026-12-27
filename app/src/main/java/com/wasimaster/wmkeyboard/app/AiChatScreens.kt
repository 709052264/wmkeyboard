package com.wasimaster.wmkeyboard.app

import com.wasimaster.wmkeyboard.app.share.AppShareSheet
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.FileProvider
import com.wasimaster.wmkeyboard.app.AiChatPickActivity
import com.wasimaster.wmkeyboard.core.aichat.AiChatFile
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ArrowUpward
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AttachFile
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Image
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.DriveFileRenameOutline
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.SelectAll
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.focus.focusRequester
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Psychology
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentCopy
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Edit
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.OutlinedFlag
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentPaste
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PhotoCamera
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PhotoLibrary
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.safeString
import com.wasimaster.wmkeyboard.ime.aichat.AiChatFiles
import com.wasimaster.wmkeyboard.ime.aichat.AiChatImages
import com.wasimaster.wmkeyboard.ime.ui.fileIcon
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.wasimaster.wmkeyboard.core.util.AppToast as Toast
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.ArrowBack
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Lock
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Delete
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Refresh
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Mic
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.RecordVoiceOver
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.annotation.StringRes
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.BuildConfig
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.aichat.AiChatConversation
import com.wasimaster.wmkeyboard.core.aichat.AiChatMessage
import com.wasimaster.wmkeyboard.core.aichat.AiChatStore
import com.wasimaster.wmkeyboard.core.settings.AiProvider
import com.wasimaster.wmkeyboard.core.support.Support
import com.wasimaster.wmkeyboard.core.tools.AiThinking
import com.wasimaster.wmkeyboard.core.tools.AiClient
import com.wasimaster.wmkeyboard.core.tools.AiPrivacy
import com.wasimaster.wmkeyboard.core.settings.aiThrough
import com.wasimaster.wmkeyboard.core.tools.AiToolActivity
import com.wasimaster.wmkeyboard.ime.aichat.AiChatController
import com.wasimaster.wmkeyboard.ime.aichat.AiChatController.ModelChoice
import com.wasimaster.wmkeyboard.core.aicore.GeminiNano
import com.wasimaster.wmkeyboard.ime.ui.ChatMarkdown
import com.wasimaster.wmkeyboard.ime.ui.ChatMarkdownColors
import com.wasimaster.wmkeyboard.ime.ui.ChatChain
import com.wasimaster.wmkeyboard.ime.ui.hintRes
import com.wasimaster.wmkeyboard.ime.ui.icon
import com.wasimaster.wmkeyboard.ime.ui.labelRes
import com.wasimaster.wmkeyboard.ime.aichat.AiChatExport
import com.wasimaster.wmkeyboard.core.tools.AiAnswerFormat
import com.wasimaster.wmkeyboard.core.tools.AiChatMode
import com.wasimaster.wmkeyboard.core.tools.AiFollowUps
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ExpandMore
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Share
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SuggestionChip
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.ime.R as ImeR

private fun Set<Long>.toggled(id: Long): Set<Long> = if (id in this) this - id else this + id

/**
 * What picking brought in: pictures scaled into the chat's folder, files read
 * or copied, and why the last one that did not arrive did not, as a string
 * resource (0 when everything did). Blocking.
 */
private fun importPicks(
    context: Context,
    uris: List<Uri>,
    asFiles: Boolean,
    keep: Boolean,
    haveImages: Int,
    haveFiles: Int,
): Triple<List<String>, List<AiChatFile>, Int> {
    val images = ArrayList<String>()
    val files = ArrayList<AiChatFile>()
    var notice = 0
    for (uri in uris) {
        val imported = if (asFiles) AiChatFiles.import(context, uri, keep) else AiChatFiles.Imported.Picture
        when (imported) {
            AiChatFiles.Imported.Picture -> when {
                haveImages + images.size >= AiChatStore.MAX_IMAGES -> notice = ImeR.string.ime_ai_chat_attach_full
                else -> AiChatImages.import(context, uri, keep)?.let(images::add)
                    ?: run { notice = ImeR.string.ime_ai_chat_picture_unreadable }
            }
            is AiChatFiles.Imported.Done ->
                if (haveFiles + files.size >= AiChatStore.MAX_FILES) {
                    notice = ImeR.string.ime_ai_chat_attach_full
                } else {
                    files += imported.file
                }
            AiChatFiles.Imported.TooBig -> notice = ImeR.string.ime_ai_chat_file_too_big
            AiChatFiles.Imported.Unreadable -> notice = ImeR.string.ime_ai_chat_file_unreadable
        }
    }
    return Triple(images, files, notice)
}

private fun copyText(context: Context, text: String) {
    runCatching {
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText("", text))
    }
}

/** [ChatChain] in Material colours: a page opens in the browser, an address copies. */
@Composable
private fun Chain(
    reasoning: String,
    live: Boolean,
    uses: List<AiToolActivity>,
    ink: Color,
    onCopy: (String) -> Unit,
    onUndoMemory: ((Int) -> Unit)? = null,
) {
    val uriHandler = LocalUriHandler.current
    ChatChain(
        reasoning = reasoning,
        reasoningLive = live,
        uses = uses,
        colors = ChatMarkdownColors(
            text = ink,
            dim = ink.copy(alpha = 0.7f),
            codeBackground = ink.copy(alpha = 0.10f),
        ),
        errorColor = MaterialTheme.colorScheme.error,
        onOpen = { url -> runCatching { uriHandler.openUri(url) } },
        onCopy = onCopy,
        fontSize = MaterialTheme.typography.labelMedium.fontSize,
        textSize = MaterialTheme.typography.bodyMedium.fontSize,
        // The same controller runs the keyboard's chat, so a question asked
        // here is the one asked there; either screen can answer it (#573).
        onApproval = { AiChatController.answerTool(it) },
        onUndoMemory = onUndoMemory,
    )
}

/** One of the icons under a message: no fill, named for TalkBack. */
@Composable
private fun MessageAction(icon: ImageVector, @StringRes label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
        Icon(
            icon,
            contentDescription = stringResource(label),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Pictures in a row (#698): the ones about to be sent, each with a way to take
 * it back off, or the ones a sent message carried. A picture whose file has
 * gone shows as an empty tile rather than not at all, so the numbers a model
 * uses still line up with what is on screen.
 */
@Composable
private fun ChatPictures(names: List<String>, modifier: Modifier = Modifier, onRemove: ((String) -> Unit)? = null) {
    val context = LocalContext.current
    LazyRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(names) { name ->
            Box {
                AsyncImage(
                    model = AiChatImages.file(context, name),
                    contentDescription = stringResource(R.string.ai_chat_picture_desc),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(PICTURE_SIZE)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
                onRemove?.let { remove ->
                    IconButton(
                        onClick = { remove(name) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(28.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.ai_chat_picture_remove_desc),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)),
                        )
                    }
                }
            }
        }
    }
}

private val PICTURE_SIZE = 72.dp

/**
 * The message box (#882): one rounded box holding what is being written, and
 * under it the controls that belong to it, the Reasoning switch at the start
 * and "+" and Send at the end, the same as the keyboard's chat.
 */
@Composable
private fun Composer(
    draft: String,
    onDraft: (String) -> Unit,
    generating: Boolean,
    canSend: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    /** Opens the "+" sheet; null while an answer is coming in. */
    onAttach: (() -> Unit)? = null,
    /** Starts listening for a spoken question (#1402); null while one can't be asked. */
    onMic: (() -> Unit)? = null,
    /** The Reasoning switch's state; null hides it, for a model it does nothing for. */
    reasoning: Boolean? = null,
    onReasoning: (Boolean) -> Unit = {},
    mode: AiChatMode = AiChatMode.CHAT,
    format: AiAnswerFormat = AiAnswerFormat.AUTO,
    onMode: (AiChatMode) -> Unit = {},
    onFormat: (AiAnswerFormat) -> Unit = {},
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(start = 4.dp, end = 6.dp, top = 2.dp, bottom = 6.dp)) {
            TextField(
                value = draft,
                onValueChange = onDraft,
                placeholder = { Text(stringResource(mode.hintRes)) },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 6,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                ),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The switches scroll sideways rather than squeeze the buttons
                // at the end off a narrow screen.
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (reasoning != null) {
                        FilterChip(
                            selected = reasoning,
                            onClick = { onReasoning(!reasoning) },
                            label = { Text(stringResource(ImeR.string.ime_ai_chat_reasoning)) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                        )
                    }
                    PickerChip(
                        selected = mode != AiChatMode.CHAT,
                        icon = mode.icon,
                        label = stringResource(mode.labelRes),
                        description = stringResource(ImeR.string.ime_ai_chat_mode_desc),
                        options = AiChatMode.entries.map { Triple(it, it.icon, stringResource(it.labelRes)) },
                        onPick = onMode,
                    )
                    PickerChip(
                        selected = format != AiAnswerFormat.AUTO,
                        icon = format.icon,
                        label = stringResource(format.labelRes),
                        description = stringResource(ImeR.string.ime_ai_chat_format_desc),
                        options = AiAnswerFormat.entries.map { Triple(it, it.icon, stringResource(it.labelRes)) },
                        onPick = onFormat,
                    )
                }
                IconButton(onClick = { onMic?.invoke() }, enabled = onMic != null) {
                    Icon(
                        Icons.Outlined.Mic,
                        contentDescription = stringResource(R.string.ai_chat_speak_mic),
                    )
                }
                IconButton(onClick = { onAttach?.invoke() }, enabled = onAttach != null) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(ImeR.string.ime_ai_chat_attach_menu_desc))
                }
                if (generating) {
                    FilledIconButton(onClick = onStop) {
                        Icon(
                            Icons.Outlined.Stop,
                            contentDescription = stringResource(ImeR.string.ime_ai_chat_stop),
                        )
                    }
                } else {
                    FilledIconButton(onClick = onSend, enabled = canSend) {
                        Icon(
                            Icons.Outlined.ArrowUpward,
                            contentDescription = stringResource(ImeR.string.ime_ai_chat_send),
                        )
                    }
                }
            }
        }
    }
}

/** A chip that opens a menu of [options] under it: the message box's mode and format. */
@Composable
private fun <T> PickerChip(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    description: String,
    options: List<Triple<T, ImageVector, String>>,
    onPick: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected,
            onClick = { open = true },
            label = { Text(label, maxLines = 1) },
            leadingIcon = { Icon(icon, contentDescription = description, modifier = Modifier.size(18.dp)) },
            trailingIcon = { Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp)) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (value, mark, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    leadingIcon = { Icon(mark, contentDescription = null) },
                    onClick = {
                        open = false
                        onPick(value)
                    },
                )
            }
        }
    }
}

/** The Share icon under an answer, with its menu: a Markdown file, a PDF, or the text. */
@Composable
private fun ShareAction(onShare: (AiChatExport.Kind) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        MessageAction(Icons.Outlined.Share, ImeR.string.ime_ai_chat_share) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            listOf(
                AiChatExport.Kind.MARKDOWN to ImeR.string.ime_ai_chat_share_markdown,
                AiChatExport.Kind.PDF to ImeR.string.ime_ai_chat_share_pdf,
                AiChatExport.Kind.TEXT to ImeR.string.ime_ai_chat_share_text,
            ).forEach { (kind, label) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    onClick = {
                        open = false
                        onShare(kind)
                    },
                )
            }
        }
    }
}

