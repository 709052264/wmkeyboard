package com.wasimaster.wmkeyboard.ime.ui.gallery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.Send
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Edit
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PhotoCamera
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PlayArrow
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Star
import com.wasimaster.wmkeyboard.core.media.gallery.GalleryItem
import com.wasimaster.wmkeyboard.core.media.gallery.GalleryKind
import com.wasimaster.wmkeyboard.core.settings.GallerySettings
import com.wasimaster.wmkeyboard.core.settings.GalleryTapAction
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.gallery.GalleryAction
import com.wasimaster.wmkeyboard.ime.gallery.GallerySearchBy
import com.wasimaster.wmkeyboard.ime.gallery.GalleryUi
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
private fun GridCell(item: GalleryItem, order: Int, sent: Boolean, edited: Boolean, columns: Int) {
    val kb = LocalKbTheme.current
    val loader = rememberGalleryImageLoader()
    val picked = order > 0
    // One progress for the inset, the corners, the outline and the dim, so
    // they move together. Springy going in; going out it settles without
    // overshoot, since past 0 the inset turns negative.
    val sel = animateFloatAsState(
        targetValue = if (picked) 1f else 0f,
        animationSpec = when {
            kb.reduceMotion -> snap()
            picked -> spring(dampingRatio = 0.6f, stiffness = 600f)
            else -> spring(dampingRatio = 1f, stiffness = 900f)
        },
        label = "picked",
    )
    val density = LocalDensity.current
    val px = with(density) { (360.dp / columns.coerceAtLeast(1)).roundToPx() * 2 }
    val insetPx = with(density) { PICKED_INSET.toPx() }
    val cornerPx = with(density) { PICKED_CORNER.toPx() }
    val outlinePx = with(density) { 2.dp.toPx() }
    val accent = kb.accent
    val description = when (item.kind) {
        GalleryKind.VIDEO -> stringResource(R.string.ime_gallery_cell_video, durationText(item.durationMs))
        GalleryKind.GIF -> stringResource(R.string.ime_gallery_cell_gif)
        GalleryKind.IMAGE -> stringResource(R.string.ime_gallery_cell_photo)
    } + if (picked) ", " + stringResource(R.string.ime_gallery_cell_picked, order) else ""
    Box(
        Modifier
            .aspectRatio(1f)
            .background(kb.chip)
            .semantics { contentDescription = description },
    ) {
        AsyncImage(
            model = MediaThumb.of(item, px),
            contentDescription = null,
            imageLoader = loader,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                // Shrunk in the draw layer rather than padded: no layout pass a frame.
                .graphicsLayer {
                    val s = sel.value.coerceAtLeast(0f)
                    val k = 1f - 2f * insetPx * s / size.width.coerceAtLeast(1f)
                    scaleX = k
                    scaleY = k
                    shape = RoundedCornerShape(cornerPx * s / k.coerceAtLeast(0.5f))
                    clip = s > 0f
                }
                .drawWithContent {
                    drawContent()
                    val s = sel.value.coerceIn(0f, 1f)
                    if (s <= 0f) return@drawWithContent
                    val k = 1f - 2f * insetPx * s / size.width.coerceAtLeast(1f)
                    drawRect(Color.Black.copy(alpha = 0.12f * s))
                    // Divided by the layer's scale, so it lands 2 dp wide on screen.
                    val w = outlinePx / k.coerceAtLeast(0.5f)
                    drawRoundRect(
                        color = accent.copy(alpha = s),
                        topLeft = Offset(w / 2f, w / 2f),
                        size = Size(size.width - w, size.height - w),
                        cornerRadius = CornerRadius(cornerPx * s / k.coerceAtLeast(0.5f)),
                        style = Stroke(w),
                    )
                },
        )
        SelectRing(order, Modifier.align(Alignment.TopEnd).padding(5.dp), size = if (columns >= 5) 20.dp else 24.dp)
        if (item.kind == GalleryKind.VIDEO) {
            PhotoPill(durationText(item.durationMs), Modifier.align(Alignment.BottomStart).padding(5.dp), Icons.Outlined.PlayArrow)
        } else if (item.kind == GalleryKind.GIF) {
            PhotoPill(stringResource(R.string.ime_gallery_badge_gif), Modifier.align(Alignment.BottomStart).padding(5.dp))
        }
        if (item.favorite) CornerMark(Icons.Outlined.Star, Alignment.BottomEnd)
        if (edited) {
            CornerMark(Icons.Outlined.Edit, Alignment.TopStart)
        } else if (sent) {
            CornerMark(Icons.AutoMirrored.Outlined.Send, Alignment.TopStart)
        }
    }
}

/** How far a picked cell's picture draws in from its edges, and how round it gets. */
private val PICKED_INSET = 6.dp
private val PICKED_CORNER = 10.dp

/** The band at either edge where a sweep scrolls, and how fast. */
private val EDGE = 56.dp
private const val EDGE_SPEED = 0.35f

