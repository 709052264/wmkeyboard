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
import com.wasimaster.wmkeyboard.core.stickers.ColorKey
import com.wasimaster.wmkeyboard.core.stickers.OutlineSpec
import com.wasimaster.wmkeyboard.core.stickers.ProcessedSticker
import com.wasimaster.wmkeyboard.core.stickers.StickerAddResult
import com.wasimaster.wmkeyboard.core.stickers.StickerCrop
import com.wasimaster.wmkeyboard.core.stickers.StickerEditState
import com.wasimaster.wmkeyboard.core.stickers.StickerImage
import com.wasimaster.wmkeyboard.core.stickers.StickerOutline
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

/** What the editor is doing to the picture right now. */
private enum class EditorMode { CROP, ERASE, RESTORE, COLOR, BORDER }

/** How long the picture before a cut-out or an undo takes to fade off the canvas. */
private const val DissolveMs = 220

/**
 * The picture as it was a moment ago, fading off the top of the canvas.
 *
 * The editor's bitmaps are changed in place, so once a cut-out or an undo has
 * run there is no "before" left to fade from. The screen takes a copy just
 * ahead of the change and hands it here; the canvas draws it over the new
 * picture at [fade] until it has gone. What the change took away melts out of
 * the picture rather than vanishing from one frame to the next, which is the
 * difference between seeing the background go and wondering whether it did.
 *
 * Read in the canvas's draw pass only, so the fade is a redraw a frame.
 */
@Stable
private class CanvasDissolve {
    var from by mutableStateOf<ImageBitmap?>(null)
        private set
    val fade = Animatable(0f)

    suspend fun play(before: ImageBitmap) {
        from = before
        try {
            fade.snapTo(1f)
            fade.animateTo(0f, tween(DissolveMs, easing = FastOutSlowInEasing))
        } finally {
            // A second change interrupting this one has already put its own
            // picture up; only the dissolve still showing its picture clears it.
            if (from === before) from = null
        }
    }
}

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

/** This frame, in pixels of a [width] by [height] picture, as the fractions of it the crop maths is in. */
private fun CropRect.asWindow(width: Int, height: Int) =
    CropWindow(left / width, top / height, right / width, bottom / height)

/** [crop], in source pixels, where it is drawn over a picture shown at [shown]. */
private fun CropRect.onScreen(shown: CropRect, scale: Float) = CropRect(
    shown.left + left * scale,
    shown.top + top * scale,
    shown.left + right * scale,
    shown.top + bottom * scale,
)

/**
 * The cut-out picture over a checkerboard, with the brush on top.
 *
 * Strokes are consumed on the Initial pass, the way the handwriting panel
 * does it: the screen scrolls, and a brush that let the drag through would
 * scroll the page instead of erasing anything.
 */
