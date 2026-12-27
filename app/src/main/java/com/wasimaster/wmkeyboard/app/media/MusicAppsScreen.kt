package com.wasimaster.wmkeyboard.app.media

import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.app.CaptionText
import com.wasimaster.wmkeyboard.app.LiveSettings
import com.wasimaster.wmkeyboard.app.SettingsGroup
import com.wasimaster.wmkeyboard.app.SettingsRowIcons
import com.wasimaster.wmkeyboard.app.StateBanner
import com.wasimaster.wmkeyboard.app.WmRow
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.settings.DefaultMusicApps
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import com.wasimaster.wmkeyboard.core.settings.ToolbarTool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Route and package-manager reading for the music-player picker. */
object MusicApps {

    const val ROUTE = "musicapps"

    /**
     * One installed app as the picker lists it.
     *
     * [player] marks the apps that lead the screen: anything declaring a
     * media browser service — the service Android Auto and Assistant use to
     * find players, so a real music app almost always has one — plus whatever
     * is already ticked, which keeps a hand-picked app from sliding down into
     * the long list the moment it is chosen.
     */
    data class Entry(
        val packageName: String,
        val label: String,
        val player: Boolean,
        val installed: Boolean = true,
    )

    /**
     * Every launchable app, players first, each alphabetical.
     *
     * Visibility rides on the manifest's MAIN/LAUNCHER `<queries>` entry, the
     * same one the app-launcher tool uses: it makes every launcher-listed
     * package fully visible, which is what lets the media-browser query below
     * see their services without QUERY_ALL_PACKAGES.
     *
     * [ticked] packages that are not installed are kept, marked
     * [Entry.installed] false, so a player uninstalled for a week is not
     * silently unticked by opening this screen.
     */
    suspend fun load(pm: PackageManager, ticked: Set<String>): List<Entry> =
        withContext(Dispatchers.IO) {
            val labels = runCatching {
                val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                pm.queryIntentActivities(main, 0)
                    .mapNotNull { it.activityInfo }
                    .associate { it.packageName to it.loadLabel(pm).toString() }
            }.getOrDefault(emptyMap())
            val players = runCatching {
                pm.queryIntentServices(Intent(MEDIA_BROWSER_SERVICE), 0)
                    .mapNotNull { it.serviceInfo?.packageName }
                    .toSet()
            }.getOrDefault(emptySet())
            val installed = labels.map { (packageName, label) ->
                Entry(
                    packageName = packageName,
                    label = label,
                    player = packageName in players || packageName in ticked,
                )
            }
            val missing = (ticked - labels.keys).map {
                Entry(packageName = it, label = it, player = true, installed = false)
            }
            (installed + missing).sortedWith(
                compareByDescending<Entry> { it.player }
                    .thenBy { it.label.lowercase() },
            )
        }

    /** The service a music app publishes so other apps can browse and drive it. */
    private const val MEDIA_BROWSER_SERVICE = "android.media.browse.MediaBrowserService"
}

/** The app's launcher icon, with a placeholder tile until it decodes. */
@Composable
private fun AppIcon(packageName: String) {
    val context = LocalContext.current
    val density = LocalContext.current.resources.displayMetrics.density
    val icon by produceState<ImageBitmap?>(null, packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val px = (32 * density).toInt().coerceAtLeast(1)
                context.packageManager.getApplicationIcon(packageName)
                    .toBitmap(px, px)
                    .asImageBitmap()
            }.getOrNull()
        }
    }
    val bitmap = icon
    val shape = RoundedCornerShape(8.dp)
    if (bitmap == null) {
        Box(
            Modifier
                .size(32.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant, shape),
        )
    } else {
        Image(
            bitmap,
            contentDescription = null,
            modifier = Modifier
                .size(32.dp)
                .clip(shape),
        )
    }
}

