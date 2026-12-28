package com.wasimaster.wmkeyboard.ime.ui

import com.wasimaster.wmkeyboard.core.prediction.PunctuationModel
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.SmartPunctuation
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.PressGestureScope
import androidx.compose.foundation.gestures.detectTapGestures
import com.wasimaster.wmkeyboard.core.settings.BackspaceSwipeUnit
import com.wasimaster.wmkeyboard.core.settings.TextEditAction
import androidx.compose.ui.composed
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.Backspace
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.Undo
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Check
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Cloud
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.KeyboardDoubleArrowDown
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FileDownload
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Keyboard
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Mic
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Settings
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.SpaceBar
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.script.LanguageRegistry
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.ime.CaptureVoiceAction
import com.wasimaster.wmkeyboard.ime.EnterAction
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.core.settings.VoiceBarSettings
import com.wasimaster.wmkeyboard.core.settings.dictationLanguages
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.VoiceBarAction
import com.wasimaster.wmkeyboard.ime.VoiceModelState
import com.wasimaster.wmkeyboard.ime.VoiceStatus
import com.wasimaster.wmkeyboard.ime.VoiceUi
import com.wasimaster.wmkeyboard.ime.clipBased
import com.wasimaster.wmkeyboard.core.layout.Key
import com.wasimaster.wmkeyboard.core.layout.KeyAction
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * What every surface says while the words are on their way with the mic shut:
 * a clip being transcribed, or a phrase with the AI tool being tidied (#499).
 */
internal fun VoiceUi.transcribingLabelRes(): Int =
    if (tidying) R.string.ime_voice_status_tidying else R.string.ime_voice_status_transcribing

/**
 * Whether the compact bar's microphone, and type while you speak's mic button,
 * go at the far end of the strip ([VoiceBarSettings.stripMicRight], #1623).
 * The setting means the right edge, which is already the start of a strip
 * that runs right to left.
 */
@Composable
internal fun voiceMicAtEnd(state: KeyboardUiState): Boolean =
    state.settings.voiceBar.stripMicRight && LocalLayoutDirection.current == LayoutDirection.Ltr

/**
 * The line a keyboard-owned field's strip shows while a dictation into it
 * runs or has something to say (#353, see `fieldVoiceSpeaks`): the compact
 * bar's own wording, its one action where there is one, and a close button.
 * While it listens, a tap anywhere on the line that is not a button finishes
 * the phrase, as on the bar.
 */
@Composable
internal fun RowScope.FieldVoiceStatus(voice: VoiceUi, onAction: (CaptureVoiceAction) -> Unit) {
    val kb = LocalKbTheme.current
    val feedback = LocalKeyPressFeedback.current
    val listening = voice.status == VoiceStatus.LISTENING
    val stopAnywhere by rememberUpdatedState(listening)
    val act by rememberUpdatedState(onAction)
    val listeningLabel = stringResource(R.string.ime_voice_status_listening)
    val statusText = when {
        voice.status == VoiceStatus.NEED_PERMISSION -> stringResource(R.string.ime_voice_strip_permission)
        voice.status == VoiceStatus.UNAVAILABLE -> stringResource(R.string.ime_voice_strip_unavailable)
        voice.status == VoiceStatus.MIC_BLOCKED -> stringResource(R.string.ime_voice_strip_mic_blocked)
        voice.whisperNeedsModel -> stringResource(R.string.ime_voice_strip_no_model)
        voice.serverNeedsSetup -> stringResource(R.string.ime_voice_strip_no_server)
        listening && voice.clipBased && voice.secondsLeft > 0 ->
            pluralStringResource(R.plurals.ime_voice_status_stops_in, voice.secondsLeft, voice.secondsLeft)
        listening && voice.clipBased && voice.partial.isEmpty() ->
            stringResource(R.string.ime_voice_strip_listening_hint)
        listening -> voiceLineTail(voice.partial).ifEmpty { listeningLabel }
        voice.status == VoiceStatus.TRANSCRIBING ->
            voiceLineTail(voice.partial).ifEmpty { stringResource(voice.transcribingLabelRes()) }
        voice.status == VoiceStatus.FINISHING -> voice.partial.ifEmpty { "…" }
        voice.status == VoiceStatus.ERROR -> voice.errorMessage ?: stringResource(R.string.ime_voice_status_error)
        else -> ""
    }
    Text(
        statusText,
        color = if (voice.partial.isNotEmpty()) kb.toolbarIcon else kb.secondaryText,
        fontSize = 13.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { if (stopAnywhere) act(CaptureVoiceAction.TOGGLE) })
            }
            .wrapContentHeight(Alignment.CenterVertically)
            .padding(horizontal = 8.dp),
    )
    val action = when {
        voice.status == VoiceStatus.NEED_PERMISSION ->
            stringResource(R.string.ime_voice_strip_allow_action) to CaptureVoiceAction.PERMISSION
        voice.whisperNeedsModel || voice.serverNeedsSetup ->
            stringResource(R.string.ime_voice_strip_settings_action) to CaptureVoiceAction.SETTINGS
        else -> null
    }
    if (action != null) {
        Text(
            action.first,
            color = kb.toolCircleActiveIcon,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(RoundedCornerShape(kb.toolRadiusDp.dp))
                .background(kb.toolCircleActive)
                .clickable {
                    feedback()
                    onAction(action.second)
                }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
    IconHint(stringResource(R.string.ime_voice_strip_close_desc)) {
        Icon(
            Icons.Outlined.Close,
            contentDescription = stringResource(R.string.ime_voice_strip_close_desc),
            tint = kb.toolbarIcon,
            modifier = Modifier
                .clip(RoundedCornerShape(kb.toolRadiusDp.dp))
                .clickable { onAction(CaptureVoiceAction.CLOSE) }
                .padding(6.dp)
                .size(20.dp),
        )
    }
}

/**
 * The end of [text], for a status line one line tall: a transcription that
 * decodes as it goes (#440) grows at its end, so that is the part to keep in
 * view, with an ellipsis for what scrolled off the front.
 */
internal fun voiceLineTail(text: String, max: Int = 48): String {
    if (text.length <= max) return text
    val tail = text.takeLast(max)
    // Start on a word where one starts close by, rather than mid-word.
    val space = tail.indexOf(' ')
    return "…" + if (space in 0 until max / 3) tail.substring(space + 1) else tail
}