@Composable
private fun EditorCanvas(
    state: EditorState,
    mode: EditorMode,
    brushPx: Float,
    showBrush: Boolean,
    dissolve: CanvasDissolve,
    /** A tap on the Color tab: the colour under the finger, to take away. */
    onPickColor: (Int) -> Unit,
) {
    val erasing = mode == EditorMode.ERASE
    val painting = mode == EditorMode.ERASE || mode == EditorMode.RESTORE

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .then(
                if (mode != EditorMode.COLOR) {
                    Modifier
                } else {
                    // A tap and not a drag, so the page still scrolls under
                    // a finger that lands on the picture.
                    Modifier.pointerInput(mode) {
                        detectTapGestures { at ->
                            val shown = fitInto(size, state.base.width, state.base.height)
                            if (shown.width <= 0f || !shown.contains(at)) return@detectTapGestures
                            val scale = state.base.width / shown.width
                            state.colorAt((at - shown.topLeft) * scale)?.let(onPickColor)
                        }
                    }
                },
            )
            .then(
                if (!painting) Modifier else Modifier.pointerInput(mode, brushPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial,
                        )
                        down.consume()
                        val shown = fitInto(size, state.base.width, state.base.height)
                        if (shown.width <= 0f) return@awaitEachGesture
                        val scale = state.base.width / shown.width
                        fun toCanvas(position: Offset) = (position - shown.topLeft) * scale
                        state.pushUndo()
                        var last = toCanvas(down.position)
                        state.paint(last, last, brushPx, erasing)
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val next = toCanvas(change.position)
                            state.paint(last, next, brushPx, erasing)
                            last = next
                            change.consume()
                        }
                    }
                },
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            // Read the counter so a mutation of the bitmaps in place still
            // redraws; Compose cannot see inside them.
            @Suppress("UNUSED_EXPRESSION")
            state.version
            val shown = fitInto(
                IntSize(size.width.roundToInt(), size.height.roundToInt()),
                state.base.width,
                state.base.height,
            )
            if (shown.width <= 0f) return@Canvas
            // Transparency has to look like transparency, or an erased
            // background reads as a white one. Only under the picture, so
            // where the sticker ends is plain to see.
            val cell = size.width / 16f
            var row = 0
            while (shown.top + row * cell < shown.bottom) {
                var column = 0
                while (shown.left + column * cell < shown.right) {
                    val x = shown.left + column * cell
                    val y = shown.top + row * cell
                    drawRect(
                        color = if ((row + column) % 2 == 0) Color(0xFFE0E0E0) else Color(0xFFF5F5F5),
                        topLeft = Offset(x, y),
                        size = Size(min(cell, shown.right - x), min(cell, shown.bottom - y)),
                    )
                    column++
                }
                row++
            }
            val offset = IntOffset(shown.left.roundToInt(), shown.top.roundToInt())
            val target = IntSize(shown.width.roundToInt(), shown.height.roundToInt())
            state.outline?.let {
                drawImage(it.asImageBitmap(), dstOffset = offset, dstSize = target)
            }
            drawImage(state.subject.asImageBitmap(), dstOffset = offset, dstSize = target)
            // The picture before a cut-out or an undo, fading off the new one.
            dissolve.from?.let { before ->
                drawImage(before, dstOffset = offset, dstSize = target, alpha = dissolve.fade.value)
            }
            if (!showBrush) return@Canvas
            // Two rings, dark under light: the brush has to read on a white
            // subject, on a black one and on the checkerboard behind both.
            val radius = brushPx * state.unit / 2f * (shown.width / state.base.width)
            drawCircle(
                color = Color.Black.copy(alpha = 0.5f),
                radius = radius,
                center = shown.center,
                style = Stroke(width = 3f),
            )
            drawCircle(
                color = Color.White,
                radius = radius,
                center = shown.center,
                style = Stroke(width = 1.5f),
            )
        }
    }
}

/** A tap on a pixel more see-through than this picks nothing: there is no colour there to take. */
private const val CLEAR_PICK_ALPHA = 16

private fun canvasBitmap(width: Int, height: Int): Bitmap =
    Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

/**
 * The editor's pixels: the decoded source, the part of it the crop keeps, the
 * mask over that and the border under it.
 *
 * The bitmaps are mutated in place, so Compose cannot diff them; [version] is
 * the signal instead, read inside every draw and bumped by every change.
 */
