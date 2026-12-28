package com.wasimaster.wmkeyboard.ime.ui.clock

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.clock.ClockFormats
import com.wasimaster.wmkeyboard.core.clock.ClockTemplate
import com.wasimaster.wmkeyboard.core.clock.DiscordStyle
import com.wasimaster.wmkeyboard.core.clock.IcuZoneNames
import com.wasimaster.wmkeyboard.core.clock.InsertFormat
import com.wasimaster.wmkeyboard.core.clock.WorldZone
import com.wasimaster.wmkeyboard.core.clock.ZoneCatalog
import com.wasimaster.wmkeyboard.core.clock.ZoneCoordinates
import com.wasimaster.wmkeyboard.core.clock.ZoneEntry
import com.wasimaster.wmkeyboard.core.clock.utcOffsetLabel
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowLeft
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowRight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Bedtime
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Check
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentPaste
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Delete
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Edit
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.KeyboardArrowDown
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.KeyboardArrowUp
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Public
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.WbSunny
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.WbTwilight
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.tools.SolarCalculator
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.clock.ClockAction
import com.wasimaster.wmkeyboard.ime.clock.ClockUi
import com.wasimaster.wmkeyboard.ime.clock.OnlineSearch
import com.wasimaster.wmkeyboard.core.netlog.InternetPermission
import com.wasimaster.wmkeyboard.ime.clock.InsertWhen
import com.wasimaster.wmkeyboard.ime.ui.KbTheme
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.LocalKeyPressFeedback
import com.wasimaster.wmkeyboard.ime.ui.ToolPanelChip
import com.wasimaster.wmkeyboard.ime.ui.cardShape
import com.wasimaster.wmkeyboard.ime.ui.chipBorder
import com.wasimaster.wmkeyboard.ime.ui.chipShape
import com.wasimaster.wmkeyboard.ime.ui.frostGlass
import com.wasimaster.wmkeyboard.ime.ui.kit.ActionBar
import com.wasimaster.wmkeyboard.ime.ui.kit.KitAction
import com.wasimaster.wmkeyboard.ime.ui.kit.popIn
import com.wasimaster.wmkeyboard.ime.ui.kit.pressScale
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Every way to type this clock's time, each chip showing exactly what it
 * types. Tap types it; hold makes it what a hold on a clock card types, and
 * the default wears a dot. Above the chips, Now or another moment on this
 * clock: tomorrow at 12:00 here, say. Under them, Discord's own styles, which
 * each reader sees in their own time zone.
 */
