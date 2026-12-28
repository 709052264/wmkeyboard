package com.wasimaster.wmkeyboard.app

import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.AppToast as Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AutoMode
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Delete
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FileOpen
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.GraphicEq
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.VolumeUp
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Waves
import com.wasimaster.wmkeyboard.core.settings.SettingsDefaults
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import com.wasimaster.wmkeyboard.core.settings.VoiceBarSettings
import com.wasimaster.wmkeyboard.core.voice.asr4all.Asr4AllEngine
import com.wasimaster.wmkeyboard.core.voice.sherpa.SherpaNative
import com.wasimaster.wmkeyboard.core.voice.vad.VadModels
import com.wasimaster.wmkeyboard.core.voice.vad.VoiceVad
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Asr4All's streaming tier (#1322): how far the model looks ahead before it
 * writes a word. The lowest latency is its default; a later tier shows its
 * first words seconds later and gets them right more often.
 */
@Composable
internal fun Asr4AllTierGroup(repository: SettingsRepository, settings: LiveSettings) {
    val scope = rememberCoroutineScope()
    val labels = listOf(
        R.string.voice_asr4all_tier_c16r4, R.string.voice_asr4all_tier_c32r8, R.string.voice_asr4all_tier_c64r16,
        R.string.voice_asr4all_tier_c128r24, R.string.voice_asr4all_tier_c256r32, R.string.voice_asr4all_tier_c512r8,
    ).map { stringResource(it) }
    SettingsGroup(stringResource(R.string.voice_asr4all_tier_group)) {
        item {
            ChoiceSetting(
                R.string.voice_asr4all_tier_title,
                subtitle = stringResource(R.string.voice_asr4all_tier_subtitle),
                info = stringResource(R.string.voice_asr4all_tier_info),
                options = listOf("" to stringResource(R.string.voice_asr4all_tier_default)) + Asr4AllEngine.TIERS.zip(labels),
                selected = settings.watch { it.whisper.asr4allTier }.takeIf { it in Asr4AllEngine.TIERS }.orEmpty(),
                default = SettingsDefaults.whisper.asr4allTier,
            ) { scope.launch { repository.setVoiceAsr4AllTier(it) } }
        }
    }
}

/**
 * Parakeet Ultra's own voice-activity head (#1173), shown once Ultra is on
 * the device: with it, a dictation that reaches the model's 50 seconds is cut
 * at its last pause and goes on, instead of the rest being dropped.
 */
@Composable
internal fun ParakeetUltraHeadGroup(settings: LiveSettings) {
    val filesDir = LocalContext.current.filesDir
    val ultra = remember(filesDir) {
        com.wasimaster.wmkeyboard.core.voice.executorch.EtCatalog.byId(
            com.wasimaster.wmkeyboard.core.voice.parakeet.ParakeetEngine.ULTRA_ID,
        )?.let { com.wasimaster.wmkeyboard.core.voice.executorch.EtStore.isDownloaded(filesDir, it) } == true
    }
    if (!ultra) return
    SettingsGroup(
        stringResource(R.string.voice_parakeet_long_group),
        info = stringResource(R.string.voice_parakeet_long_info),
    ) {
        item {
            VadDownloadRow(
                settings,
                VadModels.ULTRA_HEAD,
                stringResource(R.string.voice_parakeet_head_title),
                stringResource(R.string.voice_parakeet_head_missing, formatBytes(VadModels.ULTRA_HEAD.bytes)),
            )
        }
    }
}

/** One detector's download: fetch, progress, delete. */
@Composable
private fun VadDownloadRow(settings: LiveSettings, download: VadModels.Download, title: String, missing: String) {
    val filesDir = LocalContext.current.filesDir
    val status by download.status.collectAsState()
    LaunchedEffect(download) { download.refresh(filesDir) }
    OnnxModelRow(
        settings = settings,
        title = title,
        status = status,
        ready = stringResource(R.string.voice_vad_model_ready, formatBytes(download.bytes)),
        missing = missing,
        bytes = download.bytes,
        onDownload = { download.download(filesDir) },
        onCancel = download::cancel,
        onDelete = { download.delete(filesDir) },
    )
}

