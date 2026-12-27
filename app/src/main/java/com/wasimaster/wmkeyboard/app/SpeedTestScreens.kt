package com.wasimaster.wmkeyboard.app

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.providers.ProviderTool
import com.wasimaster.wmkeyboard.core.settings.MediaSendMode
import com.wasimaster.wmkeyboard.core.settings.ResolvedProvider
import com.wasimaster.wmkeyboard.core.settings.SettingsDefaults
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import com.wasimaster.wmkeyboard.core.tools.speedtest.LibreSpeedServers
import com.wasimaster.wmkeyboard.core.tools.speedtest.SpeedCardLayout
import com.wasimaster.wmkeyboard.core.tools.speedtest.SpeedCardSize
import com.wasimaster.wmkeyboard.core.tools.speedtest.SpeedCardStyle
import com.wasimaster.wmkeyboard.core.tools.speedtest.SpeedTestMath
import com.wasimaster.wmkeyboard.core.tools.speedtest.SpeedUnit
import com.wasimaster.wmkeyboard.core.ui.ScrollRail
import com.wasimaster.wmkeyboard.core.ui.rememberScrollRailState
import com.wasimaster.wmkeyboard.core.ui.stringResource
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A LibreSpeed row's own screen: a picker over the public list of volunteer
 * servers, so a server can be chosen by city instead of typed. Picking one
 * writes its address, name and paths onto the row's credential; the Setup
 * row above still takes a typed address for a server of the user's own.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
internal fun LibreSpeedServerSettings(repository: SettingsRepository, settings: LiveSettings, row: ResolvedProvider?) {
    val scope = rememberCoroutineScope()
    val credentialId = row?.credential?.id ?: return
    var picking by remember { mutableStateOf(false) }
    val current = row.customName.ifBlank { row.url }
    SettingsGroup(stringResource(R.string.tooldetail_speed_librespeed_group)) {
        item {
            NavRow(
                R.string.tooldetail_speed_librespeed_pick_title,
                subtitle = stringResource(R.string.tooldetail_speed_librespeed_pick_subtitle),
                value = current.takeIf { it.isNotBlank() },
            ) { picking = true }
        }
    }
    if (picking) {
        LibreSpeedPickerSheet(
            onPick = { entry ->
                picking = false
                scope.launch {
                    repository.updateProviderCredential(credentialId) { credential ->
                        credential.copy(
                            url = LibreSpeedServers.normaliseBase(entry.server),
                            name = entry.name,
                            extra = credential.extra + LibreSpeedServers.extrasOf(entry),
                        )
                    }
                }
            },
            onDismiss = { picking = false },
        )
    }
}

/** The public list, fetched when the sheet opens, with a filter box over it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibreSpeedPickerSheet(onPick: (LibreSpeedServers.Entry) -> Unit, onDismiss: () -> Unit) {
    val servers by produceState<List<LibreSpeedServers.Entry>?>(null) {
        value = withContext(Dispatchers.IO) { runCatching { LibreSpeedServers.fetch() }.getOrNull() ?: emptyList() }
    }
    var filter by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        ScrollRail(state = rememberScrollRailState(), fadeColor = BottomSheetDefaults.ContainerColor) {
            Text(
                stringResource(R.string.tooldetail_speed_librespeed_pick_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Text(
                stringResource(R.string.tooldetail_speed_librespeed_sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                singleLine = true,
                label = { Text(stringResource(R.string.tooldetail_speed_librespeed_filter)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
            )
            val list = servers
            when {
                list == null -> Text(
                    stringResource(R.string.tooldetail_speed_librespeed_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                )
                list.isEmpty() -> Text(
                    stringResource(R.string.tooldetail_speed_librespeed_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                )
                else -> {
                    val shown = list.filter { entry ->
                        filter.isBlank() || entry.name.contains(filter, ignoreCase = true) ||
                            entry.sponsorName.contains(filter, ignoreCase = true)
                    }
                    for (entry in shown) {
                        WmRow(
                            title = entry.name,
                            subtitle = listOf(entry.sponsorName, LibreSpeedServers.hostOf(entry.server))
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            onClick = { onPick(entry) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
