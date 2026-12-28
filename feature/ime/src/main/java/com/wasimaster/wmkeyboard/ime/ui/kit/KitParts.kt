package com.wasimaster.wmkeyboard.ime.ui.kit

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.ime.ui.IconHint
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.LocalKeyPressFeedback
import com.wasimaster.wmkeyboard.ime.ui.cardShape
import com.wasimaster.wmkeyboard.ime.ui.chipBorder
import com.wasimaster.wmkeyboard.ime.ui.chipShape
import com.wasimaster.wmkeyboard.ime.ui.focusRing
import com.wasimaster.wmkeyboard.ime.ui.frostGlass
import com.wasimaster.wmkeyboard.ime.ui.maxContrastOn
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/*
 * The pieces the revamped tool panels are built from: the hero ring, a stat
 * tile, the action bar along the bottom, pager dots, a segmented pill, a
 * progress rail. Everything reads the keyboard theme (its chip and card
 * shapes, its glass, its outline) and nothing holds state of its own beyond
 * an animation, so a theme reaches all of them at once.
 */

/**
 * A small closed ring filled to [fraction], for a card's footer: a
 * checklist's progress, a download's. The track is the theme's divider, the
 * fill [colour], both read at draw time; a change in [fraction] redraws the
 * ring and nothing around it.
 */
@Composable
internal fun MiniRing(fraction: Float, colour: Color, modifier: Modifier = Modifier, size: Dp = 14.dp, stroke: Dp = 3.dp) {
    val track = LocalKbTheme.current.divider
    Canvas(modifier.size(size)) {
        val w = stroke.toPx()
        val r = (this.size.minDimension - w) / 2f
        val topLeft = Offset(this.size.width / 2f - r, this.size.height / 2f - r)
        val arc = Size(r * 2, r * 2)
        drawCircle(track, r, style = Stroke(w))
        val f = fraction.coerceIn(0f, 1f)
        if (f > 0f) drawArc(colour, -90f, 360f * f, false, topLeft, arc, style = Stroke(w, cap = StrokeCap.Round))
    }
}

/** A stat in a soft tile: a small caps label, the number large in tabular digits, its unit under. */
@Composable
internal fun StatTile(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    /** Its place in a row that pops in together; see [popIn]. */
    index: Int = 0,
    animate: Boolean = false,
    popKey: Any? = Unit,
) {
    val kb = LocalKbTheme.current
    val shape = kb.cardShape()
    Column(
        modifier
            .popIn(index, animate, popKey)
            .clip(shape)
            .frostGlass(kb, shape, FrostSurface.CARDS)
            .background(kb.chip.copy(alpha = kb.chip.alpha * 0.75f))
            .chipBorder(kb, shape)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label.uppercase(), color = kb.secondaryText, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, maxLines = 1)
        Text(
            value,
            color = kb.suggestionText,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
        )
        Text(unit, color = kb.secondaryText.copy(alpha = 0.8f), fontSize = 9.sp, maxLines = 1)
    }
}

/**
 * An icon button whose fill and focus ring are exactly as big as it is,
 * naming itself on a hold.
 *
 * Use this rather than Material's `IconButton` wherever the button has a fill,
 * a clip, a border or a [focusRing]. `IconButton` adds its 48 dp minimum size
 * after the caller's modifier, so anything drawn there after `size(36.dp)` is
 * drawn 48 dp big over a 36 dp slot: the tick of Write a clip was a rounded
 * square across its neighbours (#1635). This one adds nothing, and a finger
 * still has the 48 dp every Compose button gets where nothing else is under it.
 */
@Composable
internal fun KitIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    tint: Color = LocalKbTheme.current.toolbarIcon,
    fill: Color = Color.Transparent,
    shape: Shape = CircleShape,
    enabled: Boolean = true,
    /** The hardware focus ring is on this one; see [focusRing]. */
    focused: Boolean = false,
) {
    IconHint(label) {
        Box(
            modifier
                .size(size)
                .clip(shape)
                .background(fill)
                .focusRing(focused, shape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(iconSize))
        }
    }
}

/** One control on an [ActionBar]: the first with [primary] is the accent pill, the rest are round icons. */
internal class KitAction(
    val label: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
    val primary: Boolean = false,
    /** The hardware focus ring is on this one; see [focusRing]. */
    val focused: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * The bar along the bottom of a panel: the one thing to do as an accent
 * pill that takes the width, the other ways as round icon buttons beside
 * it, each naming itself on a hold.
 */
@Composable
internal fun ActionBar(actions: List<KitAction>, modifier: Modifier = Modifier, height: Dp = 40.dp) {
    val kb = LocalKbTheme.current
    val feedback = LocalKeyPressFeedback.current
    val animate = kb.motion.any
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        actions.forEach { action ->
            val source = remember { MutableInteractionSource() }
            val alpha = if (action.enabled) 1f else 0.4f
            if (action.primary) {
                val shape = kb.chipShape()
                Row(
                    Modifier
                        .weight(1f)
                        .height(height)
                        .pressScale(source, animate)
                        .focusRing(action.focused, shape)
                        .clip(shape)
                        .background(kb.accent.copy(alpha = kb.accent.alpha * alpha))
                        .clickable(enabled = action.enabled, interactionSource = source, indication = null) {
                            feedback()
                            action.onClick()
                        }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    val fg = maxContrastOn(kb.accent)
                    if (action.icon != null) {
                        Icon(action.icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(action.label, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                val shape = kb.chipShape()
                IconHint(action.label) {
                    Box(
                        Modifier
                            .size(height)
                            .pressScale(source, animate)
                            .focusRing(action.focused, shape)
                            .clip(shape)
                            .frostGlass(kb, shape, FrostSurface.CHIPS)
                            .background(kb.chip.copy(alpha = kb.chip.alpha * alpha))
                            .chipBorder(kb, shape)
                            .clickable(enabled = action.enabled, interactionSource = source, indication = null) {
                                feedback()
                                action.onClick()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (action.icon != null) {
                            Icon(action.icon, contentDescription = action.label, tint = kb.chipText.copy(alpha = kb.chipText.alpha * alpha), modifier = Modifier.size(18.dp))
                        } else {
                            Text(action.label.take(1), color = kb.chipText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private val DOT = 6.dp
private const val SEGMENT_MS = 200
