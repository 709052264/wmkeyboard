package com.wasimaster.wmkeyboard.ime.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.icons.IconSlots
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.ArrowBack
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowLeft
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowRight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Today
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ArrowDropDown
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Delete
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Edit
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.EditNote
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Event
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.EventRepeat
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Group
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.LocationOn
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Notes
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Notifications
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.OpenInNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Public
import com.wasimaster.wmkeyboard.core.settings.ToolbarTool
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.tools.AltCalendar
import com.wasimaster.wmkeyboard.core.tools.CalendarSystems
import com.wasimaster.wmkeyboard.core.tools.DeviceCalendarEvent
import com.wasimaster.wmkeyboard.core.tools.StoredEvent
import com.wasimaster.wmkeyboard.core.tools.calendar.EditScope
import com.wasimaster.wmkeyboard.core.tools.calendar.EventDate
import com.wasimaster.wmkeyboard.core.tools.calendar.EventTimes
import com.wasimaster.wmkeyboard.core.tools.calendar.RRule
import com.wasimaster.wmkeyboard.core.tools.weekStartDay
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.PermissionBars
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.calendar.CalendarAction
import com.wasimaster.wmkeyboard.ime.calendar.CalendarCallbacks
import com.wasimaster.wmkeyboard.ime.calendar.CalendarError
import com.wasimaster.wmkeyboard.ime.calendar.CalendarTextEntry
import com.wasimaster.wmkeyboard.ime.calendar.CalendarTextField
import com.wasimaster.wmkeyboard.ime.calendar.CalendarUi
import com.wasimaster.wmkeyboard.ime.calendar.CalendarUndo
import com.wasimaster.wmkeyboard.ime.calendar.CalendarView
import com.wasimaster.wmkeyboard.ime.calendar.DayLine
import com.wasimaster.wmkeyboard.ime.calendar.EventWeatherChip
import com.wasimaster.wmkeyboard.ime.calendar.HolidayMark
import com.wasimaster.wmkeyboard.ime.calendar.weatherKey
import com.wasimaster.wmkeyboard.ime.calendar.ScopePrompt
import com.wasimaster.wmkeyboard.ime.ui.FullBleedTool
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.LocalKeyPressFeedback
import com.wasimaster.wmkeyboard.ime.ui.MotionCrossfade
import com.wasimaster.wmkeyboard.ime.ui.PanelFocusTarget
import com.wasimaster.wmkeyboard.ime.ui.PanelUndoBar
import com.wasimaster.wmkeyboard.ime.ui.ToolCircle
import com.wasimaster.wmkeyboard.ime.ui.ToolPanelChip
import com.wasimaster.wmkeyboard.ime.ui.blockTouches
import com.wasimaster.wmkeyboard.ime.ui.cardShape
import com.wasimaster.wmkeyboard.ime.ui.chipBorder
import com.wasimaster.wmkeyboard.ime.ui.chipShape
import com.wasimaster.wmkeyboard.ime.ui.clock.Banner
import com.wasimaster.wmkeyboard.ime.ui.clock.EmptyState
import com.wasimaster.wmkeyboard.ime.ui.clock.PillButton
import com.wasimaster.wmkeyboard.ime.ui.clock.RoundButton
import com.wasimaster.wmkeyboard.ime.ui.clock.clockChip
import com.wasimaster.wmkeyboard.ime.ui.focusRing
import com.wasimaster.wmkeyboard.ime.ui.frostGlass
import com.wasimaster.wmkeyboard.ime.ui.kit.ActionBar
import com.wasimaster.wmkeyboard.ime.ui.kit.KitAction
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelField
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderButton
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderGap
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelMetrics
import com.wasimaster.wmkeyboard.ime.ui.kit.kitSpringBouncy
import com.wasimaster.wmkeyboard.ime.ui.kit.kitSpringGentle
import com.wasimaster.wmkeyboard.ime.ui.kit.panelHeaderField
import com.wasimaster.wmkeyboard.ime.ui.kit.panelTabHeight
import com.wasimaster.wmkeyboard.ime.ui.kit.popIn
import com.wasimaster.wmkeyboard.ime.ui.kit.pressScale
import com.wasimaster.wmkeyboard.ime.ui.maxContrastOn
import com.wasimaster.wmkeyboard.ime.ui.swipeTabs
import java.text.DateFormatSymbols
import java.util.TimeZone
import kotlinx.coroutines.launch

@Composable
private fun undoText(undo: CalendarUndo): String = stringResource(
    when (undo.kind) {
        CalendarUndo.Kind.ADDED -> R.string.ime_calendar_undo_added
        CalendarUndo.Kind.CHANGED -> R.string.ime_calendar_undo_changed
        CalendarUndo.Kind.DELETED -> R.string.ime_calendar_undo_deleted
    },
)

@Composable
internal fun errorText(error: CalendarError): String = stringResource(
    when (error) {
        CalendarError.END_BEFORE_START -> R.string.ime_calendar_error_end
        CalendarError.NO_CALENDAR -> R.string.ime_calendar_error_no_calendar
        CalendarError.NO_ACCESS -> R.string.ime_calendar_error_no_access
        CalendarError.WRITE_FAILED -> R.string.ime_calendar_error_failed
        CalendarError.NO_APP -> R.string.ime_calendar_error_no_app
    },
)

