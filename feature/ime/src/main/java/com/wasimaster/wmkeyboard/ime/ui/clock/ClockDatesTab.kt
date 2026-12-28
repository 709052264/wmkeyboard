package com.wasimaster.wmkeyboard.ime.ui.clock

import android.icu.util.MeasureUnit
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.clock.ClockFormats
import com.wasimaster.wmkeyboard.core.clock.Countdown
import com.wasimaster.wmkeyboard.core.clock.DateMath
import com.wasimaster.wmkeyboard.core.clock.LocalDay
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowLeft
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowRight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Check
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentPaste
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Delete
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Event
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.KeyboardDoubleArrowLeft
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.KeyboardDoubleArrowRight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.SwapVert
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.clock.ClockAction
import com.wasimaster.wmkeyboard.ime.clock.ClockController
import com.wasimaster.wmkeyboard.ime.clock.ClockText
import com.wasimaster.wmkeyboard.ime.clock.ClockUi
import com.wasimaster.wmkeyboard.ime.clock.DateField
import com.wasimaster.wmkeyboard.ime.clock.DatesMode
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.ToolPanelChip
import com.wasimaster.wmkeyboard.ime.ui.kit.ActionBar
import com.wasimaster.wmkeyboard.ime.ui.kit.KitAction
import com.wasimaster.wmkeyboard.ime.ui.kit.StatTile
import com.wasimaster.wmkeyboard.ime.ui.kit.popIn
import java.util.TimeZone

@Composable
private fun Between(ui: ClockUi, today: LocalDay, animate: Boolean, act: (ClockAction) -> Unit, modifier: Modifier = Modifier) {
    val from = ui.dates.from ?: today
    val to = ui.dates.to ?: today
    val d = DateMath.between(from, to)
    Column(modifier.verticalScroll(rememberScrollState())) {
        DateStepper(stringResource(R.string.ime_clock_from), from, DateField.FROM, act)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            RoundButton(Icons.Outlined.SwapVert, stringResource(R.string.ime_clock_swap_desc), size = 26.dp) { act(ClockAction.DatesSwap) }
            Spacer(Modifier.weight(1f))
        }
        DateStepper(stringResource(R.string.ime_clock_to), to, DateField.TO, act)
        Spacer(Modifier.height(8.dp))
        val breakdown = listOfNotNull(
            d.years.takeIf { it > 0 }?.let { ClockText.amount(it.toLong(), MeasureUnit.YEAR) },
            d.months.takeIf { it > 0 }?.let { ClockText.amount(it.toLong(), MeasureUnit.MONTH) },
            d.restDays.takeIf { it > 0 && (d.years > 0 || d.months > 0) }?.let { ClockText.amount(it.toLong(), MeasureUnit.DAY) },
        ).joinToString(", ")
        val days = kotlin.math.abs(d.days)
        val weeks = kotlin.math.abs(d.weeks)
        val restDays = days - weeks * 7
        // The answer pops in again whenever a date moves.
        val key = from.epochDay * 31 + to.epochDay
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatTile(
                label = stringResource(R.string.ime_clock_tile_days),
                value = days.toString(),
                unit = breakdown,
                modifier = Modifier.weight(1f),
                index = 0,
                animate = animate,
                popKey = key,
            )
            StatTile(
                label = stringResource(R.string.ime_clock_tile_weeks),
                value = weeks.toString(),
                unit = if (restDays > 0) "+ " + ClockText.amount(restDays, MeasureUnit.DAY) else "",
                modifier = Modifier.weight(1f),
                index = 1,
                animate = animate,
                popKey = key,
            )
            StatTile(
                label = stringResource(R.string.ime_clock_tile_workdays),
                value = kotlin.math.abs(d.workdays).toString(),
                unit = stringResource(R.string.ime_clock_tile_mon_fri),
                modifier = Modifier.weight(1f),
                index = 2,
                animate = animate,
                popKey = key,
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}

/**
 * One date with steppers: a month back, a day back, the date (tap for
 * today, press and hold to type one), a day on, a month on.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DateStepper(label: String, day: LocalDay, field: DateField, act: (ClockAction) -> Unit) {
    val kb = LocalKbTheme.current
    val zone = TimeZone.getDefault()
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = kb.secondaryText, fontSize = 11.sp, modifier = Modifier.width(54.dp), maxLines = 1)
        RoundButton(Icons.Outlined.KeyboardDoubleArrowLeft, stringResource(R.string.ime_clock_month_back_desc), size = 28.dp) {
            act(ClockAction.DateStep(field, 0, -1))
        }
        Spacer(Modifier.width(2.dp))
        RoundButton(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.ime_clock_day_back_desc), size = 28.dp) {
            act(ClockAction.DateStep(field, -1))
        }
        Column(
            Modifier
                .weight(1f)
                .combinedClickable(
                    onLongClickLabel = stringResource(R.string.ime_clock_date_type_desc),
                    onLongClick = { act(ClockAction.DateType(field)) },
                ) { act(ClockAction.DateToday(field)) }
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                ClockFormats.shortDate(day.startMillis(zone), zone),
                color = kb.suggestionText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Text(day.year.toString(), color = kb.secondaryText, fontSize = 10.sp)
        }
        RoundButton(Icons.AutoMirrored.Outlined.KeyboardArrowRight, stringResource(R.string.ime_clock_day_on_desc), size = 28.dp) {
            act(ClockAction.DateStep(field, 1))
        }
        Spacer(Modifier.width(2.dp))
        RoundButton(Icons.Outlined.KeyboardDoubleArrowRight, stringResource(R.string.ime_clock_month_on_desc), size = 28.dp) {
            act(ClockAction.DateStep(field, 0, 1))
        }
    }
}

