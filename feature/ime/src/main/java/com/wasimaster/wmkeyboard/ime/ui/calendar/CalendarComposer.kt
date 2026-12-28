package com.wasimaster.wmkeyboard.ime.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowLeft
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowRight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.CalendarMonth
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Check
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.CheckCircle
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.DoNotDisturbOn
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.EditNote
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.EventRepeat
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Group
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.LocationOn
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Notes
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Notifications
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.OpenInNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Public
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Schedule
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.tools.calendar.Availability
import com.wasimaster.wmkeyboard.core.tools.calendar.EventDate
import com.wasimaster.wmkeyboard.core.tools.calendar.EventDraft
import com.wasimaster.wmkeyboard.core.tools.calendar.Frequency
import com.wasimaster.wmkeyboard.core.tools.calendar.Guest
import com.wasimaster.wmkeyboard.core.tools.calendar.NthWeekday
import com.wasimaster.wmkeyboard.core.tools.calendar.Recurrence
import com.wasimaster.wmkeyboard.core.tools.calendar.RepeatEnd
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.calendar.CalendarAction
import com.wasimaster.wmkeyboard.ime.calendar.CalendarError
import com.wasimaster.wmkeyboard.ime.calendar.CalendarTextField
import com.wasimaster.wmkeyboard.ime.calendar.CalendarUi
import com.wasimaster.wmkeyboard.ime.calendar.ComposeSheet
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.LocalKeyPressFeedback
import com.wasimaster.wmkeyboard.ime.ui.ToolPanelChip
import com.wasimaster.wmkeyboard.ime.ui.cardShape
import com.wasimaster.wmkeyboard.ime.ui.chipBorder
import com.wasimaster.wmkeyboard.ime.ui.clock.Banner
import com.wasimaster.wmkeyboard.ime.ui.clock.RoundButton
import com.wasimaster.wmkeyboard.ime.ui.clock.TimeWheel
import com.wasimaster.wmkeyboard.ime.ui.clock.clockChip
import com.wasimaster.wmkeyboard.ime.ui.frostGlass
import com.wasimaster.wmkeyboard.ime.ui.kit.ActionBar
import com.wasimaster.wmkeyboard.ime.ui.kit.KitAction
import com.wasimaster.wmkeyboard.ime.ui.kit.popIn
import com.wasimaster.wmkeyboard.ime.ui.kit.pressScale
import com.wasimaster.wmkeyboard.ime.ui.maxContrastOn
import java.text.DateFormatSymbols
import java.util.TimeZone

/** The editors the tray unfolds, one at a time. Text pieces have none: the keys type into them. */
private enum class Section { WHEN, REPEAT, REMINDERS, CALENDAR, GUESTS }

/**
 * The event as it stands, as the card it will be in the month: the colour of
 * its calendar down the edge, when, the title (or the hint for one), where,
 * and what it overlaps. A tap on it sends the keys to the title. Also what
 * the folded panel shows while the keys type, with [onTitle] null.
 */