@Composable
private fun InsertSheet(zoneId: String, now: Long, ui: ClockUi, act: (ClockAction) -> Unit, modifier: Modifier = Modifier) {
    val kb = LocalKbTheme.current
    val context = LocalContext.current
    val tz = if (zoneId.isEmpty()) TimeZone.getDefault() else TimeZone.getTimeZone(zoneId)
    val place = remember(zoneId, ui.config.zones) {
        ui.config.zones.firstOrNull { it.zoneId == zoneId }?.label?.takeIf { it.isNotEmpty() }
            ?: IcuZoneNames().city(tz.id) ?: ZoneCatalog.fallbackCity(tz.id)
    }
    val picked = ui.insertWhen
    val at = picked?.let { ClockFormats.atLocal(now, tz, it.dayOffset, it.hour, it.minute) } ?: now
    // A picked moment stays put; the live one moves on with the minute.
    val tick = if (picked == null) now / 60_000 else at
    val relative = { t: Long -> relativeText(context, t, now) }
    Column(modifier.fillMaxWidth()) {
        WhenRow(picked, now, tz, act)
        AnimatedVisibility(visible = picked != null) {
            val w = picked ?: InsertWhen(0, 0, 0)
            TimeWheel(
                hour = w.hour,
                minute = w.minute,
                hour24 = ui.hour24,
                amLabel = remember { DateFormatSymbols.getInstance().amPmStrings[0] },
                pmLabel = remember { DateFormatSymbols.getInstance().amPmStrings[1] },
                hourDescription = stringResource(R.string.ime_clock_hour_desc),
                minuteDescription = stringResource(R.string.ime_clock_minute_desc),
                onChange = { h, m -> act(ClockAction.SetInsertWhen(w.copy(hour = h, minute = m))) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Discord has a row of its own below.
            InsertFormat.entries.filter { it != InsertFormat.DISCORD }.forEach { format ->
                val text = remember(format, tick, zoneId, ui.hour24, place) {
                    ClockFormats.format(format, at, tz, ui.hour24, place, relative = relative)
                }
                FormatChip(
                    label = stringResource(formatLabel(format)),
                    text = text,
                    selected = ui.ownDefault == null && format == ui.insertFormat,
                    onClick = { act(ClockAction.Insert(zoneId, format)) },
                    onLongClick = { act(ClockAction.SetDefaultFormat(format)) },
                )
            }
            ui.config.customFormats.forEach { template ->
                val text = remember(template, tick, zoneId, ui.hour24, place) {
                    ClockTemplate.render(template, at, tz, ui.hour24, place, relative).trim().replace('\n', ' ')
                }
                FormatChip(
                    label = stringResource(R.string.ime_clock_format_own),
                    text = text,
                    selected = template == ui.ownDefault,
                    onClick = { act(ClockAction.InsertOwn(zoneId, template)) },
                    onLongClick = { act(ClockAction.SetDefaultOwn(template)) },
                )
            }
        }
        Text(
            stringResource(R.string.ime_clock_discord_header),
            color = kb.secondaryText,
            fontSize = 10.sp,
            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 3.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DiscordStyle.entries.forEach { style ->
                val text = remember(style, tick, zoneId, ui.hour24) {
                    ClockFormats.discordPreview(at, style, tz, ui.hour24, relative)
                }
                FormatChip(
                    label = stringResource(discordLabel(style)) + " · :" + style.code,
                    text = text,
                    selected = ui.ownDefault == null && ui.insertFormat == InsertFormat.DISCORD && style == ui.discordStyle,
                    onClick = { act(ClockAction.InsertDiscord(zoneId, style)) },
                    onLongClick = { act(ClockAction.SetDefaultDiscord(style)) },
                )
            }
        }
        Text(
            stringResource(R.string.ime_clock_insert_hint),
            color = kb.secondaryText,
            fontSize = 10.sp,
            modifier = Modifier.padding(start = 4.dp, top = 3.dp),
        )
    }
}

/**
 * Now, or a day and a time on this clock. Picking starts at the next whole
 * hour; the arrows step the day.
 */
@Composable
private fun WhenRow(picked: InsertWhen?, now: Long, tz: TimeZone, act: (ClockAction) -> Unit) {
    val kb = LocalKbTheme.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillButton(stringResource(R.string.ime_clock_when_now), primary = picked == null, height = 30.dp) {
            act(ClockAction.SetInsertWhen(null))
        }
        if (picked == null) {
            PillButton(stringResource(R.string.ime_clock_when_pick), height = 30.dp) {
                val hour = Calendar.getInstance(tz).apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY) + 1
                act(ClockAction.SetInsertWhen(InsertWhen(dayOffset = hour / 24, hour = hour % 24, minute = 0)))
            }
        } else {
            Spacer(Modifier.weight(1f))
            RoundButton(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.ime_clock_previous_day_desc), size = 30.dp) {
                act(ClockAction.SetInsertWhen(picked.copy(dayOffset = (picked.dayOffset - 1).coerceAtLeast(-MAX_PICK_DAYS))))
            }
            Text(
                when (picked.dayOffset) {
                    0 -> stringResource(R.string.ime_clock_today)
                    1 -> stringResource(R.string.ime_clock_tomorrow)
                    -1 -> stringResource(R.string.ime_clock_yesterday)
                    else -> ClockFormats.shortDate(now + picked.dayOffset * DAY_MS, tz)
                },
                color = kb.suggestionText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            RoundButton(Icons.AutoMirrored.Outlined.KeyboardArrowRight, stringResource(R.string.ime_clock_next_day_desc), size = 30.dp) {
                act(ClockAction.SetInsertWhen(picked.copy(dayOffset = (picked.dayOffset + 1).coerceAtMost(MAX_PICK_DAYS))))
            }
        }
    }
}

/** A small label over the text a tap types. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FormatChip(label: String, text: String, selected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val kb = LocalKbTheme.current
    Column(
        modifier = Modifier
            .clockChip(selected = selected, shape = kb.chipShape())
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            label,
            color = (if (selected) kb.chipActiveText else kb.secondaryText).copy(alpha = 0.8f),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text,
            color = if (selected) kb.chipActiveText else kb.chipText,
            fontSize = 12.sp,
            maxLines = 1,
        )
    }
}

/** "now" within the minute, else Android's own "in 3 hours" / "2 days ago". */
private fun relativeText(context: android.content.Context, t: Long, now: Long): String =
    if (kotlin.math.abs(t - now) < 60_000L) {
        context.getString(R.string.ime_clock_relative_now)
    } else {
        DateUtils.getRelativeTimeSpanString(t, now, DateUtils.MINUTE_IN_MILLIS).toString()
    }

