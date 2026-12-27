package com.wasimaster.wmkeyboard.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.tools.OutlookDay
import com.wasimaster.wmkeyboard.core.tools.OutlookHour
import com.wasimaster.wmkeyboard.core.tools.WeatherClient
import com.wasimaster.wmkeyboard.core.tools.WeatherInfo
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.R
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

private fun hourLabel(minuteOfDay: Int, hour24: Boolean): String {
    val h = minuteOfDay / 60
    return if (hour24) String.format(Locale.getDefault(), "%02d:00", h) else "${(h + 11) % 12 + 1} ${if (h < 12) "AM" else "PM"}"
}

/** "Tue 18" from `2026-11-18`, in the phone's language. */
private fun dayLabel(date: String): String = runCatching {
    val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date) ?: return date
    SimpleDateFormat("EEE d", Locale.getDefault()).format(parsed)
}.getOrDefault(date)

private const val MM_PER_INCH = 25.4
