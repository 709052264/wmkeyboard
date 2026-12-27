package com.wasimaster.wmkeyboard.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.format.DateUtils
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.safeString
import com.wasimaster.wmkeyboard.core.util.AppToast as Toast
import androidx.annotation.StringRes
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.Redo
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.Undo
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.WrapText
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentCopy
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentPaste
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.focus.FocusRequester
import com.wasimaster.wmkeyboard.core.plugins.PluginFile
import com.wasimaster.wmkeyboard.core.util.requireInputStream
import com.wasimaster.wmkeyboard.core.util.requireOutputStream
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.ArrowBack
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.ArrowForward
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AutoFixHigh
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.BookmarkAdd
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.DataObject
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Delete
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.DriveFileRenameOutline
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FindReplace
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FormatListNumbered
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.History
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Keyboard
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.MoreVert
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PlayArrow
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Publish
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.SaveAlt
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Public
import com.wasimaster.wmkeyboard.core.netlog.OfflineBuild
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Stop
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.TextDecrease
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.TextIncrease
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Tune
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.UnfoldLess
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.plugins.PluginDraft
import com.wasimaster.wmkeyboard.core.plugins.PluginEvent
import com.wasimaster.wmkeyboard.core.plugins.PluginManifest
import com.wasimaster.wmkeyboard.core.plugins.PluginManifestCodec
import com.wasimaster.wmkeyboard.core.plugins.PluginPermission
import com.wasimaster.wmkeyboard.core.plugins.PluginRuntime
import com.wasimaster.wmkeyboard.core.plugins.PluginSnapshot
import com.wasimaster.wmkeyboard.core.plugins.PluginStore
import com.wasimaster.wmkeyboard.core.plugins.PluginWorkspace
import com.wasimaster.wmkeyboard.core.plugins.PluginActionSpec
import com.wasimaster.wmkeyboard.core.plugins.PluginProviderSpec
import com.wasimaster.wmkeyboard.core.plugins.PluginSettingSpec
import com.wasimaster.wmkeyboard.core.plugins.PythonNative
import com.wasimaster.wmkeyboard.core.plugins.resolve
import com.wasimaster.wmkeyboard.core.plugins.ui.LocalPluginPanelStyle
import com.wasimaster.wmkeyboard.core.plugins.ui.PluginInputHost
import com.wasimaster.wmkeyboard.core.plugins.ui.PluginPanelStyle
import com.wasimaster.wmkeyboard.core.plugins.ui.PluginWidgetList
import java.text.NumberFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------
// The drafts list
// ---------------------------------------------------------------------------

