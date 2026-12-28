package com.wasimaster.wmkeyboard.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.plugins.PluginActionSpec
import com.wasimaster.wmkeyboard.core.plugins.PluginManifest
import com.wasimaster.wmkeyboard.core.plugins.PluginManifestCodec
import com.wasimaster.wmkeyboard.core.plugins.PluginPermission
import com.wasimaster.wmkeyboard.core.plugins.PluginProviderSpec
import com.wasimaster.wmkeyboard.core.plugins.PluginSettingSpec
import com.wasimaster.wmkeyboard.core.plugins.PyFix
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.safeString

/** What pressing Fix does, as the button says it. */
internal fun fixLabel(context: Context, fix: PyFix): String = when (fix) {
    is PyFix.Replace -> context.safeString(R.string.plugin_ide_fix_replace, fix.text.trim('"', '\''))
    is PyFix.Insert -> context.getString(
        if (fix.text.trimStart().startsWith("@")) R.string.plugin_ide_fix_stub else R.string.plugin_ide_fix_import,
    )
    is PyFix.Permission -> context.safeString(R.string.plugin_ide_fix_permission, fix.wire)
    is PyFix.Host -> context.safeString(R.string.plugin_ide_fix_host, fix.host)
    is PyFix.Provider -> context.getString(R.string.plugin_ide_fix_provider)
    is PyFix.Action -> context.getString(R.string.plugin_ide_fix_action)
    is PyFix.Keyword -> context.safeString(R.string.plugin_ide_fix_keyword, fix.word)
    is PyFix.Setting -> context.safeString(R.string.plugin_ide_fix_setting, fix.key)
}

