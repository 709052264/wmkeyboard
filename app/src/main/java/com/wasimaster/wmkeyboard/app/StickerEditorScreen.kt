package com.wasimaster.wmkeyboard.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.wasimaster.wmkeyboard.core.ui.stringResource
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as CropRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.icons.SymbolIcons
import com.wasimaster.wmkeyboard.core.media.gallery.edit.CropAspect
import com.wasimaster.wmkeyboard.core.media.gallery.edit.CropHandle
import com.wasimaster.wmkeyboard.core.media.gallery.edit.CropRect as CropWindow
import com.wasimaster.wmkeyboard.core.mlkit.MlKitInit
import com.wasimaster.wmkeyboard.core.stickers.ProcessedSticker
import com.wasimaster.wmkeyboard.core.stickers.StickerAddResult
import com.wasimaster.wmkeyboard.core.stickers.StickerCrop
import com.wasimaster.wmkeyboard.core.stickers.StickerImage
import com.wasimaster.wmkeyboard.core.stickers.StickerPackStore
import com.wasimaster.wmkeyboard.core.stickers.SubjectCutout
import com.wasimaster.wmkeyboard.core.upscale.UpscaleKind
import com.wasimaster.wmkeyboard.core.upscale.Upscaler
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.wasimaster.wmkeyboard.common.R as CommonR
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.BorderStyle
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Colorize
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Crop
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Restore

/** Settings route hosting the sticker editor. */
internal const val STICKER_EDITOR_ROUTE = "sticker_editor"

/** How deep undo goes. Each step is one alpha snapshot, up to 1 MB. */
private const val UNDO_DEPTH = 12

/** The threshold slider shows the tolerance as a percentage. */
private const val PERCENT = 100f

private const val OPAQUE = 0xFF000000.toInt()

/** A frame whose edges each moved less than this, in source pixels, was not dragged. */
private const val STILL_PX = 0.1f

/**
 * Where a [width] × [height] picture sits in [box]: as large as fits whole,
 * centred. The crop step and the brush canvas both draw this way, so the
 * whole picture is always on screen whatever shape it is.
 */
private fun fitInto(box: IntSize, width: Int, height: Int): CropRect {
    if (box.width <= 0 || box.height <= 0 || width <= 0 || height <= 0) return CropRect.Zero
    val scale = min(box.width / width.toFloat(), box.height / height.toFloat())
    val shownWidth = width * scale
    val shownHeight = height * scale
    val left = (box.width - shownWidth) / 2f
    val top = (box.height - shownHeight) / 2f
    return CropRect(left, top, left + shownWidth, top + shownHeight)
}

/** Which sides of the crop frame a drag holds. None of them means it moves the frame. */
private class CropGrip(val left: Boolean, val top: Boolean, val right: Boolean, val bottom: Boolean) {
    val moves: Boolean get() = !left && !top && !right && !bottom

    /** The same hold, as the crop maths the gallery's editor uses names it. */
    val handle: CropHandle
        get() = when {
            left && top -> CropHandle.TOP_LEFT
            right && top -> CropHandle.TOP_RIGHT
            left && bottom -> CropHandle.BOTTOM_LEFT
            right && bottom -> CropHandle.BOTTOM_RIGHT
            left -> CropHandle.LEFT
            right -> CropHandle.RIGHT
            top -> CropHandle.TOP
            bottom -> CropHandle.BOTTOM
            else -> CropHandle.MOVE
        }
}

/** [crop] after a drag of [delta] source pixels on [grip], of any shape, kept inside the picture. */
private fun dragged(crop: CropRect, grip: CropGrip, delta: Offset, width: Float, height: Float): CropRect {
    if (grip.moves) {
        return crop.translate(
            delta.x.coerceIn(-crop.left, width - crop.right),
            delta.y.coerceIn(-crop.top, height - crop.bottom),
        )
    }
    val smallest = min(StickerCrop.MIN_SIDE_PX, min(width, height))
    // One limit at a time: a frame a rounding under the smallest, against an
    // edge, has them the wrong way round, and coerceIn throws on that.
    return CropRect(
        left = if (grip.left) (crop.left + delta.x).coerceAtMost(crop.right - smallest).coerceAtLeast(0f) else crop.left,
        top = if (grip.top) (crop.top + delta.y).coerceAtMost(crop.bottom - smallest).coerceAtLeast(0f) else crop.top,
        right = if (grip.right) (crop.right + delta.x).coerceAtLeast(crop.left + smallest).coerceAtMost(width) else crop.right,
        bottom = if (grip.bottom) (crop.bottom + delta.y).coerceAtLeast(crop.top + smallest).coerceAtMost(height) else crop.bottom,
    )
}

/** [crop], in source pixels, where it is drawn over a picture shown at [shown]. */
private fun CropRect.onScreen(shown: CropRect, scale: Float) = CropRect(
    shown.left + left * scale,
    shown.top + top * scale,
    shown.left + right * scale,
    shown.top + bottom * scale,
)

private fun canvasBitmap(width: Int, height: Int): Bitmap =
    Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