// ---- Headers ----------------------------------------------------------------

/** While the keys type into the composer, the header is the text box and a Done. */
@Composable
private fun RowScope.TypingHeader(entry: CalendarTextEntry, act: (CalendarAction) -> Unit) {
    val kb = LocalKbTheme.current
    val placeholder = stringResource(
        when (entry.field) {
            CalendarTextField.TITLE -> R.string.ime_calendar_title_hint
            CalendarTextField.LOCATION -> R.string.ime_calendar_location_hint
            CalendarTextField.NOTES -> if (entry.invite) R.string.ime_invite_about_hint else R.string.ime_calendar_notes_hint
            CalendarTextField.GUEST -> R.string.ime_calendar_guest_hint
        },
    )
    PanelField(
        query = entry.text,
        placeholder = placeholder,
        active = true,
        textColor = kb.suggestionText,
        placeholderColor = kb.secondaryText,
        modifier = panelHeaderField(),
        icon = fieldIcon(entry.field),
    )
    PillButton(stringResource(R.string.ime_calendar_done), primary = true, height = panelTabHeight()) { act(CalendarAction.TextDone) }
    PanelHeaderGap()
}

private fun fieldIcon(field: CalendarTextField): ImageVector = when (field) {
    CalendarTextField.TITLE -> Icons.Outlined.Event
    CalendarTextField.LOCATION -> Icons.Outlined.LocationOn
    CalendarTextField.NOTES -> Icons.Outlined.Notes
    CalendarTextField.GUEST -> Icons.Outlined.Group
}

/**
 * What the folded panel shows while the keys type: contacts to pick as a
 * guest, or the draft's preview so the user keeps their bearings.
 */
@Composable
private fun TypingBody(ui: CalendarUi, entry: CalendarTextEntry, act: (CalendarAction) -> Unit) {
    val kb = LocalKbTheme.current
    if (entry.invite) {
        ui.invite?.let { InviteTypingPreview(it, ui.hour24) }
        return
    }
    val draft = ui.draft ?: return
    if (entry.field == CalendarTextField.GUEST) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(ui.guestSuggestions, key = { it.email }) { g ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clockChip(shape = kb.cardShape())
                        .clickable { act(CalendarAction.AddGuest(g)) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(g.label, color = kb.suggestionText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (g.name.isNotBlank()) {
                            Text(g.email, color = kb.secondaryText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = kb.accent, modifier = Modifier.size(18.dp))
                }
            }
            if (ui.guestSuggestions.isEmpty()) {
                item {
                    GuestChips(draft.guests, act)
                    if (!ui.contactsAllowed) {
                        Text(
                            stringResource(R.string.ime_calendar_contacts_action),
                            color = kb.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .clickable { act(CalendarAction.AskContacts) },
                        )
                    }
                }
            }
        }
        return
    }
    Box(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp)) {
        DraftPreview(draft, ui, animate = false, onTitle = null)
    }
}

// ---- Month ----------------------------------------------------------------

/**
 * "⛅ 21°" on an event card: the forecast for the event's hour where it is
 * (#1212). A tap opens the Weather panel on that day's hours.
 */
@Composable
internal fun EventWeatherBadge(weather: EventWeatherChip, onClick: () -> Unit) {
    val kb = LocalKbTheme.current
    val feedback = LocalKeyPressFeedback.current
    val conditions = stringResource(com.wasimaster.wmkeyboard.core.tools.WeatherClient.describeRes(weather.weatherCode))
    val unit = if (weather.fahrenheit) "°F" else "°C"
    val description = stringResource(
        R.string.ime_calendar_weather_desc,
        conditions,
        "${weather.temperature}$unit",
        com.wasimaster.wmkeyboard.ime.ui.forecastPlaceLabel(weather.place),
    )
    Row(
        Modifier
            .padding(end = 4.dp)
            .clip(CircleShape)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
            }
            .clickable {
                feedback()
                onClick()
            }
            .padding(horizontal = 4.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(weather.emoji, fontSize = 11.sp, maxLines = 1)
        Spacer(Modifier.width(2.dp))
        Text(
            "${weather.temperature}°",
            color = kb.secondaryText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** A small "All day" pill in the event's colour. */
@Composable
internal fun AllDayBadge(colour: Color) {
    val kb = LocalKbTheme.current
    Box(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colour.copy(alpha = 0.28f))
            .padding(horizontal = 6.dp, vertical = 1.dp),
    ) {
        Text(
            stringResource(R.string.ime_calendar_all_day_label),
            color = kb.suggestionText,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            maxLines = 1,
        )
    }
}

/** A calendar's colour as a small dot, the accent where it has none. */
@Composable
internal fun ColorDot(color: Int, size: Dp = 10.dp) {
    val kb = LocalKbTheme.current
    Box(
        Modifier
            .padding(end = 8.dp)
            .size(size)
            .clip(CircleShape)
            .background(if (color != 0) Color(color) else kb.accent),
    )
}

// ---- Month picker -----------------------------------------------------------

// ---- Agenda -----------------------------------------------------------------

// ---- Event sheet ------------------------------------------------------------

/** How much of its colour a card wears over the chip fill. */
internal const val TINT_ALPHA = 0.16f

/** The colour stripe down a card's left edge. */
internal val STRIPE = 3.dp

private val RAIL_WIDTH = 50.dp

