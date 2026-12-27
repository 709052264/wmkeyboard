package com.wasimaster.wmkeyboard.app.send

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.app.ActionRow
import com.wasimaster.wmkeyboard.app.BannerTone
import com.wasimaster.wmkeyboard.app.ChoiceSetting
import com.wasimaster.wmkeyboard.app.LiveSettings
import com.wasimaster.wmkeyboard.app.NavRow
import com.wasimaster.wmkeyboard.app.PermissionDisclosures
import com.wasimaster.wmkeyboard.app.SettingLevel
import com.wasimaster.wmkeyboard.app.SettingsGroup
import com.wasimaster.wmkeyboard.app.StateBanner
import com.wasimaster.wmkeyboard.app.SwipeAction
import com.wasimaster.wmkeyboard.app.SwipeActionsRow
import com.wasimaster.wmkeyboard.app.TextFieldSetting
import com.wasimaster.wmkeyboard.core.send.PairDropClient
import com.wasimaster.wmkeyboard.app.ToggleSetting
import com.wasimaster.wmkeyboard.app.deleteSwipeAction
import com.wasimaster.wmkeyboard.app.rememberDisclosedPermissionRequest
import com.wasimaster.wmkeyboard.app.toolRoute
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.OpenInNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentCopy
import com.wasimaster.wmkeyboard.core.net.InternetGate
import com.wasimaster.wmkeyboard.core.net.NetLogInterceptor
import com.wasimaster.wmkeyboard.core.netlog.NetSource
import com.wasimaster.wmkeyboard.core.send.SendClient
import com.wasimaster.wmkeyboard.core.send.SendError
import com.wasimaster.wmkeyboard.core.send.SendException
import com.wasimaster.wmkeyboard.core.send.SendInfo
import com.wasimaster.wmkeyboard.core.send.SendInstance
import com.wasimaster.wmkeyboard.core.send.SendInstances
import com.wasimaster.wmkeyboard.core.send.SendServerConfig
import com.wasimaster.wmkeyboard.core.send.SendStore
import com.wasimaster.wmkeyboard.core.send.SendUpload
import com.wasimaster.wmkeyboard.core.settings.SendAfterUpload
import com.wasimaster.wmkeyboard.core.settings.SendPasswordMode
import com.wasimaster.wmkeyboard.core.settings.SendSettings
import com.wasimaster.wmkeyboard.core.settings.SettingsDefaults
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import com.wasimaster.wmkeyboard.core.settings.ToolbarTool
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.send.DirectWifi
import com.wasimaster.wmkeyboard.ime.send.copySendLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

/** One client for the settings screens' probes and owner calls, logged as the tool's traffic. */
private fun sendClient(): SendClient = SendClient(
    OkHttpClient.Builder()
        .addInterceptor(InternetGate)
        .addNetworkInterceptor(NetLogInterceptor(NetSource.SEND))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build(),
)

@Composable
private fun InstanceRow(
    instance: SendInstance,
    selected: Boolean,
    config: SendServerConfig?,
    checking: Boolean,
    probed: Boolean,
    onSelect: () -> Unit,
    onProbe: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val maxBytes = config?.maxFileSize ?: instance.maxBytes
    val maxDays = config?.let { (it.maxExpireSeconds / 86_400).toInt() } ?: instance.maxDays
    val maxDownloads = config?.maxDownloads ?: instance.maxDownloads
    val meta = buildList {
        if (maxBytes > 0) add(Formatter.formatShortFileSize(context, maxBytes))
        if (maxDays > 0) add(pluralStringResource(R.plurals.send_days, maxDays, maxDays))
        if (maxDownloads > 0) add(pluralStringResource(R.plurals.send_downloads_n, maxDownloads, maxDownloads))
        if (instance.country.isNotEmpty()) add(instance.country)
        if (instance.reference) add(stringResource(R.string.send_instance_reference))
    }.joinToString(" · ")
    val state = when {
        checking -> stringResource(R.string.send_instance_checking)
        probed && config == null -> stringResource(R.string.send_instance_unreachable)
        probed -> stringResource(R.string.send_instance_ok)
        else -> ""
    }
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onSelect)
        Column(Modifier.weight(1f)) {
            Text(instance.host, style = MaterialTheme.typography.bodyLarge)
            if (meta.isNotEmpty()) Text(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (state.isNotEmpty()) {
                Text(
                    state,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (probed && config == null && !checking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!probed && !checking) TextButton(onClick = onProbe) { Text(stringResource(R.string.send_instance_check)) }
        trailing()
    }
}

/** "2 days", "3 hr", "5 min": the largest unit that is not zero. */
internal fun shortDuration(context: Context, seconds: Long): String {
    val format = android.icu.text.MeasureFormat.getInstance(
        context.resources.configuration.locales[0],
        android.icu.text.MeasureFormat.FormatWidth.SHORT,
    )
    val (value, unit) = when {
        seconds >= 2 * 86_400 -> seconds / 86_400 to android.icu.util.MeasureUnit.DAY
        seconds >= 3_600 -> seconds / 3_600 to android.icu.util.MeasureUnit.HOUR
        seconds >= 60 -> seconds / 60 to android.icu.util.MeasureUnit.MINUTE
        else -> seconds.coerceAtLeast(0) to android.icu.util.MeasureUnit.SECOND
    }
    return format.format(android.icu.util.Measure(value, unit))
}
