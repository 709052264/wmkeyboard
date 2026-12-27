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
import com.wasimaster.wmkeyboard.BuildConfig
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.safeString
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.content.R as ContentR
import com.wasimaster.wmkeyboard.core.addons.ImportLink
import com.wasimaster.wmkeyboard.core.addons.TelegramStickerDownloads
import com.wasimaster.wmkeyboard.core.endpoints.ServiceEndpoint
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.OpenInNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Link
import com.wasimaster.wmkeyboard.core.settings.MeteredDecision
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import com.wasimaster.wmkeyboard.core.notify.BackgroundTasks
import com.wasimaster.wmkeyboard.core.notify.TaskState
import com.wasimaster.wmkeyboard.core.stickers.StickerImportResult
import com.wasimaster.wmkeyboard.core.stickers.StickerPack
import com.wasimaster.wmkeyboard.core.stickers.StickerPackAdoption
import com.wasimaster.wmkeyboard.core.stickers.StickerPackStore
import com.wasimaster.wmkeyboard.core.stickers.telegram.TelegramSticker
import com.wasimaster.wmkeyboard.core.stickers.telegram.TelegramStickerFormat
import com.wasimaster.wmkeyboard.core.stickers.telegram.TelegramStickerSet
import com.wasimaster.wmkeyboard.core.stickers.telegram.TgsFrames
import com.wasimaster.wmkeyboard.core.tools.ToolHttp
import com.wasimaster.wmkeyboard.ime.ui.rememberMediaImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** The Telegram sticker sets screen. */
internal const val TELEGRAM_STICKERS_ROUTE = "telegram_stickers"

/** The preview of one Telegram set. A set name is letters, digits and underscores only. */
internal fun telegramPackRoute(setName: String): String = "telegram_pack/$setName"

/** What one cell of the grid shows. */
private sealed interface SetPreview {
    /** A file any image loader reads: a still sticker, or the still of a video one. */
    class Picture(val file: File) : SetPreview

    /** An animated sticker, parsed and ready to play. */
    class Lottie(val animation: TgsFrames.Animation) : SetPreview
}

/** Fetches what the cell for [sticker] shows. Blocking. */
private fun preview(token: String, setName: String, sticker: TelegramSticker, cacheDir: File): SetPreview? =
    when (sticker.format) {
        TelegramStickerFormat.STATIC ->
            TelegramStickerDownloads.sticker(token, setName, sticker, cacheDir)?.let(SetPreview::Picture)

        TelegramStickerFormat.ANIMATED ->
            TelegramStickerDownloads.sticker(token, setName, sticker, cacheDir)
                ?.let { TgsFrames.load(it.readBytes()) }
                ?.let(SetPreview::Lottie)
                // A file Lottie cannot read still has Telegram's still of it.
                ?: TelegramStickerDownloads.thumbnail(token, setName, sticker, cacheDir)?.let(SetPreview::Picture)

        TelegramStickerFormat.VIDEO ->
            TelegramStickerDownloads.thumbnail(token, setName, sticker, cacheDir)?.let(SetPreview::Picture)
    }

