package com.wasimaster.wmkeyboard.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.endpoints.ServiceEndpoint
import com.wasimaster.wmkeyboard.core.netlog.OfflineBuild
import com.wasimaster.wmkeyboard.core.settings.SettingsDefaults
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import com.wasimaster.wmkeyboard.core.tools.calendar.OnThisDayClient
import com.wasimaster.wmkeyboard.core.ui.stringResource
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.launch

/** A language's name in the app's language, or its code where it has none. */
private fun languageName(code: String): String = Locale(code).displayLanguage.ifBlank { code }