private class EditorState(
    source: Bitmap,
    restored: StickerEditState? = null,
    restoredMask: Bitmap? = null,
) {

    /** The picture the crop is taken from: the decoded one, or what Upscale made of the crop. */
    var source by mutableStateOf(source)
        private set

    /** Whether [source] is an upscale, which the save keeps as the sticker's original. */
    var upscaled = false
        private set

    /** The part of [source] to keep, in its pixels. The crop step moves it. */
    var crop by mutableStateOf(CropRect(0f, 0f, source.width.toFloat(), source.height.toFloat()))

    /**
     * The shape [crop] is held to (#1657). Free each time the editor opens and
     * not kept with the edit, so a kept crop comes back exactly as it was, and
     * lives and dies with [crop]: a shape without its frame would be wrong.
     */
    var shape by mutableStateOf(CropAspect.FREE)
        private set

    /** The cropped picture, pixel for pixel out of [source]. */
    var base: Bitmap
        private set

    /** Opaque white keeps a pixel; cleared pixels are erased. */
    private var mask: Bitmap

    /** [base] with [mask] applied — what the user is looking at. */
    var subject: Bitmap
        private set

    /** The border layer, drawn behind [subject]; null when there is none. */
    var outline: Bitmap? = null
        private set

    var version by mutableIntStateOf(0)
        private set

    /** In pixels of the 512 canvas, as the slider shows it; see [unit]. */
    var border by mutableStateOf(OutlineSpec())
        private set

    var undoDepth by mutableIntStateOf(0)
        private set

    /** Whether anything has been erased yet; a re-crop would throw it away. */
    var masked = false
        private set

    /** The rectangle [applyCrop] last kept, in source pixels. */
    private var croppedFrom: Rect = Rect(0, 0, source.width, source.height)

    private val undo = ArrayDeque<Bitmap>()

    /** The mask as it was when the Color tab started keying; null when it is not keying. */
    private var keyBase: Bitmap? = null

    /** [base]'s pixels, read once per crop for the key; see [pixels]. */
    private var pixelCache: IntArray? = null

    /** [base]'s border colour, or null when it has none; see [edgeColor]. */
    private var edgeCache: Int? = null
    private var edgeKnown = false

    private val erasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }

    private val restorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = AndroidColor.WHITE
    }

    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }

    /**
     * Canvas pixels to one pixel of the 512 canvas. The brush and the border
     * are sized on that canvas, as they were when every sticker was 512
     * square, so a slider value and a kept edit mean the same on a sticker of
     * any size.
     */
    val unit: Float
        get() = maxOf(base.width, base.height) / StickerImage.TARGET_SIZE.toFloat()

    init {
        restored?.let { edit ->
            border = edit.border
            val left = (edit.cropLeft * source.width).coerceIn(0f, source.width - 1f)
            val top = (edit.cropTop * source.height).coerceIn(0f, source.height - 1f)
            crop = CropRect(
                left,
                top,
                ((edit.cropLeft + edit.cropWidth) * source.width).coerceIn(left + 1f, source.width.toFloat()),
                ((edit.cropTop + edit.cropHeight) * source.height).coerceIn(top + 1f, source.height.toFloat()),
            )
        }
        val first = cropRect()
        base = canvasBitmap(first.width(), first.height())
        mask = canvasBitmap(first.width(), first.height())
        subject = canvasBitmap(first.width(), first.height())
        resetMask()
        restoredMask?.let {
            // Cleared first, and not drawn over the white [resetMask] just
            // laid down: a kept mask says what to erase with holes in it, and
            // holes drawn SRC_OVER onto opaque white are no holes at all. That
            // is the whole of a restored cut-out coming back uncut.
            val canvas = AndroidCanvas(mask)
            canvas.drawColor(AndroidColor.TRANSPARENT, PorterDuff.Mode.CLEAR)
            // A mask kept before stickers took their own shape is the crop
            // letterboxed into a 512 square; the crop sits in the middle of
            // it. A mask kept since is the crop's own shape, and this is all
            // of it.
            val within = fitInto(IntSize(it.width, it.height), mask.width, mask.height)
            val from = Rect(
                within.left.roundToInt(),
                within.top.roundToInt(),
                within.right.roundToInt(),
                within.bottom.roundToInt(),
            )
            canvas.drawBitmap(it, from, Rect(0, 0, mask.width, mask.height), null)
            masked = true
        }
        applyCrop()
    }

    /** [crop] in whole source pixels, never empty; exactly its shape when it is held to one. */
    private fun cropRect(): Rect {
        if (shape != CropAspect.FREE) {
            val kept = StickerCrop.pixels(crop.asWindow(source.width, source.height), shape, source.width, source.height)
            return Rect(kept.left, kept.top, kept.left + kept.width, kept.top + kept.height)
        }
        val left = crop.left.roundToInt().coerceIn(0, source.width - 1)
        val top = crop.top.roundToInt().coerceIn(0, source.height - 1)
        return Rect(
            left,
            top,
            crop.right.roundToInt().coerceIn(left + 1, source.width),
            crop.bottom.roundToInt().coerceIn(top + 1, source.height),
        )
    }

    /** Bakes [crop] into [base], which takes the crop's own size. */
    fun applyCrop() {
        val src = cropRect()
        // A new size only ever comes out of the crop step, and the crop step
        // is only reached with nothing erased (or after agreeing to lose it),
        // so the mask has nothing in it to keep.
        if (src.width() != base.width || src.height() != base.height) {
            base.recycle()
            mask.recycle()
            subject.recycle()
            base = canvasBitmap(src.width(), src.height())
            mask = canvasBitmap(src.width(), src.height())
            subject = canvasBitmap(src.width(), src.height())
            resetMask()
        }
        croppedFrom = src
        forgetPixels()
        val canvas = AndroidCanvas(base)
        canvas.drawColor(AndroidColor.TRANSPARENT, PorterDuff.Mode.CLEAR)
        canvas.drawBitmap(source, src, Rect(0, 0, base.width, base.height), null)
        recompose()
    }

    /** Clears every erased pixel and the undo history with it. */
    fun resetMask() {
        endKey()
        AndroidCanvas(mask).drawColor(AndroidColor.WHITE, PorterDuff.Mode.SRC)
        masked = false
        undo.forEach { it.recycle() }
        undo.clear()
        undoDepth = 0
        recompose()
    }

    /** One undo step per stroke, and one before a cutout. */
    fun pushUndo() {
        undo.addLast(mask.extractAlpha())
        if (undo.size > UNDO_DEPTH) undo.removeFirst().recycle()
        undoDepth = undo.size
    }

    fun undo() {
        val previous = undo.removeLastOrNull() ?: return
        // An undo on the Color tab takes the key back off; the next change
        // of a control starts a new one from the mask as it is now.
        endKey()
        undoDepth = undo.size
        val canvas = AndroidCanvas(mask)
        canvas.drawColor(AndroidColor.TRANSPARENT, PorterDuff.Mode.CLEAR)
        canvas.drawBitmap(previous, 0f, 0f, Paint().apply { color = AndroidColor.WHITE })
        previous.recycle()
        masked = undo.isNotEmpty() || masked
        recompose()
    }

    /** Draws one segment of a stroke into the mask; [brushPx] is on the 512 canvas. */
    fun paint(from: Offset, to: Offset, brushPx: Float, erase: Boolean) {
        val paint = if (erase) erasePaint else restorePaint
        paint.strokeWidth = brushPx * unit
        AndroidCanvas(mask).drawLine(from.x, from.y, to.x, to.y, paint)
        if (erase) masked = true
        recompose()
    }

    /** Every pixel of [base], row by row. Read on the main thread, worked on off it. */
    fun pixels(): IntArray = pixelCache ?: ColorKey.pixelsOf(base).also { pixelCache = it }

    /** The colour most of [base]'s border is, or null when it is already see-through. */
    fun edgeColor(): Int? {
        if (!edgeKnown) {
            edgeCache = ColorKey.edgeColor(pixels(), base.width, base.height)
            edgeKnown = true
        }
        return edgeCache
    }

    /** The opaque colour of [base] at [at], in its pixels, or null off the picture or where it is clear. */
    fun colorAt(at: Offset): Int? {
        val x = at.x.toInt()
        val y = at.y.toInt()
        if (x !in 0 until base.width || y !in 0 until base.height) return null
        val pixel = pixels()[y * base.width + x]
        if ((pixel ushr 24) < CLEAR_PICK_ALPHA) return null
        return pixel or OPAQUE
    }

    private fun forgetPixels() {
        pixelCache = null
        edgeCache = null
        edgeKnown = false
    }

    /** Makes the key so far part of the mask, ending the run [applyKey] began. */
    fun endKey() {
        keyBase?.recycle()
        keyBase = null
    }

    /** [border] in this canvas's pixels. */
    private fun scaledBorder(): OutlineSpec = border.copy(widthPx = border.widthPx * unit)

    /** The flattened sticker: border under subject, on transparency. */
    fun render(): Bitmap = StickerOutline.render(subject, scaledBorder())

    /**
     * What the canvas is showing right now, border and all, as a picture of
     * its own: the "before" a dissolve fades from. Left to the collector
     * rather than recycled, because the frame that last drew it may still be
     * on its way to the screen when the dissolve lets go of it.
     */
    fun snapshot(): Bitmap {
        val out = canvasBitmap(subject.width, subject.height)
        val canvas = AndroidCanvas(out)
        outline?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        canvas.drawBitmap(subject, 0f, 0f, null)
        return out
    }

    fun recycle() {
        endKey()
        base.recycle()
        mask.recycle()
        subject.recycle()
        outline?.recycle()
        undo.forEach { it.recycle() }
        undo.clear()
    }

    /** Rebuilds what is drawn: the masked subject, then its border. */
    private fun recompose() {
        val canvas = AndroidCanvas(subject)
        canvas.drawColor(AndroidColor.TRANSPARENT, PorterDuff.Mode.CLEAR)
        canvas.drawBitmap(base, 0f, 0f, null)
        canvas.drawBitmap(mask, 0f, 0f, maskPaint)
        outline?.recycle()
        outline = StickerOutline.renderLayer(subject, scaledBorder())
        version++
    }
}