@Composable
private fun SearchResults(results: List<ZoneEntry>, ui: ClockUi, typed: String, act: (ClockAction) -> Unit) {
    val kb = LocalKbTheme.current
    val now = rememberNow(60_000L)
    val added = remember(ui.config.zones) { ui.config.zones.map { it.zoneId }.toSet() }
    // A town the zone list lacks is looked up online, only on a press: the
    // query leaves the phone, so it is never sent by itself.
    val canGoOnline = typed.isNotBlank() && ui.online != OnlineSearch.DONE && InternetPermission.granted
    val onlineButton: @Composable () -> Unit = {
        PillButton(
            stringResource(
                when (ui.online) {
                    OnlineSearch.BUSY -> R.string.ime_clock_search_online_busy
                    OnlineSearch.FAILED -> R.string.ime_clock_search_online_failed
                    else -> R.string.ime_clock_search_online
                },
            ),
            icon = Icons.Outlined.Public,
            enabled = ui.online != OnlineSearch.BUSY,
        ) { act(ClockAction.SearchOnline) }
    }
    if (results.isEmpty()) {
        EmptyState(
            icon = Icons.Outlined.Public,
            title = stringResource(R.string.ime_clock_search_empty_title),
            body = stringResource(R.string.ime_clock_search_empty_body),
            action = if (canGoOnline) onlineButton else null,
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items(results, key = { it.key }) { e ->
            val tz = remember(e.id) { TimeZone.getTimeZone(e.id) }
            val isAdded = e.id in added
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(kb.chipShape())
                    .clickable(enabled = !isAdded) { act(ClockAction.AddZone(e)) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(e.city, color = kb.suggestionText, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    Text(
                        listOf(e.region, utcOffsetLabel(e.offsetMinutes)).filter { it.isNotEmpty() }.joinToString(" · "),
                        color = kb.secondaryText,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(ClockFormats.time(now, tz, ui.hour24), color = kb.secondaryText, style = digits(13.sp, FontWeight.Normal))
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(24.dp)
                        .clockChip(selected = isAdded, shape = CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (isAdded) Icons.Outlined.Check else Icons.Outlined.Add,
                        contentDescription = null,
                        tint = if (isAdded) kb.chipActiveText else kb.chipText,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        if (canGoOnline) {
            item(key = "online") {
                Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) { onlineButton() }
            }
        }
    }
}

private fun polar(angle: Float, radius: Float) = Offset(sin(angle) * radius, -cos(angle) * radius)

/** Day between sunrise and sunset, or 6 to 18 where the table has no sun times for the zone. */
internal fun isDay(now: Long, zone: TimeZone, sunrise: Int?, sunset: Int?): Boolean {
    val cal = Calendar.getInstance(zone).apply { timeInMillis = now }
    val minute = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val start = sunrise ?: (6 * 60)
    val end = sunset ?: (18 * 60)
    return minute in start until end
}

internal fun two(n: Int) = n.toString().padStart(2, '0')

internal fun formatLabel(format: InsertFormat): Int = when (format) {
    InsertFormat.TIME -> R.string.ime_clock_format_time
    InsertFormat.DATE_TIME -> R.string.ime_clock_format_date_time
    InsertFormat.DATE_LONG -> R.string.ime_clock_format_date_long
    InsertFormat.HIJRI -> R.string.ime_clock_format_hijri
    InsertFormat.TIME_PLACE -> R.string.ime_clock_format_time_place
    InsertFormat.ISO -> R.string.ime_clock_format_iso
    InsertFormat.RELATIVE -> R.string.ime_clock_format_relative
    InsertFormat.DISCORD -> R.string.ime_clock_format_discord
    InsertFormat.UNIX -> R.string.ime_clock_format_unix
}

internal fun discordLabel(style: DiscordStyle): Int = when (style) {
    DiscordStyle.SHORT_TIME -> R.string.ime_clock_discord_short_time
    DiscordStyle.LONG_TIME -> R.string.ime_clock_discord_long_time
    DiscordStyle.SHORT_DATE -> R.string.ime_clock_discord_short_date
    DiscordStyle.LONG_DATE -> R.string.ime_clock_discord_long_date
    DiscordStyle.SHORT_DATE_TIME -> R.string.ime_clock_discord_short_date_time
    DiscordStyle.LONG_DATE_TIME -> R.string.ime_clock_discord_long_date_time
    DiscordStyle.RELATIVE -> R.string.ime_clock_discord_relative
    DiscordStyle.NUMERIC -> R.string.ime_clock_discord_numeric
    DiscordStyle.NUMERIC_SECONDS -> R.string.ime_clock_discord_numeric_seconds
}

private const val DAY_MS = 86_400_000L

/** A city tile on the carousel; the Add tile alone on an empty carousel is twice as wide. */
private val TILE_WIDTH = 150.dp
private val TILE_HEIGHT = 98.dp
private val STRIPE = 3.dp

/** How far the insert sheet's day arrows go either way. */
private const val MAX_PICK_DAYS = 366
