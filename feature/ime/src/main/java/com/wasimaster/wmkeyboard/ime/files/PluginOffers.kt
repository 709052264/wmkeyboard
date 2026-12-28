package com.wasimaster.wmkeyboard.ime.files

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import com.wasimaster.wmkeyboard.config.BuildConfig
import com.wasimaster.wmkeyboard.core.addons.AddonDownloadManager
import com.wasimaster.wmkeyboard.core.addons.AddonRepoCodec
import com.wasimaster.wmkeyboard.core.addons.AddonStore
import com.wasimaster.wmkeyboard.core.addons.AddonType
import com.wasimaster.wmkeyboard.core.settings.DeviceNetworkState
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import com.wasimaster.wmkeyboard.core.settings.stopsBackgroundWork
import kotlinx.coroutines.flow.first

/**
 * A plugin from one of the user's add-on repositories that would draw a file
 * nothing installed draws: "Office Viewer can show this file", with Get.
 *
 * [manifestUrl] and [addonId] name its page in the app's add-on store, which
 * is where it installs, after the user has seen its permissions there.
 */
data class PluginOffer(
    val manifestUrl: String,
    val addonId: String,
    val name: String,
    val description: String,
)

