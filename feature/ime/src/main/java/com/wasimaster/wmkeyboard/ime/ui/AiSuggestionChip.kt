package com.wasimaster.wmkeyboard.ime.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AutoAwesome
import com.wasimaster.wmkeyboard.core.tools.NoteLines
import com.wasimaster.wmkeyboard.core.tools.SumAnswers
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.R

/** The AI continuation chip's two doors (#944), carried on [ToolHoldCallbacks]. */
data class AiSuggestCallbacks(
    /** The face tapped: the continuation goes into the field. */
    val onTap: () -> Unit = {},
    /** The face held: the chip goes, and stays gone in this field. */
    val onHold: () -> Unit = {},
    /** A swipe along the face, or along the faded text in the field: the next word only. */
    val onWord: () -> Unit = {},
    /** The AI panel's model name pressed: ask the provider what it offers. */
    val onLoadModels: () -> Unit = {},
    /** One of those picked: the provider in use answers with it from now on. */
    val onPickModelName: (String) -> Unit = {},
    /** The AI panel's Translate language picked: saved, and a shown translation redone in it. */
    val onPickTranslateTo: (String) -> Unit = {},
    /**
     * The smart chip held: a date chip steps to the user's next format
     * (#1089), and any other chip goes for the text it answered (#1715).
     * Here rather than in a bundle of its own so the keyboard's root provides
     * nothing new.
     */
    val onSmartHold: () -> Unit = {},
    /** The part of a sum's chip that types its other answer (`SmartHit.other`). */
    val onSmartOther: () -> Unit = {},
    /** One of a sum's two chips (#1651): the sum it was drawn for, and whether it adds the answer after that sum or replaces it. */
    val onSumChip: (SumAnswers, Boolean) -> Unit = { _, _ -> },
    /** A line pressed in the list a note-line chip's button opens (#1099): the chip's own line, and which one was pressed. */
    val onSmartLine: (NoteLines.Spot, Int) -> Unit = { _, _ -> },
)

