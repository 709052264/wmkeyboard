package com.wasimaster.wmkeyboard.ime.ui

import androidx.compose.animation.core.Animatable
import com.wasimaster.wmkeyboard.core.settings.deeplLive
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ArrowDropDown
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AutoAwesome
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentCopy
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Check
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Done
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.EditNote
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ExpandLess
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ExpandMore
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FilterList
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.wasimaster.wmkeyboard.core.grammar.GrammarFix
import com.wasimaster.wmkeyboard.core.grammar.GrammarLint
import com.wasimaster.wmkeyboard.core.settings.GrammarCategory
import com.wasimaster.wmkeyboard.core.settings.GrammarDialect
import com.wasimaster.wmkeyboard.core.settings.GrammarLintKind
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.ime.AiChatAction
import com.wasimaster.wmkeyboard.ime.DeepLWriteUi
import com.wasimaster.wmkeyboard.ime.aichat.AskAiContext
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.visibleGrammarLints
import kotlinx.coroutines.delay

/**
 * The colour dot each [GrammarCategory] wears on a card and in the filter.
 * The buckets themselves live in `:core:settings` beside [GrammarLintKind],
 * because the filter in settings sorts by them too; only the paint is here.
 */
private data class CategoryColors(val light: Color, val dark: Color)

private val CATEGORY_COLORS = mapOf(
    GrammarCategory.CORRECTNESS to CategoryColors(Color(0xFFD64545), Color(0xFFEF7070)),
    GrammarCategory.CLARITY to CategoryColors(Color(0xFF2D7FD6), Color(0xFF6AAFF5)),
    GrammarCategory.ENGAGEMENT to CategoryColors(Color(0xFF15845D), Color(0xFF43C593)),
    GrammarCategory.DELIVERY to CategoryColors(Color(0xFF8A56C9), Color(0xFFB68AF0)),
)

private fun GrammarCategory.color(isDark: Boolean): Color {
    val colors = CATEGORY_COLORS.getValue(this)
    return if (isDark) colors.dark else colors.light
}

/**
 * The bucket a lint's kind falls into. A kind the app does not know — a newer
 * engine's — is painted as [GrammarCategory.ENGAGEMENT] rather than dropped,
 * the same way the filter shows it rather than hiding it.
 */
private fun categoryFor(kind: String): GrammarCategory =
    GrammarLintKind.forKind(kind)?.category ?: GrammarCategory.ENGAGEMENT

/** "WordChoice" -> "Word choice"; the fallback for a kind with no label of its own. */
private fun prettifyKind(kind: String): String {
    if (kind.isBlank()) return ""
    return kind.replace(Regex("(?<=[a-z])(?=[A-Z])"), " ")
        .lowercase()
        .replaceFirstChar { it.uppercase() }
}

/** The name on the card header for a lint's kind, translated where we know it. */
@Composable
private fun kindLabel(kind: String): String {
    val known = GrammarLintKind.forKind(kind)
    return if (known != null) stringResource(known.labelRes) else prettifyKind(kind)
}

/**
 * The grammar panel's service callbacks, bundled into one [KeyboardScreen]
 * parameter for the reason [TranslateCallbacks] is: its caller sits against
 * the JVM's 64K method-size ceiling. This bundle replaced eight parameters.
 */
data class GrammarCallbacks(
    val onFix: (GrammarLint, GrammarFix) -> Unit = { _, _ -> },
    val onFixAll: () -> Unit = {},
    val onDismiss: (GrammarLint) -> Unit = {},
    val onDialect: (GrammarDialect) -> Unit = {},
    val onFocus: (GrammarLint) -> Unit = {},
    val onKindShown: (GrammarLintKind, Boolean) -> Unit = { _, _ -> },
    val onCategoryShown: (GrammarCategory, Boolean) -> Unit = { _, _ -> },
    val onShowAllKinds: () -> Unit = {},
    /** The DeepL Write chip: rewrite the field with DeepL (#331). */
    val onRephrase: () -> Unit = {},
    /** Replace on the DeepL Write card. */
    val onRephraseApply: () -> Unit = {},
    /** The X on the DeepL Write card. */
    val onRephraseDismiss: () -> Unit = {},
)

