package com.wasimaster.wmkeyboard.ime.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Popup
import com.wasimaster.wmkeyboard.core.layout.language
import com.wasimaster.wmkeyboard.core.layout.resolveLayout
import com.wasimaster.wmkeyboard.core.script.LanguageDef
import com.wasimaster.wmkeyboard.core.script.LanguageRegistry
import com.wasimaster.wmkeyboard.core.script.ScriptRegistry
import com.wasimaster.wmkeyboard.core.script.TextDirection
import com.wasimaster.wmkeyboard.core.settings.TypingTestSettings
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.tools.TypingWordPools
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.wasimaster.wmkeyboard.core.tools.CharState
import com.wasimaster.wmkeyboard.core.tools.TypingAchievements
import com.wasimaster.wmkeyboard.core.tools.TypingBests
import com.wasimaster.wmkeyboard.core.tools.TypingHistory
import com.wasimaster.wmkeyboard.core.tools.TypingResult
import com.wasimaster.wmkeyboard.core.tools.TypingTestMode
import com.wasimaster.wmkeyboard.core.tools.compareWord
import com.wasimaster.wmkeyboard.core.tools.typingConfigKey
import com.wasimaster.wmkeyboard.core.tools.typingConfigLabel
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.safeString
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.TypingTestAction
import com.wasimaster.wmkeyboard.ime.TypingTestUi
import kotlin.math.roundToInt
import com.wasimaster.wmkeyboard.core.ui.ScrollRail
import com.wasimaster.wmkeyboard.core.ui.rememberScrollRailState

// ---- the run ----

/**
 * Mistake red. Matches the grammar panel's "correctness" colour rather
 * than inventing a second wrong-looking red, and lightens on dark themes
 * so it stays legible against a dark board.
 */
private fun errorColor(kb: KbTheme): Color =
    if (kb.dark) Color(0xFFEF7070) else Color(0xFFD64545)

// ---- results ----

/**
 * [content] for a number that runs up from zero to [target] when it first
 * shows (and again if it changes), over [COUNT_UP_MS]. Its own scope, so the
 * per-frame value recomposes the number and nothing around it.
 */
@Composable
private fun CountUp(target: Int, animate: Boolean, content: @Composable (Int) -> Unit) {
    val shown = remember(target) { Animatable(if (animate) 0f else target.toFloat()) }
    LaunchedEffect(target) {
        shown.animateTo(target.toFloat(), tween(COUNT_UP_MS, easing = FastOutSlowInEasing))
    }
    content(shown.value.roundToInt())
}

private const val COUNT_UP_MS = 650

@Composable
private fun StatTile(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    suffix: String = "",
    countUp: Boolean = false,
) {
    val kb = LocalKbTheme.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .frostGlass(kb, RoundedCornerShape(10.dp), FrostSurface.CHIPS)
            .background(kb.chip)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        CountUp(value, animate = countUp) { shown ->
            Text("$shown$suffix", color = kb.keyText, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
        Text(label, color = kb.secondaryText, fontSize = 9.sp)
    }
}

/** Recent scores as bars, newest on the right, tallest = fastest. */
@Composable
private fun HistoryBars(history: List<Double>, modifier: Modifier = Modifier) {
    val kb = LocalKbTheme.current
    val peak = history.max().coerceAtLeast(1.0)
    Canvas(modifier = modifier) {
        val gap = 2f
        val barWidth = ((size.width - gap * (history.size - 1)) / history.size).coerceAtLeast(1f)
        history.forEachIndexed { index, value ->
            val height = (size.height * (value / peak)).toFloat().coerceAtLeast(1f)
            // The latest run is the one being read about; the rest are context.
            val color = if (index == history.lastIndex) kb.accent else kb.accent.copy(alpha = 0.3f)
            drawRect(
                color = color,
                topLeft = Offset(index * (barWidth + gap), size.height - height),
                size = androidx.compose.ui.geometry.Size(barWidth, height),
            )
        }
    }
}

// ---- shared controls ----

/**
 * The best score for the settings currently selected — shown in the panel
 * header so there is a target in view before the run starts. Takes a
 * [context] because the label it returns is a string resource, and the
 * prompt's [languageId] because records are kept per language.
 */
internal fun typingHeaderBest(
    context: Context,
    options: TypingTestSettings,
    languageId: String,
): String? {
    val key = typingConfigKey(options.mode, options.duration, options.wordCount, languageId)
    val best = TypingBests.decode(options.bests)[key] ?: return null
    return context.safeString(R.string.ime_typing_best_info, best.roundToInt())
}
