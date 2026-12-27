package com.wasimaster.wmkeyboard.ime.ui

import android.graphics.BitmapFactory
import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.IconSlots
import com.wasimaster.wmkeyboard.core.ui.DisabledReason
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowLeft
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardArrowRight
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardReturn
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.VolumeOff
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.VolumeUp
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AttachFile
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Computer
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentPaste
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.KeyboardArrowDown
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.KeyboardArrowUp
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Laptop
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Phonelink
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Repeat
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.RepeatOne
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Shuffle
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Smartphone
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Tablet
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.TextFields
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.kdeconnect.KdeClick
import com.wasimaster.wmkeyboard.core.kdeconnect.KdeClipboardPause
import com.wasimaster.wmkeyboard.core.kdeconnect.KdeConnectEngine
import com.wasimaster.wmkeyboard.core.kdeconnect.KdeDevice
import com.wasimaster.wmkeyboard.core.kdeconnect.KdeDeviceType
import com.wasimaster.wmkeyboard.core.kdeconnect.KdeLoop
import com.wasimaster.wmkeyboard.core.kdeconnect.KdeMediaAction
import com.wasimaster.wmkeyboard.core.kdeconnect.KdePairFailure
import com.wasimaster.wmkeyboard.core.kdeconnect.KdePairState
import com.wasimaster.wmkeyboard.core.kdeconnect.KdePlayer
import com.wasimaster.wmkeyboard.core.kdeconnect.KdeSpecialKey
import com.wasimaster.wmkeyboard.core.kdeconnect.KdeState
import com.wasimaster.wmkeyboard.core.kdeconnect.KdeTransfer
import com.wasimaster.wmkeyboard.core.kdeconnect.KdeTransferState
import com.wasimaster.wmkeyboard.core.media.MediaSnapshot
import com.wasimaster.wmkeyboard.core.netlog.InternetPermission
import com.wasimaster.wmkeyboard.core.netlog.OfflineBuild
import com.wasimaster.wmkeyboard.core.settings.ToolbarTool
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KdeAction
import com.wasimaster.wmkeyboard.ime.KdeModKey
import com.wasimaster.wmkeyboard.ime.KdeTab
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.kdeconnect.KdeConnectHub
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderGap
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelMetrics
import com.wasimaster.wmkeyboard.ime.ui.kit.panelFieldBox
import com.wasimaster.wmkeyboard.ime.ui.kit.panelTabHeight
import kotlinx.coroutines.delay

/** How tall the panel stays while the key rows are up under it, typing on the computer. */
internal val KdeTypingCompactHeight = 168.dp

/**
 * Material's bodyLarge, which every `Text` in the keyboard inherits, sets a
 * 24 sp line height: a 10–12 sp line then sits in a box twice its size, so
 * wrapped hints spread apart and a button grows to 40 dp around one line.
 */
@Composable
private fun CompactLines(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(lineHeight = TextUnit.Unspecified), content = content)
}

/**
 * The whole header after the back button: the tool's name, the device chip
 * (opens the list) and settings. The panel passes no title of its own so the
 * name lives here, where the chip can be the one that gives way: a long
 * computer name ellipsizes before it pushes the settings button off the row.
 */
@Composable
internal fun RowScope.KdeHeaderActions(state: KeyboardUiState, onKde: (KdeAction) -> Unit) = CompactLines {
    val kb = LocalKbTheme.current
    val hub by KdeConnectHub.state.collectAsState()
    val enabled = state.settings.kdeConnect.enabled
    val device = hub.device(state.kde.deviceId)?.takeIf { it.paired && it.reachable } ?: hub.connected.firstOrNull()
    Text(
        stringResource(R.string.ime_tool_kde_connect),
        color = kb.secondaryText,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = PanelMetrics.TitleInset),
    )
    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
        if (enabled && (device != null || hub.devices.isNotEmpty())) {
            DeviceChip(kb, state, device, onKde)
        }
    }
    PanelHeaderGap()
    ToolCircle(
        slot = IconSlots.forTool(ToolbarTool.SETTINGS),
        description = stringResource(R.string.ime_kde_settings),
        active = false,
    ) { onKde(KdeAction.OpenSettings) }
}

