package com.wasimaster.wmkeyboard.ime.ui

import com.wasimaster.wmkeyboard.core.netlog.InternetPermission
import android.text.format.Formatter
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.VolumeUp
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ArrowDropDown
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AutoMode
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Cloud
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentPaste
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Download
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.DownloadDone
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PhoneAndroid
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.SwapHoriz
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.SwapVert
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.providers.ProviderTool
import com.wasimaster.wmkeyboard.core.settings.KeyboardSettings
import com.wasimaster.wmkeyboard.core.settings.TranslateEngine
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.tools.TranslateClient
import com.wasimaster.wmkeyboard.core.tools.TranslateProviders
import com.wasimaster.wmkeyboard.core.icons.IconSlots
import com.wasimaster.wmkeyboard.core.modules.ModuleFailure
import com.wasimaster.wmkeyboard.core.modules.ModuleState
import com.wasimaster.wmkeyboard.core.translate.OfflineModelState
import com.wasimaster.wmkeyboard.core.translate.OfflineTranslateLanguages
import com.wasimaster.wmkeyboard.core.translate.OfflineTranslation
import com.wasimaster.wmkeyboard.core.translate.TranslateModuleState
import com.wasimaster.wmkeyboard.core.ui.ScrollRail
import com.wasimaster.wmkeyboard.core.ui.rememberScrollRailState
import com.wasimaster.wmkeyboard.ime.CaretText
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.ProviderPicks
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.TranslateUi
import com.wasimaster.wmkeyboard.ime.lookup.SearchCompletions
import com.wasimaster.wmkeyboard.core.ui.DisabledReason
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.OpenInNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.BookmarkAdd
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Bookmark
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelMetrics
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelTabs
import com.wasimaster.wmkeyboard.ime.ui.kit.panelHeaderField
import com.wasimaster.wmkeyboard.ime.ui.kit.panelTabHeight
import com.wasimaster.wmkeyboard.ime.wmtranslate.WmTranslateBridge
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * The translate panel's service callbacks, bundled into one [KeyboardScreen]
 * parameter for the reason [ConverterCallbacks] is: its caller sits against
 * the JVM's 64K method-size ceiling, where every added parameter costs
 * bytecode. This bundle replaced three parameters with one.
 */
data class TranslateCallbacks(
    val onTarget: (String) -> Unit = {},
    /** A picker code, or "" for "detect the language". */
    val onSource: (String) -> Unit = {},
    val onEngine: (TranslateEngine) -> Unit = {},
    val onSwap: () -> Unit = {},
    /** Fetches the models the query is waiting for; cancels while they are coming. */
    val onDownload: () -> Unit = {},
    val onReplace: () -> Unit = {},
    val onInsert: () -> Unit = {},
    /** The clipboard's newest text into the text box (#474). */
    val onPaste: () -> Unit = {},
    /** Empties the text box for the next message (#1092). */
    val onClear: () -> Unit = {},
    /** Translate only when asked (#1226): sends the box's text, once. */
    val onTranslate: () -> Unit = {},
    /** Reads the translation aloud in its own language (#1085). */
    val onSpeak: () -> Unit = {},
    /** A suggestion under the text box, tapped (#1085): it becomes the text, translated. */
    val onSuggestion: (String) -> Unit = {},
    /** A word of the translation, tapped (#1085): the Dictionary looks it up. */
    val onLookUp: (String) -> Unit = {},
)

private val TranslateEngine.icon: ImageVector
    get() = when (this) {
        TranslateEngine.ONLINE -> Icons.Outlined.Cloud
        TranslateEngine.ON_DEVICE -> Icons.Outlined.PhoneAndroid
        TranslateEngine.AUTO -> Icons.Outlined.AutoMode
    }

/**
 * What the source chip says: the user's pick, or what was detected, or the
 * invitation to let it detect. A guess off the keyboard's language carries a
 * "?", because that is what it is, and tapping the chip is how to correct it.
 */
@Composable
private fun sourceLabel(translate: TranslateUi): String = when {
    translate.sourceOverride.isNotBlank() -> TranslateClient.languageName(translate.sourceOverride)
    translate.detectedSource.isBlank() ||
        (translate.translated.isEmpty() && translate.missingModels.isEmpty()) ->
        stringResource(R.string.ime_translate_auto_detect_label)
    translate.sourceGuessed -> stringResource(
        R.string.ime_translate_source_guessed_label,
        TranslateClient.languageName(translate.detectedSource),
    )
    else -> TranslateClient.languageName(translate.detectedSource)
}

/** [sourceLabel] as a language code, or "" while the language is still to be detected. */
private fun sourceCode(translate: TranslateUi): String {
    if (translate.sourceOverride.isNotBlank()) return translate.sourceOverride.uppercase(Locale.ROOT)
    val unknown = translate.detectedSource.isBlank() ||
        (translate.translated.isEmpty() && translate.missingModels.isEmpty())
    if (unknown) return ""
    val code = translate.detectedSource.uppercase(Locale.ROOT)
    return if (translate.sourceGuessed) "$code?" else code
}