/** The plugin editor's front page: a new plugin, and every draft in the workspace. */
@Composable
internal fun PluginIdeProjectsScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val workspace = remember { PluginWorkspace.get(context) }
    val store = remember { PluginStore.get(context) }
    val revision by workspace.revision.collectAsStateWithLifecycle()
    val drafts = remember(revision) { workspace.drafts().map { it to workspace.manifest(it.draftId) } }
    val scope = rememberCoroutineScope()
    var creating by remember { mutableStateOf<PluginTemplate?>(null) }
    var deleting by remember { mutableStateOf<PluginDraft?>(null) }
    val untitled = stringResource(R.string.plugin_ide_draft_untitled)
    val newError = stringResource(R.string.plugin_ide_new_error)
    val notAPlugin = stringResource(R.string.plugin_ide_import_not_a_plugin_error)
    val importFailed = stringResource(R.string.plugin_ide_import_failed_error)
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.requireInputStream(uri).use { importDraft(workspace, it) } }
                    .getOrElse { DraftImport.Failed }
            }
            when (result) {
                is DraftImport.Created -> onNavigate("plugin_ide/${result.draft.draftId}")
                is DraftImport.Refused -> Toast.makeText(context, result.reason.resolve(context), Toast.LENGTH_LONG).show()
                is DraftImport.NotAPlugin -> Toast.makeText(context, notAPlugin, Toast.LENGTH_LONG).show()
                is DraftImport.Failed -> Toast.makeText(context, importFailed, Toast.LENGTH_LONG).show()
            }
        }
    }

    // No scroller of its own: SettingsScreen already wraps this content in a
    // Column(verticalScroll).
    SettingsGroup {
        item {
            WmRow(
                title = stringResource(R.string.plugin_ide_new_title),
                icon = SettingsRowIcons[R.string.plugin_ide_new_title],
                subtitle = stringResource(R.string.plugin_ide_new_subtitle),
                trailing = { Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null) },
                onClick = { creating = PluginTemplate.BLANK },
            )
        }
    }

    SettingsGroup(stringResource(R.string.plugin_ide_templates_title)) {
        for (template in PluginTemplate.entries) {
            if (template == PluginTemplate.BLANK) continue
            item { TemplateCard(template) { creating = template } }
        }
        item {
            WmRow(
                title = stringResource(R.string.plugin_ide_import_title),
                icon = SettingsRowIcons[R.string.plugin_ide_import_title],
                subtitle = stringResource(R.string.plugin_ide_import_subtitle),
                trailing = { Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null) },
                onClick = { importLauncher.launch(PluginFile.IMPORT_MIME_TYPES) },
            )
        }
    }

    SettingsGroup(stringResource(R.string.plugin_ide_drafts_title)) {
        if (drafts.isEmpty()) {
            item { CaptionText(stringResource(R.string.plugin_ide_drafts_empty)) }
        } else {
            for ((draft, manifest) in drafts) {
                item(key = draft.draftId) {
                    val edited = DateUtils.getRelativeTimeSpanString(
                        draft.updatedAt,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS,
                    ).toString()
                    val subtitle = if (draft.publishedVersion.isNotEmpty()) {
                        stringResource(R.string.plugin_ide_draft_published_label, draft.publishedVersion, edited)
                    } else {
                        stringResource(R.string.plugin_ide_draft_edited_label, edited)
                    }
                    WmRow(
                        title = manifest?.name?.ifBlank { null } ?: untitled,
                        subtitle = subtitle,
                        swipeActions = listOf(
                            SwipeAction(
                                Icons.Outlined.ContentCopy,
                                stringResource(R.string.plugin_ide_duplicate_draft_desc),
                            ) {
                                scope.launch {
                                    val copy = withContext(Dispatchers.IO) { workspace.duplicate(draft.draftId) }
                                    if (copy == null) Toast.makeText(context, newError, Toast.LENGTH_LONG).show()
                                }
                            },
                            deleteSwipeAction(stringResource(R.string.plugin_ide_delete_draft_desc)) { deleting = draft },
                        ),
                        trailing = {
                            Row {
                                IconButton(onClick = {
                                    scope.launch {
                                        val copy = withContext(Dispatchers.IO) { workspace.duplicate(draft.draftId) }
                                        if (copy == null) Toast.makeText(context, newError, Toast.LENGTH_LONG).show()
                                    }
                                }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.plugin_ide_duplicate_draft_desc))
                                }
                                IconButton(onClick = { deleting = draft }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.plugin_ide_delete_draft_desc))
                                }
                            }
                        },
                        onClick = { onNavigate("plugin_ide/${draft.draftId}") },
                    )
                }
            }
        }
    }

    creating?.let { template ->
        NewPluginDialog(
            initialName = if (template == PluginTemplate.BLANK) null else stringResource(template.nameRes),
            onDismiss = { creating = null },
            onCreate = { name ->
                creating = null
                scope.launch {
                    val draft = withContext(Dispatchers.IO) { newDraftFromTemplate(context, workspace, store, template, name) }
                    if (draft != null) {
                        onNavigate("plugin_ide/${draft.draftId}")
                    } else {
                        Toast.makeText(context, newError, Toast.LENGTH_LONG).show()
                    }
                }
            },
        )
    }

    deleting?.let { draft ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.plugin_ide_delete_draft_title)) },
            text = { Text(stringResource(R.string.plugin_ide_delete_draft_body)) },
            confirmButton = {
                TextButton({
                    workspace.delete(draft.draftId)
                    deleting = null
                }) { Text(stringResource(CommonR.string.common_delete)) }
            },
            dismissButton = {
                TextButton({ deleting = null }) { Text(stringResource(CommonR.string.common_cancel)) }
            },
        )
    }
}

@Composable
private fun NewPluginDialog(initialName: String? = null, onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    val fallback = stringResource(R.string.plugin_ide_new_default_name)
    var name by rememberSaveable { mutableStateOf(initialName ?: fallback) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.plugin_ide_new_title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(PluginManifestCodec.MAX_NAME) },
                label = { Text(stringResource(R.string.plugin_ide_new_name_hint)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton({ onCreate(name.trim().ifBlank { fallback }) }) {
                Text(stringResource(R.string.plugin_ide_new_action))
            }
        },
        dismissButton = {
            TextButton(onDismiss) { Text(stringResource(CommonR.string.common_cancel)) }
        },
    )
}

// ---------------------------------------------------------------------------
// The code screen
// ---------------------------------------------------------------------------

/** The code text size in points, and the steps Larger text and Smaller text move between. */
private const val DEFAULT_TEXT_SIZE = 14

/** The shared plugin renderer, dressed in this app's Material colours. No focus ring, no chip outline. */
@Composable
internal fun rememberMaterialPluginStyle(): PluginPanelStyle {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    return remember(colors, shape) {
        PluginPanelStyle(
            text = colors.onSurface,
            secondaryText = colors.onSurfaceVariant,
            surface = colors.surfaceContainerHigh,
            onSurface = colors.onSurface,
            accent = colors.primary,
            cardShape = shape,
            cardBorder = { modifier, _ -> modifier },
            ring = { modifier, _ -> modifier },
            chip = { label, selected, enabled, modifier, onClick ->
                FilterChip(selected = selected, onClick = onClick, label = { Text(label) }, enabled = enabled, modifier = modifier)
            },
            danger = colors.error,
            icon = { name, tint, size ->
                Icon(
                    com.wasimaster.wmkeyboard.ime.ui.pluginActionIcon(name),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(size),
                )
            },
            accentContainer = colors.primary,
            onAccentContainer = colors.onPrimary,
            buttonShape = CircleShape,
        )
    }
}

private fun copyText(context: Context, text: String, confirmation: String) {
    runCatching {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("plugin", text))
        Toast.makeText(context, confirmation, Toast.LENGTH_SHORT).show()
    }
}