@Composable
private fun DeviceChip(kb: KbTheme, state: KeyboardUiState, device: KdeDevice?, onKde: (KdeAction) -> Unit) {
    Row(
        modifier = Modifier
            .clip(kb.chipShape())
            .frostGlass(kb, kb.chipShape(), FrostSurface.CHIPS)
            .background(if (state.kde.showDevices) kb.chipActive else kb.chip)
            .chipBorder(kb, kb.chipShape())
            .clickable { onKde(KdeAction.ShowDevices(!state.kde.showDevices)) }
            .heightIn(min = panelTabHeight())
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = if (state.kde.showDevices) kb.chipActiveText else kb.chipText
        Box(
            Modifier.size(7.dp).clip(CircleShape)
                .background(if (device != null) ConnectedGreen else kb.secondaryText),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            device?.name ?: stringResource(R.string.ime_kde_devices),
            color = tint, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        device?.battery?.let { battery ->
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.ime_kde_battery, battery.charge),
                color = tint.copy(alpha = 0.75f), fontSize = 11.sp, maxLines = 1,
            )
        }
    }
}

// ---- off ----

// ---- devices ----

// ---- connected ----

/** One line of feedback that fades by itself. */
@Composable
private fun Notice(kb: KbTheme, state: KeyboardUiState) {
    val text = state.kde.notice
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(state.kde.noticeAtMs) {
        shown = text.isNotEmpty() && SystemClock.uptimeMillis() - state.kde.noticeAtMs < NOTICE_MS
        if (shown) {
            delay(NOTICE_MS)
            shown = false
        }
    }
    if (shown) {
        Text(
            text, color = kb.accent, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
        )
    }
}

// ---- input ----

// ---- media ----

