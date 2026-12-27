package com.wasimaster.wmkeyboard.app

import com.wasimaster.wmkeyboard.core.netlog.OfflineBuild
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.settings.AnkiMode
import com.wasimaster.wmkeyboard.core.settings.LookupCardStyle
import com.wasimaster.wmkeyboard.core.settings.LookupSettings
import com.wasimaster.wmkeyboard.core.settings.SettingsDefaults
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import com.wasimaster.wmkeyboard.core.ui.stringResource
import kotlinx.coroutines.launch

/**
 * "Look up" in other apps' text selection menus is an activity alias, so
 * switching the setting off takes it out of every menu, rather than leaving
 * an entry that does nothing.
 */
internal object LookupSelectionMenu {
    private const val ALIAS = "com.wasimaster.wmkeyboard.app.LookupSelectionMenu"

    fun apply(context: Context, enabled: Boolean) {
        runCatching {
            context.packageManager.setComponentEnabledSetting(
                ComponentName(context.packageName, ALIAS),
                if (enabled) PackageManager.COMPONENT_ENABLED_STATE_DEFAULT else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
