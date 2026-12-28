package com.wasimaster.wmkeyboard.ime.ui.files

import android.media.MediaPlayer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil3.compose.AsyncImage
import com.wasimaster.wmkeyboard.core.files.DocFiles
import com.wasimaster.wmkeyboard.core.files.FileEntry
import com.wasimaster.wmkeyboard.core.files.FileKind
import com.wasimaster.wmkeyboard.core.files.FileKinds
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ChevronLeft
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Download
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ChevronRight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentCopy
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Folder
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FolderOpen
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Info
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.InstallMobile
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.KeyboardArrowDown
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.OpenInNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Pause
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PlayArrow
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Send
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Share
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.TextFields
import com.wasimaster.wmkeyboard.core.plugins.resolve
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.files.FileAction
import com.wasimaster.wmkeyboard.ime.files.FileManagerUi
import com.wasimaster.wmkeyboard.ime.files.PreviewUi
import com.wasimaster.wmkeyboard.ime.files.TypeWhat
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.clock.PillButton
import com.wasimaster.wmkeyboard.ime.ui.clock.RoundButton
import com.wasimaster.wmkeyboard.ime.ui.codeFontFamily
import com.wasimaster.wmkeyboard.ime.ui.gallery.MAX_ZOOM
import com.wasimaster.wmkeyboard.ime.ui.gallery.MediaThumb
import com.wasimaster.wmkeyboard.ime.ui.gallery.OnPhoto
import com.wasimaster.wmkeyboard.ime.ui.gallery.PhotoBackdrop
import com.wasimaster.wmkeyboard.ime.ui.gallery.PictureDetail
import com.wasimaster.wmkeyboard.ime.ui.gallery.ZOOM_EPSILON
import com.wasimaster.wmkeyboard.ime.ui.gallery.rememberGalleryImageLoader
import com.wasimaster.wmkeyboard.ime.ui.gallery.stillSize
import com.wasimaster.wmkeyboard.ime.ui.gallery.zoomAndPan
import com.wasimaster.wmkeyboard.ime.ui.highlight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private fun clock(ms: Int): String = clockOf(ms)

/**
 * Send to chat first, then Type (its choices above it), Share and Open;
 * a text file also offers Copy text. Nothing types into a password field.
 */
@Composable
private fun PreviewActions(ui: FileManagerUi, preview: PreviewUi, act: (FileAction) -> Unit) {
    val kb = LocalKbTheme.current
    val textual = FileKinds.isTextual(preview.kind) && !preview.byPlugin
    val media = !preview.byPlugin && (preview.kind == FileKind.IMAGE || preview.kind == FileKind.VIDEO || preview.kind == FileKind.AUDIO)
    if (media) {
        Row(
            Modifier.fillMaxWidth().background(PhotoBackdrop).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillButton(stringResource(R.string.ime_files_send_to_chat), modifier = Modifier.weight(1f), icon = Icons.Outlined.Send, primary = true) { act(FileAction.Send) }
            if (!ui.secureField) RoundButton(icon = Icons.Outlined.TextFields, description = stringResource(R.string.ime_files_type), size = 36.dp) { act(FileAction.ToggleTypeMenu) }
            RoundButton(icon = Icons.Outlined.Share, description = stringResource(R.string.ime_files_share), size = 36.dp) { act(FileAction.Share) }
            RoundButton(icon = Icons.Outlined.OpenInNew, description = stringResource(R.string.ime_files_open_with), size = 36.dp) { act(FileAction.OpenWith) }
        }
    } else {
        val importable = preview.importable != null
        ActionStrip(
            buildList {
                // A file the app imports leads with Import, the one thing most people open it for.
                if (importable) add(BarAction(Icons.Outlined.InstallMobile, stringResource(R.string.ime_files_import), primary = true) { act(FileAction.Import) })
                add(BarAction(Icons.Outlined.Send, stringResource(R.string.ime_files_send), primary = !importable) { act(FileAction.Send) })
                if (!ui.secureField) add(BarAction(Icons.Outlined.KeyboardArrowDown, stringResource(R.string.ime_files_type)) { act(FileAction.ToggleTypeMenu) })
                if (textual && preview.text != null) add(BarAction(Icons.Outlined.ContentCopy, stringResource(R.string.ime_files_copy_text)) { act(FileAction.CopyText) })
                add(BarAction(Icons.Outlined.Share, stringResource(R.string.ime_files_share)) { act(FileAction.Share) })
                add(BarAction(Icons.Outlined.OpenInNew, stringResource(R.string.ime_files_open_with)) { act(FileAction.OpenWith) })
            },
        )
    }
}

internal fun kindName(kind: FileKind): Int = when (kind) {
    FileKind.FOLDER -> R.string.ime_files_kind_folder
    FileKind.IMAGE -> R.string.ime_files_kind_image
    FileKind.VIDEO -> R.string.ime_files_kind_video
    FileKind.AUDIO -> R.string.ime_files_kind_audio
    FileKind.PDF -> R.string.ime_files_kind_pdf
    FileKind.DOC -> R.string.ime_files_kind_doc
    FileKind.SHEET -> R.string.ime_files_kind_sheet
    FileKind.SLIDES -> R.string.ime_files_kind_slides
    FileKind.TEXT -> R.string.ime_files_kind_text
    FileKind.CODE -> R.string.ime_files_kind_code
    FileKind.ARCHIVE -> R.string.ime_files_kind_archive
    FileKind.APK -> R.string.ime_files_kind_apk
    FileKind.EBOOK -> R.string.ime_files_kind_ebook
    FileKind.FONT -> R.string.ime_files_kind_font
    FileKind.OTHER -> R.string.ime_files_kind_other
}

