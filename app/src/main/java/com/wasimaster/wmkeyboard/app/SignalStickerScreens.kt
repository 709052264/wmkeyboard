package com.wasimaster.wmkeyboard.app

import android.content.Intent
import android.net.Uri
import android.widget.ImageView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.OpenInNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.safeString
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.content.R as ContentR
import com.wasimaster.wmkeyboard.core.addons.ImportLink
import com.wasimaster.wmkeyboard.core.addons.SignalStickerDownloads
import com.wasimaster.wmkeyboard.core.settings.MeteredDecision
import com.wasimaster.wmkeyboard.core.stickers.ApngFrames
import com.wasimaster.wmkeyboard.core.notify.BackgroundTasks
import com.wasimaster.wmkeyboard.core.notify.TaskState
import com.wasimaster.wmkeyboard.core.stickers.StickerImportResult
import com.wasimaster.wmkeyboard.core.stickers.StickerPack
import com.wasimaster.wmkeyboard.core.stickers.StickerPackStore
import com.wasimaster.wmkeyboard.core.stickers.signal.SignalPackManifest
import com.wasimaster.wmkeyboard.core.tools.ToolHttp
import com.wasimaster.wmkeyboard.ime.ui.rememberMediaImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** The Signal sticker packs screen. */
internal const val SIGNAL_STICKERS_ROUTE = "signal_stickers"

/**
 * The preview of one Signal pack. Both halves are lowercase hex, so neither
 * needs encoding to sit in a route.
 */
internal fun signalPackRoute(packId: String, packKey: String): String = "signal_pack/$packId/$packKey"

@Composable
private fun LoadedPack(
    manifest: SignalPackManifest,
    packId: String,
    packKey: String,
    cacheDir: File,
    mine: StickerPack?,
    progress: TaskState.Running?,
    chosen: Set<Int>,
    onChosenChange: (Set<Int>) -> Unit,
    onAdd: () -> Unit,
    onOpenMine: () -> Unit,
) {
    val count = manifest.stickers.size
    // Ticking is for a pack that is not in yet and not on its way in.
    val picking = mine == null && progress == null
    SettingsGroup(manifest.title.ifBlank { stringResource(R.string.import_signal_untitled) }) {
        item {
            WmRow(
                title = pluralStringResource(R.plurals.import_sticker_count, count, count),
                subtitle = manifest.author.takeIf { it.isNotBlank() }
                    ?.let { stringResource(R.string.import_signal_author, it) },
            )
        }
    }

    SettingsGroup {
        item {
            when {
                progress != null -> TaskProgressRow(
                    title = progress.text.orEmpty(),
                    task = progress.copy(text = null),
                    icon = Icons.Outlined.Add,
                    accent = routeAccent("sticker_packs"),
                )

                mine != null -> WmRow(
                    title = stringResource(R.string.import_signal_added_title),
                    icon = SettingsRowIcons[R.string.import_signal_added_title],
                    subtitle = stringResource(R.string.import_signal_added_subtitle, mine.name),
                    accent = routeAccent("sticker_packs"),
                    onClick = onOpenMine,
                )

                else -> WmRow(
                    title = if (chosen.size == count) {
                        stringResource(R.string.import_signal_add_title)
                    } else {
                        pluralStringResource(R.plurals.import_stickers_add_chosen, chosen.size, chosen.size)
                    },
                    subtitle = stringResource(R.string.import_signal_add_subtitle),
                    icon = Icons.Outlined.Add,
                    accent = routeAccent("sticker_packs"),
                    enabled = chosen.isNotEmpty(),
                    onClick = onAdd,
                )
            }
        }
    }

    if (picking && count > 0) {
        StickerPickBar(
            chosen = chosen.size,
            total = count,
            onAll = { onChosenChange(manifest.stickers.mapTo(HashSet()) { it.id }) },
            onNone = { onChosenChange(emptySet()) },
            modifier = Modifier.padding(start = 16.dp, end = 8.dp),
        )
    }

    val loader = rememberMediaImageLoader()
    val unnamed = stringResource(R.string.import_sticker_desc_fallback)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(96.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(((count + 2) / 3 * 104).coerceAtMost(640).dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(manifest.stickers, key = { it.id }) { sticker ->
            val preview by produceState<PreviewSticker?>(null, packId, sticker.id) {
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        SignalStickerDownloads.sticker(packId, packKey, sticker.id, cacheDir)?.let { file ->
                            PreviewSticker(file, animated = ApngFrames.isAnimated(file.readBytes()))
                        }
                    }.getOrNull()
                }
            }
            StickerPickCell(
                checked = if (picking) sticker.id in chosen else null,
                onClick = if (picking) ({ onChosenChange(chosen.withToggled(sticker.id)) }) else null,
            ) {
                val shown = preview
                val label = sticker.emoji.ifBlank { unnamed }
                if (shown != null && shown.animated) {
                    AnimatedPngPreview(shown.file, label)
                } else {
                    AsyncImage(
                        model = shown?.file,
                        contentDescription = label,
                        imageLoader = loader,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** A sticker of the pack being looked at: the decrypted file, and whether it moves. */
private class PreviewSticker(val file: File, val animated: Boolean)

/**
 * An animated Signal sticker, playing.
 *
 * It is an animated PNG until it has been added (that is when it becomes an
 * animated WebP), and nothing on Android plays one: an image loader draws its
 * first frame, which made a pack of animations look like a pack of stills and
 * left no way to tell which a pack was before adding it. So a preview cell
 * that holds one hands it to the decoder library's own drawable, in a plain
 * `ImageView`, which starts and stops it with the cell.
 */
@Composable
private fun AnimatedPngPreview(file: File, label: String) {
    val drawable = remember(file) { runCatching { ApngFrames.drawable(file) }.getOrNull() }
    AndroidView(
        factory = { context ->
            ImageView(context).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        },
        update = { view ->
            view.contentDescription = label
            if (view.drawable !== drawable) view.setImageDrawable(drawable)
        },
        // Lets go of the drawable, which is what stops its decoder thread.
        onRelease = { view -> view.setImageDrawable(null) },
        modifier = Modifier.fillMaxSize(),
    )
}
