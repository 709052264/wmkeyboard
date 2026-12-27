package com.wasimaster.wmkeyboard.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.script.LanguageDef
import com.wasimaster.wmkeyboard.core.script.LanguageRegistry
import com.wasimaster.wmkeyboard.core.script.RomanizedSpeech
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import com.wasimaster.wmkeyboard.core.settings.VoiceChoiceRef
import com.wasimaster.wmkeyboard.core.settings.isWhisperEnabled
import com.wasimaster.wmkeyboard.core.settings.geminiVoice
import com.wasimaster.wmkeyboard.core.settings.serverFor
import com.wasimaster.wmkeyboard.core.voice.VoiceChoice
import com.wasimaster.wmkeyboard.core.voice.VoiceChoices
import com.wasimaster.wmkeyboard.core.voice.executorch.EtCatalog
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperCatalog
import kotlinx.coroutines.launch

/**
 * [languages] as dictation hears them: Hinglish as Hindi, Banglish as Bangla
 * (#948), each once. The keyboard looks a language's engine, model and server
 * up under the spoken language, so a screen that listed `hi_rom` stored a
 * choice nothing read, and offered a Hinglish-only user no Hindi models at all
 * (Telegram 6331).
 */
internal fun voiceLanguages(languages: List<LanguageDef>): List<LanguageDef> =
    languages.map { language -> RomanizedSpeech.spokenAs(language.id)?.let(LanguageRegistry::byId) ?: language }
        .distinctBy { it.id }

