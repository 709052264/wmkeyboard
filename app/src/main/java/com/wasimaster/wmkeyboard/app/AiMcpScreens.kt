package com.wasimaster.wmkeyboard.app

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.safeString
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Delete
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Edit
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Visibility
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.VisibilityOff
import com.wasimaster.wmkeyboard.core.settings.AiProvider
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import com.wasimaster.wmkeyboard.core.tools.McpAuth
import com.wasimaster.wmkeyboard.core.tools.McpAuthState
import com.wasimaster.wmkeyboard.core.tools.McpCatalogEntry
import com.wasimaster.wmkeyboard.core.tools.McpCatalogStore
import com.wasimaster.wmkeyboard.core.tools.McpClient
import com.wasimaster.wmkeyboard.core.tools.McpConfigImport
import com.wasimaster.wmkeyboard.core.tools.McpHeader
import com.wasimaster.wmkeyboard.core.tools.McpServerSpec
import com.wasimaster.wmkeyboard.core.tools.McpTool
import com.wasimaster.wmkeyboard.core.tools.McpToolPolicy
import com.wasimaster.wmkeyboard.core.tools.McpTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---- MCP servers (#573) ----

@StringRes
private fun McpConfigImport.SkipReason.labelRes(): Int = when (this) {
    McpConfigImport.SkipReason.COMMAND -> R.string.toolai_ai_mcp_skip_command
    McpConfigImport.SkipReason.NO_URL -> R.string.toolai_ai_mcp_skip_no_url
    McpConfigImport.SkipReason.BAD_URL -> R.string.toolai_ai_mcp_skip_bad_url
}

@StringRes
private fun McpTransport.labelRes(): Int = when (this) {
    McpTransport.AUTO -> R.string.toolai_ai_mcp_transport_auto_label
    McpTransport.STREAMABLE_HTTP -> R.string.toolai_ai_mcp_transport_http_label
    McpTransport.SSE -> R.string.toolai_ai_mcp_transport_sse_label
}

@StringRes
private fun McpToolPolicy.labelRes(): Int = when (this) {
    McpToolPolicy.ALLOW -> R.string.toolai_ai_mcp_policy_allow_label
    McpToolPolicy.ASK -> R.string.toolai_ai_mcp_policy_ask_label
    McpToolPolicy.OFF -> R.string.toolai_ai_mcp_policy_off_label
}

private fun isLocalHost(host: String): Boolean {
    if (host == "localhost" || host == "::1" || host.endsWith(".localhost") || host.endsWith(".local")) return true
    val parts = host.split('.').mapNotNull { it.toIntOrNull() }
    if (parts.size != 4) return false
    return when (parts[0]) {
        10, 127 -> true
        192 -> parts[1] == 168
        172 -> parts[1] in 16..31
        169 -> parts[1] == 254
        else -> false
    }
}
