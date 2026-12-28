package com.wasimaster.wmkeyboard.ime.ui.calendar

import android.content.Context
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import com.wasimaster.wmkeyboard.core.tools.calendar.EventDate
import com.wasimaster.wmkeyboard.core.tools.calendar.EventTimes
import com.wasimaster.wmkeyboard.core.tools.calendar.Frequency
import com.wasimaster.wmkeyboard.core.tools.calendar.NthWeekday
import com.wasimaster.wmkeyboard.core.tools.calendar.Recurrence
import com.wasimaster.wmkeyboard.core.tools.calendar.RepeatEnd
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.safeString
import com.wasimaster.wmkeyboard.ime.R
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Formatter
import java.util.Locale
import java.util.TimeZone

/** Words for the calendar panel: dates, times, repeat rules, reminders. */
internal object CalendarText {

    /** "Mon, 19 Oct", with the year when it is not this one, in the user's own order. */
    fun date(date: EventDate, today: EventDate): String {
        val skeleton = if (date.year == today.year) "EEEdMMM" else "EEEdMMMy"
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), skeleton)
        return SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = UTC }
            .format(Date(EventTimes.millis(date, 0, UTC)))
    }

    /** "Monday, 19 October 2026", for the selected day. */
    fun longDate(date: EventDate): String {
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMMy")
        return SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = UTC }
            .format(Date(EventTimes.millis(date, 0, UTC)))
    }

    /** "19 Oct", for a yearly rule. */
    fun dayMonth(date: EventDate): String {
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "dMMM")
        return SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = UTC }
            .format(Date(EventTimes.millis(date, 0, UTC)))
    }

    /** "1987", or "44 BC" for a [year] before the year 1. */
    fun pastYear(context: Context, year: Int): String =
        if (year < 0) context.safeString(R.string.ime_calendar_otd_year_bc, -year) else year.toString()

    /** "October 2026". */
    fun month(year: Int, month: Int): String {
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "MMMMy")
        return SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = UTC }
            .format(Date(EventTimes.millis(EventDate(year, month, 1), 0, UTC)))
    }

    /** "Oct 2026": the month for a header that has five controls beside it. */
    fun monthShort(year: Int, month: Int): String {
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "MMMy")
        return SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = UTC }
            .format(Date(EventTimes.millis(EventDate(year, month, 1), 0, UTC)))
    }

    /** "9:30 AM" or "09:30", as the user's clock is set. */
    fun time(minute: Int, hour24: Boolean): String {
        val h = minute / 60
        val m = minute % 60
        if (hour24) return "%02d:%02d".format(Locale.getDefault(), h, m)
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "hmma")
        return SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = UTC }
            .format(Date(h * HOUR_MS + m * MINUTE_MS))
    }

    /** An event's span, "Mon, 19 Oct, 9:00 – 10:00 AM", or the days of an all-day one. */
    fun range(context: Context, begin: Long, end: Long, allDay: Boolean, zone: TimeZone, hour24: Boolean): String {
        var flags = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_ABBREV_ALL
        if (!allDay) flags = flags or DateUtils.FORMAT_SHOW_TIME
        if (hour24) flags = flags or DateUtils.FORMAT_24HOUR
        val shownEnd = if (allDay) (end - 1).coerceAtLeast(begin) else end
        return DateUtils.formatDateRange(
            context, Formatter(StringBuilder(), Locale.getDefault()), begin, shownEnd, flags,
            if (allDay) "UTC" else zone.id,
        ).toString()
    }

    private val UTC: TimeZone = TimeZone.getTimeZone("UTC")
    private const val HOUR_MS = 3_600_000L
    private const val MINUTE_MS = 60_000L
}

@Composable
internal fun rangeText(begin: Long, end: Long, allDay: Boolean, zone: TimeZone, hour24: Boolean): String =
    CalendarText.range(LocalContext.current, begin, end, allDay, zone, hour24)