@Composable
private fun MediaTab(kb: KbTheme, device: KdeDevice, engine: KdeConnectEngine) {
    val mpris = device.mpris
    val player = mpris.current
    Column(Modifier.fillMaxSize()) {
        if (mpris.players.size > 1) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (name in mpris.players) {
                    ToolPanelChip(name, selected = name == mpris.selected) { engine.mpris.select(device.id, name) }
                }
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            if (player == null && !device.canMedia) {
                // The tab is here for the volume alone: KDE Connect on macOS has no player plugin.
                CenterNotice(kb, Icons.Outlined.Computer, stringResource(R.string.ime_kde_media_unsupported_title), stringResource(R.string.ime_kde_media_unsupported_body))
            } else if (player == null) {
                CenterNotice(kb, Icons.Outlined.Computer, stringResource(R.string.ime_kde_media_empty_title), stringResource(R.string.ime_kde_media_empty_body))
            } else {
                val art = remember(player.albumArtUrl, mpris.artRevision) {
                    engine.mpris.art(player.albumArtUrl)?.let(::decodeAlbumArt)
                }
                val snapshot = remember(player, art) { player.toSnapshot(device.name, art) }
                NowPlaying(
                    kb, snapshot,
                    onPlayPause = { engine.mpris.action(device.id, player.name, KdeMediaAction.PLAY_PAUSE) },
                    onNext = { engine.mpris.action(device.id, player.name, KdeMediaAction.NEXT) },
                    onPrevious = { engine.mpris.action(device.id, player.name, KdeMediaAction.PREVIOUS) },
                    onSeek = { engine.mpris.seekTo(device.id, player.name, it) },
                )
            }
        }
        Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
            if (player?.shuffle != null) {
                SmallToggle(kb, Icons.Outlined.Shuffle, stringResource(R.string.ime_kde_shuffle), on = player.shuffle == true) {
                    engine.mpris.setShuffle(device.id, player.name, player.shuffle != true)
                }
                Spacer(Modifier.width(4.dp))
            }
            if (player?.loop != null) {
                SmallToggle(
                    kb, if (player.loop == KdeLoop.TRACK) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat,
                    stringResource(R.string.ime_kde_loop), on = player.loop != KdeLoop.NONE,
                ) {
                    val next = when (player.loop) {
                        KdeLoop.NONE -> KdeLoop.PLAYLIST
                        KdeLoop.PLAYLIST -> KdeLoop.TRACK
                        else -> KdeLoop.NONE
                    }
                    engine.mpris.setLoop(device.id, player.name, next)
                }
                Spacer(Modifier.width(8.dp))
            }
            // The computer's own output if it has told us about one; else the player's volume.
            val sink = device.volume.sinks.firstOrNull { it.isDefault } ?: device.volume.sinks.firstOrNull()
            when {
                sink != null -> {
                    SmallToggle(
                        kb, if (sink.muted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                        stringResource(if (sink.muted) R.string.ime_kde_volume_unmute else R.string.ime_kde_volume_mute), on = sink.muted,
                    ) { engine.volume.setMuted(device.id, sink.name, !sink.muted) }
                    VolumeSlider(kb, sink.fraction.coerceIn(0f, 1f), Modifier.weight(1f)) { engine.volume.setVolume(device.id, sink.name, it) }
                }
                player != null && player.volume >= 0 -> {
                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, null, tint = kb.secondaryText, modifier = Modifier.size(18.dp))
                    VolumeSlider(kb, player.volume / 100f, Modifier.weight(1f)) { engine.mpris.setVolume(device.id, player.name, (it * 100).toInt()) }
                }
                else -> Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun VolumeSlider(kb: KbTheme, value: Float, modifier: Modifier, onChange: (Float) -> Unit) {
    // Dragged locally and sent as it moves; the computer's echo would otherwise
    // fight the thumb on every step.
    var dragging by remember { mutableStateOf(false) }
    var local by remember { mutableFloatStateOf(value) }
    Slider(
        value = if (dragging) local else value,
        onValueChange = {
            dragging = true
            local = it
            onChange(it)
        },
        onValueChangeFinished = { dragging = false },
        colors = SliderDefaults.colors(thumbColor = kb.accent, activeTrackColor = kb.accent, inactiveTrackColor = kb.divider),
        modifier = modifier.height(24.dp).padding(horizontal = 6.dp),
    )
}

private fun KdePlayer.toSnapshot(deviceName: String, art: android.graphics.Bitmap?): MediaSnapshot {
    // The panel extrapolates against elapsedRealtime; the engine stamps wall time.
    val age = (System.currentTimeMillis() - positionAtMs).coerceAtLeast(0)
    return MediaSnapshot(
        title = title,
        artist = artist,
        album = album,
        packageName = "",
        appLabel = "$name · $deviceName",
        art = art,
        playing = playing,
        positionMs = positionMs,
        durationMs = lengthMs.coerceAtLeast(0),
        positionUpdateTimeMs = SystemClock.elapsedRealtime() - age,
        speed = 1f,
        canNext = canNext,
        canPrev = canPrevious,
        canSeek = canSeek && lengthMs > 0,
    )
}

// ---- send ----

@Composable
private fun TransferRow(kb: KbTheme, t: KdeTransfer, engine: KdeConnectEngine, onKde: (KdeAction) -> Unit) {
    val active = t.state == KdeTransferState.RUNNING || t.state == KdeTransferState.WAITING
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(kb.keyRadiusDp.dp)).background(kb.chip.copy(alpha = kb.chip.alpha * 0.6f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t.fileName, color = kb.chipText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    stringResource(
                        when (t.state) {
                            KdeTransferState.WAITING -> R.string.ime_kde_transfer_waiting
                            KdeTransferState.RUNNING -> if (t.outgoing) R.string.ime_kde_transfer_sending else R.string.ime_kde_transfer_receiving
                            KdeTransferState.DONE -> if (t.outgoing) R.string.ime_kde_transfer_done_sent else R.string.ime_kde_transfer_done_received
                            KdeTransferState.FAILED -> R.string.ime_kde_transfer_failed
                            KdeTransferState.CANCELLED -> R.string.ime_kde_transfer_cancelled
                        },
                    ),
                    color = if (t.state == KdeTransferState.FAILED) FailedRed else kb.secondaryText, fontSize = 11.sp,
                )
            }
            when {
                active -> ToolPanelChip(stringResource(R.string.ime_kde_transfer_cancel)) { engine.share.cancel(t.id) }
                !t.outgoing && t.state == KdeTransferState.DONE && t.location.isNotEmpty() ->
                    ToolPanelChip(stringResource(R.string.ime_kde_transfer_open), selected = true) { onKde(KdeAction.Open(t.location, t.fileName)) }
            }
        }
        if (t.state == KdeTransferState.RUNNING) {
            Spacer(Modifier.height(4.dp))
            if (t.size > 0) {
                LinearProgressIndicator(
                    progress = { (t.done.toFloat() / t.size).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape), color = kb.accent, trackColor = kb.divider,
                )
            } else {
                LinearProgressIndicator(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape), color = kb.accent, trackColor = kb.divider)
            }
        }
    }
}

// ---- run ----

// ---- slides ----

// ---- device ----

@Composable
private fun formatTime(ms: Long): String {
    val context = androidx.compose.ui.platform.LocalContext.current
    return android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(ms))
}

