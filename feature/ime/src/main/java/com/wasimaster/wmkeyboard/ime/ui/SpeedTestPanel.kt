package com.wasimaster.wmkeyboard.ime.ui

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.Send
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Bolt
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ErrorOutline
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PlayArrow
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Replay
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Save
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Share
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.TextFields
import com.wasimaster.wmkeyboard.core.netlog.OfflineBuild
import com.wasimaster.wmkeyboard.core.providers.ProviderTool
import com.wasimaster.wmkeyboard.core.tools.speedtest.SpeedCardLayout
import com.wasimaster.wmkeyboard.core.tools.speedtest.SpeedCardPalette
import com.wasimaster.wmkeyboard.core.tools.speedtest.SpeedCardRenderer
import com.wasimaster.wmkeyboard.core.tools.speedtest.SpeedCardSize
import com.wasimaster.wmkeyboard.core.tools.speedtest.SpeedCardStyle
import com.wasimaster.wmkeyboard.core.tools.speedtest.SpeedTestMath
import com.wasimaster.wmkeyboard.core.tools.speedtest.SpeedTestPhase
import com.wasimaster.wmkeyboard.core.tools.speedtest.SpeedUnit
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.speedtest.SpeedTestAction
import com.wasimaster.wmkeyboard.ime.speedtest.SpeedTestStage
import com.wasimaster.wmkeyboard.ime.speedtest.SpeedTestUi
import com.wasimaster.wmkeyboard.ime.ui.clock.PillButton
import com.wasimaster.wmkeyboard.ime.ui.kit.ActionBar
import com.wasimaster.wmkeyboard.ime.ui.kit.HeroRing
import com.wasimaster.wmkeyboard.ime.ui.kit.KitAction
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderGap
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderLead
import com.wasimaster.wmkeyboard.ime.ui.kit.panelTabHeight
import com.wasimaster.wmkeyboard.ime.ui.kit.pressScale

// ---- headers ----

// ---- idle: the dial is the button ----

// ---- the data saver's question ----

// ---- running: the ring fills ----

// ---- done: the ticket ----

/** A dot of space between the chip groups on the one row. */
@Composable
private fun ChipGap() {
    val kb = LocalKbTheme.current
    Box(Modifier.padding(horizontal = 2.dp).size(4.dp).clip(CircleShape).background(kb.divider))
}

/** A neighbouring look, as a tile of its own colours: its ground, and a ring in its accent. */
@Composable
private fun PeekCard(style: SpeedCardStyle, themePalette: SpeedCardPalette, modifier: Modifier = Modifier) {
    val kb = LocalKbTheme.current
    val palette = SpeedCardPalette.fixed(style) ?: themePalette
    val shape = kb.cardShape()
    val accent = Color(palette.accent)
    Box(
        modifier
            .graphicsLayer { alpha = PEEK_ALPHA }
            .clip(shape)
            .background(Color(palette.background))
            .chipBorder(kb, shape)
            .drawBehind {
                val r = size.minDimension * 0.11f
                drawCircle(accent, r, Offset(size.width / 2f, size.height / 2f), style = Stroke(r * 0.3f))
            },
    )
}

private fun styleLabel(style: SpeedCardStyle): Int = when (style) {
    SpeedCardStyle.THEME -> R.string.ime_speed_style_theme
    SpeedCardStyle.DARK -> R.string.ime_speed_style_dark
    SpeedCardStyle.LIGHT -> R.string.ime_speed_style_light
    SpeedCardStyle.GRADIENT -> R.string.ime_speed_style_gradient
    SpeedCardStyle.MONO -> R.string.ime_speed_style_mono
}

private fun sizeLabel(size: SpeedCardSize): Int = when (size) {
    SpeedCardSize.SQUARE -> R.string.ime_speed_size_square
    SpeedCardSize.PORTRAIT -> R.string.ime_speed_size_portrait
    SpeedCardSize.STORY -> R.string.ime_speed_size_story
    SpeedCardSize.WIDE -> R.string.ime_speed_size_wide
    SpeedCardSize.STICKER -> R.string.ime_speed_size_sticker
}

private fun layoutLabel(layout: SpeedCardLayout): Int = when (layout) {
    SpeedCardLayout.FULL -> R.string.ime_speed_layout_full
    SpeedCardLayout.GAUGE -> R.string.ime_speed_layout_gauge
    SpeedCardLayout.COMPACT -> R.string.ime_speed_layout_compact
    SpeedCardLayout.MINIMAL -> R.string.ime_speed_layout_minimal
}

// ---- error ----

/** How much of the ticket face's width the card may take; the neighbours peek beside it. */
private const val CARD_WIDTH_SHARE = 0.78f

/** The neighbours are a hint of more, not a second card: faint. */
private const val PEEK_ALPHA = 0.35f
private const val BREATH_MS = 1_600
