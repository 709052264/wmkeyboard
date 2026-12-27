package com.wasimaster.wmkeyboard.app

import com.wasimaster.wmkeyboard.core.netlog.OfflineBuild
import com.wasimaster.wmkeyboard.core.netlog.InternetPermission
import android.content.Context
import android.text.format.Formatter
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Delete
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.app.modules.offersGithubBuild
import com.wasimaster.wmkeyboard.app.modules.openGithubReleases
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.safeString
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.script.LanguageDef
import com.wasimaster.wmkeyboard.core.settings.MeteredDecision
import com.wasimaster.wmkeyboard.core.settings.SettingsDefaults
import com.wasimaster.wmkeyboard.core.modules.FeatureModules
import com.wasimaster.wmkeyboard.core.modules.ModuleGate
import com.wasimaster.wmkeyboard.core.modules.ModuleState
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import com.wasimaster.wmkeyboard.core.voice.sherpa.SherpaNative
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperCatalog
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperCompute
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperCppGpu
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperCustomModels
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperDownloadManager
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperDownloadManager.DownloadStatus
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperEngine
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperLanguages
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperModel
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperNpu
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperSize
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperStore
import com.wasimaster.wmkeyboard.voice.R as VoiceR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AutoMode
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Memory
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Speed
import com.wasimaster.wmkeyboard.core.ui.ScrollRail
import com.wasimaster.wmkeyboard.core.ui.rememberScrollRailState

/**
 * A native library part's own download, on a build that fetches it rather than
 * carrying it: [gate] is `:feature:speech` (whisper.cpp and Whistle) by
 * default, or `:feature:executorch` (the ExecuTorch runtime) for Asr4All,
 * Parakeet, Moonshine and the FUTO Swipe glide engine. Nothing where the
 * libraries are in the APK. Asks the way the interpreter's banner does.
 * [gateId] is [gate]'s id in `native/gates.json`, which names the files the
 * offline build's banner sends the user for.
 */
@Composable
internal fun SpeechModuleBanner(
    settings: LiveSettings,
    gate: ModuleGate = FeatureModules.speech,
    gateId: String = "speech",
) {
    val context = LocalContext.current
    val module by gate.state.collectAsState()
    if (module == ModuleState.Installed) return
    var metered by remember { mutableStateOf(false) }
    var blocked by remember { mutableStateOf(false) }
    WhisperModuleBanner(module, gateId) {
        when (downloadDecisionNow(context, settings.value)) {
            MeteredDecision.ALLOWED -> gate.requestInstall()
            MeteredDecision.ASK -> metered = true
            MeteredDecision.BLOCKED -> blocked = true
        }
    }
    if (metered) {
        MeteredDownloadDialog(
            detail = stringResource(R.string.models_whisper_module_metered_body),
            onConfirm = {
                metered = false
                gate.requestInstall()
            },
            onDismiss = { metered = false },
        )
    }
    if (blocked) MeteredBlockedDialog(onDismiss = { blocked = false })
}

/**
 * ONNX Runtime and the sherpa-onnx bridge (`:feature:onnx` on Play, the `onnx`
 * gate elsewhere), on an install that has not fetched them. Nothing where the
 * APK carries them. The same banner and questions as [SpeechModuleBanner].
 */
@Composable
internal fun OnnxModuleBanner(settings: LiveSettings) {
    val context = LocalContext.current
    val module by SherpaNative.moduleState.collectAsState()
    if (module == ModuleState.Installed) return
    var metered by remember { mutableStateOf(false) }
    var blocked by remember { mutableStateOf(false) }
    WhisperModuleBanner(module, "onnx") {
        when (downloadDecisionNow(context, settings.value)) {
            MeteredDecision.ALLOWED -> SherpaNative.requestModule()
            MeteredDecision.ASK -> metered = true
            MeteredDecision.BLOCKED -> blocked = true
        }
    }
    if (metered) {
        MeteredDownloadDialog(
            detail = stringResource(R.string.models_whisper_module_metered_body),
            onConfirm = {
                metered = false
                SherpaNative.requestModule()
            },
            onDismiss = { metered = false },
        )
    }
    if (blocked) MeteredBlockedDialog(onDismiss = { blocked = false })
}

/**
 * The interpreter's own download, on a Play install that has not fetched it.
 * Live state with the button that fixes it, the same shape as the translate
 * screen's module banner. [gateId] is the gate whose missing files the offline
 * build's banner lists: the library this banner is about, not always LiteRT
 * (#946).
 */
@Composable
private fun WhisperModuleBanner(module: ModuleState, gateId: String, onDownload: () -> Unit) {
    val context = LocalContext.current
    when (module) {
        is ModuleState.Installing -> StateBanner(
            if (module.totalBytes > 0L) {
                stringResource(
                    R.string.models_whisper_module_installing_sized_info,
                    Formatter.formatShortFileSize(context, module.bytes),
                    Formatter.formatShortFileSize(context, module.totalBytes),
                )
            } else {
                stringResource(R.string.models_whisper_module_installing_info)
            },
        )
        // F-Droid, before the user has opted in to library downloads: a
        // retry would only stop at the same place, so say where to turn it on.
        is ModuleState.Missing if module.consent != null -> NativeConsentBanner(module.consent.orEmpty(), gateId)
        // Play refusing the part for good (#1455): Retry would only repeat
        // the refusal, so the button opens the GitHub build's page instead.
        is ModuleState.Missing if offersGithubBuild(module) -> StateBanner(
            moduleFailedText(module, R.string.models_whisper_module_failed_info),
            action = stringResource(CommonR.string.common_module_failed_github_action),
            tone = BannerTone.WARNING,
            onAction = { openGithubReleases(context) },
        )
        is ModuleState.Missing -> StateBanner(
            if (module.failed) {
                moduleFailedText(module, R.string.models_whisper_module_failed_info)
            } else {
                stringResource(R.string.models_whisper_module_missing_info)
            },
            action = stringResource(
                if (module.failed) CommonR.string.common_retry else CommonR.string.common_download,
            ),
            tone = if (module.failed) BannerTone.WARNING else BannerTone.INFO,
            onAction = onDownload,
        )
        ModuleState.Installed -> Unit
    }
}
