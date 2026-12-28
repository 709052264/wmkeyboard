package com.wasimaster.wmkeyboard.ime.ui.remote

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.icons.IconSlots
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.ArrowBack
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.Input
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowLeft
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowRight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Home
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.KeyboardArrowDown
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.KeyboardArrowUp
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Menu
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PowerSettingsNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Remove
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Tv
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.VolumeOff
import com.wasimaster.wmkeyboard.core.settings.ToolbarTool
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.remote.IrButton
import com.wasimaster.wmkeyboard.ime.remote.RemoteAction
import com.wasimaster.wmkeyboard.ime.remote.RemoteCallbacks
import com.wasimaster.wmkeyboard.ime.remote.RemoteKey
import com.wasimaster.wmkeyboard.ime.remote.RemoteStatus
import com.wasimaster.wmkeyboard.ime.remote.RemoteUi
import com.wasimaster.wmkeyboard.ime.ui.FullBleedTool
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.ToolCircle
import com.wasimaster.wmkeyboard.ime.ui.ToolPanelChip
import com.wasimaster.wmkeyboard.ime.ui.clock.EmptyState
import com.wasimaster.wmkeyboard.ime.ui.clock.PillButton
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderChips
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
private fun RowScope.Header(ui: RemoteUi, act: (RemoteAction) -> Unit) {
    PanelHeaderChips {
        ui.devices.forEach { device ->
            ToolPanelChip(device.name, selected = device.id == ui.current?.id) { act(RemoteAction.Select(device.id)) }
        }
    }
    ToolCircle(
        slot = IconSlots.forTool(ToolbarTool.SETTINGS),
        description = stringResource(R.string.ime_remote_settings_desc),
        active = false,
    ) { act(RemoteAction.OpenSettings) }
}

/** A line over the pad while the remote is not simply ready, with the one thing to do about it. */
@Composable
private fun StatusLine(status: RemoteStatus, name: String, act: (RemoteAction) -> Unit) {
    val kb = LocalKbTheme.current
    val text = when (status) {
        RemoteStatus.READY -> return
        RemoteStatus.CONNECTING -> stringResource(R.string.ime_remote_connecting, name)
        RemoteStatus.UNREACHABLE -> stringResource(R.string.ime_remote_unreachable, name)
        RemoteStatus.NOT_PAIRED -> stringResource(R.string.ime_remote_not_paired, name)
        RemoteStatus.BLOCKED -> stringResource(R.string.ime_remote_blocked)
        RemoteStatus.NO_EMITTER -> stringResource(R.string.ime_remote_no_emitter)
        RemoteStatus.OFFLINE_BUILD -> stringResource(R.string.ime_remote_offline_build)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text,
            color = kb.secondaryText,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        when (status) {
            RemoteStatus.UNREACHABLE, RemoteStatus.BLOCKED -> ToolPanelChip(stringResource(R.string.ime_remote_retry)) { act(RemoteAction.Retry) }
            RemoteStatus.NOT_PAIRED -> ToolPanelChip(stringResource(R.string.ime_remote_pair)) { act(RemoteAction.OpenSettings) }
            else -> Unit
        }
    }
}

private const val DISABLED_ALPHA = 0.35f
