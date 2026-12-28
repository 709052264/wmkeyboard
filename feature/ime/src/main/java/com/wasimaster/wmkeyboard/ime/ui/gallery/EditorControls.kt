package com.wasimaster.wmkeyboard.ime.ui.gallery

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.icons.SymbolIcons
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.FormatAlignLeft
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AlignHorizontalCenter
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AlignHorizontalRight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ArrowOutward
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AutoAwesome
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.BlurOn
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.WbTwilight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Brush
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Contrast
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Crop
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Delete
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Draw
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Edit
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.EmojiEmotions
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FilterBAndW
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Flip
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Grain
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.GridOn
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Highlight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.InvertColors
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.LightMode
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Opacity
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Palette
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PhotoSizeSelectLarge
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Rotate90DegreesCw
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Thermostat
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.TextFields
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Texture
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Tune
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.WbSunny
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.DarkMode
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.CenterFocusStrong
import com.wasimaster.wmkeyboard.core.media.gallery.MediaPrep
import com.wasimaster.wmkeyboard.core.media.gallery.edit.AdjustKnob
import com.wasimaster.wmkeyboard.core.media.gallery.edit.BrushKind
import com.wasimaster.wmkeyboard.core.media.gallery.edit.CropAspect
import com.wasimaster.wmkeyboard.core.media.gallery.edit.CropMath
import com.wasimaster.wmkeyboard.core.media.gallery.edit.PhotoEdit
import com.wasimaster.wmkeyboard.core.media.gallery.edit.PhotoEditRenderer
import com.wasimaster.wmkeyboard.core.media.gallery.edit.PhotoFilter
import com.wasimaster.wmkeyboard.core.media.gallery.edit.TextAlign
import com.wasimaster.wmkeyboard.core.media.gallery.edit.TextStyle
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.upscale.UpscaleModels
import com.wasimaster.wmkeyboard.core.upscale.UpscaleTiles
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.gallery.EditorTool
import com.wasimaster.wmkeyboard.ime.gallery.EditorUi
import com.wasimaster.wmkeyboard.ime.gallery.GalleryAction
import com.wasimaster.wmkeyboard.ime.gallery.GalleryCallbacks
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private fun toolIcon(t: EditorTool): ImageVector = when (t) {
    EditorTool.CROP -> Icons.Outlined.Crop
    EditorTool.DRAW -> Icons.Outlined.Draw
    EditorTool.TEXT -> Icons.Outlined.TextFields
    EditorTool.STICKER -> Icons.Outlined.EmojiEmotions
    EditorTool.FILTER -> Icons.Outlined.FilterBAndW
    EditorTool.ADJUST -> Icons.Outlined.Tune
    EditorTool.UPSCALE -> Icons.Outlined.PhotoSizeSelectLarge
}

private fun toolLabel(t: EditorTool): Int = when (t) {
    EditorTool.CROP -> R.string.ime_gallery_tool_crop
    EditorTool.DRAW -> R.string.ime_gallery_tool_draw
    EditorTool.TEXT -> R.string.ime_gallery_tool_text
    EditorTool.STICKER -> R.string.ime_gallery_tool_stickers
    EditorTool.FILTER -> R.string.ime_gallery_tool_filters
    EditorTool.ADJUST -> R.string.ime_gallery_tool_adjust
    EditorTool.UPSCALE -> R.string.ime_gallery_tool_upscale
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

// ---- Crop -----------------------------------------------------------------

// ---- Draw -------------------------------------------------------------------

// ---- Text -------------------------------------------------------------------

// ---- Stickers ---------------------------------------------------------------

// ---- Filters ----------------------------------------------------------------

private fun filterLabel(f: PhotoFilter): Int = when (f) {
    PhotoFilter.ORIGINAL -> R.string.ime_gallery_filter_original
    PhotoFilter.VIVID -> R.string.ime_gallery_filter_vivid
    PhotoFilter.WARM -> R.string.ime_gallery_filter_warm
    PhotoFilter.COOL -> R.string.ime_gallery_filter_cool
    PhotoFilter.MONO -> R.string.ime_gallery_filter_mono
    PhotoFilter.NOIR -> R.string.ime_gallery_filter_noir
    PhotoFilter.FADE -> R.string.ime_gallery_filter_fade
    PhotoFilter.SEPIA -> R.string.ime_gallery_filter_sepia
    PhotoFilter.CHROME -> R.string.ime_gallery_filter_chrome
    PhotoFilter.DRAMATIC -> R.string.ime_gallery_filter_dramatic
    PhotoFilter.MATTE -> R.string.ime_gallery_filter_matte
    PhotoFilter.RETRO -> R.string.ime_gallery_filter_retro
    PhotoFilter.LUSH -> R.string.ime_gallery_filter_lush
    PhotoFilter.DUSK -> R.string.ime_gallery_filter_dusk
}

// ---- Upscale ----------------------------------------------------------------

// ---- Adjust -----------------------------------------------------------------

