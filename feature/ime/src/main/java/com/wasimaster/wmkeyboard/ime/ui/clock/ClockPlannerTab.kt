package com.wasimaster.wmkeyboard.ime.ui.clock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.clock.ClockFormats
import com.wasimaster.wmkeyboard.core.clock.ClockTab
import com.wasimaster.wmkeyboard.core.clock.DayPart
import com.wasimaster.wmkeyboard.core.clock.IcuZoneNames
import com.wasimaster.wmkeyboard.core.clock.MeetingPlanner
import com.wasimaster.wmkeyboard.core.clock.PlannerDay
import com.wasimaster.wmkeyboard.core.clock.ZoneCatalog
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowLeft
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowRight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AutoAwesome
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentPaste
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Group
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.clock.ClockAction
import com.wasimaster.wmkeyboard.ime.clock.ClockText
import com.wasimaster.wmkeyboard.ime.clock.ClockUi
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.kit.ActionBar
import com.wasimaster.wmkeyboard.ime.ui.kit.KitAction
import com.wasimaster.wmkeyboard.ime.ui.kit.StatTile
import java.util.TimeZone

/** Half-hour cells; a drag or a tap moves the cursor, with a tick at each cell. */
@Composable
private fun Strip(
    parts: List<DayPart>,
    overlap: Set<Int>,
    cursor: Int,
    onSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val kb = LocalKbTheme.current
    val haptic = LocalHapticFeedback.current
    val report by rememberUpdatedState(onSlot)
    val last = remember { intArrayOf(-1) }
    fun move(x: Float, width: Int) {
        val s = (x / width * PlannerDay.SLOTS).toInt().coerceIn(0, PlannerDay.SLOTS - 1)
        if (s != last[0]) {
            last[0] = s
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            report(s)
        }
    }
    val description = stringResource(R.string.ime_clock_planner_strip_desc)
    Canvas(
        modifier
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectTapGestures { move(it.x, size.width) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(onDragStart = { move(it.x, size.width) }) { change, _ ->
                    move(change.position.x, size.width)
                }
            },
    ) {
        val cell = size.width / PlannerDay.SLOTS
        val gap = 0.6.dp.toPx()
        parts.forEachIndexed { i, part ->
            val color = when (part) {
                DayPart.WORK -> kb.accent.copy(alpha = if (i in overlap) 0.95f else 0.5f)
                DayPart.AWAKE -> kb.accent.copy(alpha = 0.18f)
                DayPart.NIGHT -> kb.secondaryText.copy(alpha = 0.10f)
            }
            drawRoundRect(
                color,
                topLeft = Offset(i * cell + gap / 2, 0f),
                size = Size(cell - gap, size.height),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
        }
        val x = cursor * cell + cell / 2
        drawLine(kb.suggestionText, Offset(x, -3.dp.toPx()), Offset(x, size.height + 3.dp.toPx()), strokeWidth = 2.dp.toPx())
    }
}

private const val DAY_MS = 86_400_000L

private val ROW_HEIGHT = 32.dp