@Composable
internal fun DraftPreview(d: EventDraft, ui: CalendarUi, animate: Boolean, onTitle: (() -> Unit)?) {
    val kb = LocalKbTheme.current
    val feedback = LocalKeyPressFeedback.current
    val calendar = ui.calendars.firstOrNull { it.id == d.calendarId }
    val colour = calendar?.color?.takeIf { it != 0 }?.let { Color(it) } ?: kb.accent
    val shape = kb.cardShape()
    val source = remember { MutableInteractionSource() }
    Column(
        Modifier
            .fillMaxWidth()
            .popIn(0, animate)
            .pressScale(source, animate && onTitle != null)
            .clip(shape)
            .frostGlass(kb, shape, FrostSurface.CARDS)
            .background(kb.chip.copy(alpha = kb.chip.alpha * 0.75f))
            .background(colour.copy(alpha = TINT_ALPHA))
            .chipBorder(kb, shape)
            .drawBehind { drawRect(colour, size = Size(STRIPE.toPx(), size.height)) }
            .then(
                if (onTitle != null) {
                    Modifier.clickable(interactionSource = source, indication = null) {
                        feedback()
                        onTitle()
                    }
                } else {
                    Modifier
                },
            )
            .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (d.allDay) {
                AllDayBadge(colour)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                rangeText(d.startMillis, d.endMillis, d.allDay, d.zone, ui.hour24),
                color = if (d.endsBeforeStart) kb.accent else kb.secondaryText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            d.title.ifBlank { stringResource(R.string.ime_calendar_title_hint) },
            color = if (d.title.isBlank()) kb.secondaryText else kb.suggestionText,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (d.location.isNotBlank()) {
            Text(d.location, color = kb.secondaryText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (ui.conflicts.isNotEmpty()) {
            val first = ui.conflicts.first().title
            val more = ui.conflicts.size - 1
            Text(
                if (more == 0) stringResource(R.string.ime_calendar_overlaps, first)
                else pluralStringResource(R.plurals.ime_calendar_overlaps_more, more, first, more),
                color = kb.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** "Mon, 19 Oct · 9:00 AM – 10:00 AM", or the days of an all-day event. */
@Composable
private fun whenText(d: EventDraft, ui: CalendarUi): String {
    val start = CalendarText.date(d.startDate, ui.today)
    return when {
        d.allDay && d.endDate != d.startDate -> "$start – ${CalendarText.date(d.endDate, ui.today)}"
        d.allDay -> "$start · ${stringResource(R.string.ime_calendar_all_day_label)}"
        d.endDate != d.startDate -> "$start ${CalendarText.time(d.startMinute, ui.hour24)} – ${CalendarText.date(d.endDate, ui.today)} ${CalendarText.time(d.endMinute, ui.hour24)}"
        else -> "$start · ${CalendarText.time(d.startMinute, ui.hour24)} – ${CalendarText.time(d.endMinute, ui.hour24)}"
    }
}

// ---- Section editors ---------------------------------------------------------

/** Guests as chips with a cross each. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GuestChips(guests: List<Guest>, act: (CalendarAction) -> Unit) {
    if (guests.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (g in guests) RemovableChip(g.label) { act(CalendarAction.RemoveGuest(g)) }
    }
}

@Composable
private fun RemovableChip(label: String, onRemove: () -> Unit) {
    val kb = LocalKbTheme.current
    Row(
        Modifier
            .clockChip()
            .clickable(onClick = onRemove)
            .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = kb.chipText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.ime_calendar_remove_desc), tint = kb.chipText, modifier = Modifier.size(14.dp))
    }
}

/** "Starts  Mon, 19 Oct  9:00 AM": a date chip and a time chip, each opening its picker. */
@Composable
private fun WhenRow(
    label: String,
    date: EventDate,
    minute: Int?,
    ui: CalendarUi,
    dateSheet: ComposeSheet,
    timeSheet: ComposeSheet,
    act: (CalendarAction) -> Unit,
    wrong: Boolean = false,
) {
    val kb = LocalKbTheme.current
    Row(
        Modifier.padding(start = 26.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(label, color = if (wrong) kb.accent else kb.secondaryText, fontSize = 12.sp, modifier = Modifier.width(52.dp))
        ToolPanelChip(CalendarText.date(date, ui.today), selected = ui.sheet == dateSheet) { act(CalendarAction.Sheet(dateSheet)) }
        if (minute != null) {
            ToolPanelChip(CalendarText.time(minute, ui.hour24), selected = ui.sheet == timeSheet) { act(CalendarAction.Sheet(timeSheet)) }
        }
    }
}

/** The common rules for an event starting on [start]. */
private fun presets(start: EventDate): List<Recurrence> = buildList {
    add(Recurrence.daily())
    add(Recurrence.weekly(start))
    add(Recurrence.workdays())
    add(Recurrence.monthly())
    if (NthWeekday.of(start).ordinal <= 4) add(Recurrence.monthlyOnWeekday(start))
    if (NthWeekday.lastOf(start) != null) add(Recurrence.monthlyOnWeekday(start, last = true))
    add(Recurrence.yearly())
}.distinct()

/** A number with − and + either side. */
@Composable
private fun Stepper(value: Int, range: IntRange, onChange: (Int) -> Unit) {
    val kb = LocalKbTheme.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepButton("−", value > range.first) { onChange((value - 1).coerceIn(range)) }
        Text(
            value.toString(),
            color = kb.suggestionText,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(36.dp),
        )
        StepButton("+", value < range.last) { onChange((value + 1).coerceIn(range)) }
    }
}

@Composable
private fun StepButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val kb = LocalKbTheme.current
    Box(
        Modifier
            .size(28.dp)
            .clockChip(shape = CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (enabled) kb.chipText else kb.chipText.copy(alpha = 0.4f), fontSize = 16.sp)
    }
}

private val REMINDERS = listOf(0, 5, 10, 15, 30, 60, 120, 1440, 2880, 10080)
private const val MAX_REMINDERS = 5