// ---- small parts ----

@Composable
private fun SmallToggle(kb: KbTheme, icon: ImageVector, description: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(28.dp).clip(CircleShape).background(if (on) kb.accent else kb.toolCircle).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = if (on) maxContrastOn(kb.accent) else kb.toolbarIcon, modifier = Modifier.size(16.dp)) }
}

@Composable
private fun SectionLabel(kb: KbTheme, text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), color = kb.secondaryText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = modifier.padding(start = 4.dp, top = 2.dp))
}

@Composable
private fun CenterNotice(kb: KbTheme, icon: ImageVector, title: String, body: String) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, tint = kb.secondaryText, modifier = Modifier.size(30.dp))
        Spacer(Modifier.height(6.dp))
        Text(title, color = kb.suggestionText, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        if (body.isNotEmpty()) Text(body, color = kb.secondaryText, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 20.dp))
    }
}

/** A sweep, so "looking" looks like looking. Still under reduce-motion. */
@Composable
private fun Radar(kb: KbTheme, modifier: Modifier, animate: Boolean) {
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "kde-radar")
        transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1_600, easing = LinearEasing), RepeatMode.Restart), label = "kde-radar-phase").value
    } else {
        0.6f
    }
    val color = kb.accent
    Box(
        modifier.drawBehind {
            val r = size.minDimension / 2
            drawCircle(color.copy(alpha = 0.9f), r * 0.22f)
            drawCircle(color.copy(alpha = (1f - phase) * 0.8f), r * (0.3f + 0.7f * phase), style = Stroke(width = r * 0.14f))
        },
    )
}

private fun deviceIcon(type: KdeDeviceType): ImageVector = when (type) {
    KdeDeviceType.DESKTOP -> Icons.Outlined.Computer
    KdeDeviceType.LAPTOP -> Icons.Outlined.Laptop
    KdeDeviceType.PHONE -> Icons.Outlined.Smartphone
    KdeDeviceType.TABLET -> Icons.Outlined.Tablet
    KdeDeviceType.TV -> Icons.Outlined.Tv
}

private fun tabLabel(tab: KdeTab): Int = when (tab) {
    KdeTab.INPUT -> R.string.ime_kde_tab_input
    KdeTab.MEDIA -> R.string.ime_kde_tab_media
    KdeTab.SEND -> R.string.ime_kde_tab_send
    KdeTab.RUN -> R.string.ime_kde_tab_run
    KdeTab.SLIDES -> R.string.ime_kde_tab_slides
    KdeTab.DEVICE -> R.string.ime_kde_tab_device
}

private fun failureText(failure: KdePairFailure): Int = when (failure) {
    KdePairFailure.TIMED_OUT -> R.string.ime_kde_pair_failed_timeout
    KdePairFailure.REJECTED -> R.string.ime_kde_pair_failed_rejected
    KdePairFailure.CLOCKS_DISAGREE -> R.string.ime_kde_pair_failed_clock
    KdePairFailure.DISCONNECTED -> R.string.ime_kde_pair_failed_lost
    KdePairFailure.NOT_REACHABLE -> R.string.ime_kde_pair_failed_unreachable
}

private val ConnectedGreen = Color(0xFF43A047)
private val FailedRed = Color(0xFFE53935)
private const val NOTICE_MS = 3_500L

/** Longest edge album art is decoded at. A panel never draws one bigger. */
private const val ALBUM_ART_MAX_PX = 512

/**
 * Album art from the paired computer, sampled down on the way in.
 *
 * The bytes come off another machine and are allowed to be up to six megabytes
 * of compressed image (`MprisPlugin.MAX_ART_BYTES`). Decoding that whole is
 * `width * height * 4` — tens of megabytes, and for a large cover hundreds —
 * inside the keyboard's process, to draw a square a couple of hundred dp wide.
 * The sample stops while the long edge still covers [ALBUM_ART_MAX_PX], so
 * nothing visible changes.
 */
private fun decodeAlbumArt(bytes: ByteArray): android.graphics.Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    val longest = maxOf(bounds.outWidth, bounds.outHeight)
    if (longest <= 0) return@runCatching null
    var sample = 1
    while (longest / (sample * 2) >= ALBUM_ART_MAX_PX) sample *= 2
    BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size,
        BitmapFactory.Options().apply { inSampleSize = sample },
    )
}.getOrNull()
