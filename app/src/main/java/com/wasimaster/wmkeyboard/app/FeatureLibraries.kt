package com.wasimaster.wmkeyboard.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.modules.DownloadedModuleGate
import com.wasimaster.wmkeyboard.core.modules.ModuleFailure
import com.wasimaster.wmkeyboard.core.modules.ModuleState
import com.wasimaster.wmkeyboard.core.modules.NativeConsent
import com.wasimaster.wmkeyboard.core.modules.NativeDelivery
import com.wasimaster.wmkeyboard.core.modules.NativePin
import com.wasimaster.wmkeyboard.core.modules.NativeSource
import com.wasimaster.wmkeyboard.core.netlog.InternetPermission
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.safeString
import com.wasimaster.wmkeyboard.common.R as CommonR

/**
 * F-Droid's opt-in to library downloads, which its inclusion policy wants
 * confirmed with the warning that F-Droid did not check the files. Used by
 * the Privacy row and by a feature's own banner, so turning it on never
 * means leaving the screen that needs it. Agreeing re-reads every gate, so
 * the screen behind shows its Download button straight away.
 */
@Composable
internal fun NativeDownloadsConfirmDialog(onDone: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(stringResource(R.string.privacy_native_downloads_confirm_title)) },
        text = { Text(stringResource(R.string.privacy_native_downloads_info)) },
        confirmButton = {
            TextButton(onClick = {
                NativeConsent.set(NativeConsent.DOWNLOADS, true)
                NativeDelivery.refreshAll()
                onDone()
            }) { Text(stringResource(R.string.privacy_native_downloads_confirm_action)) }
        },
        dismissButton = {
            TextButton(onClick = onDone) { Text(stringResource(CommonR.string.common_cancel)) }
        },
    )
}

/** ML Kit's and NLLB-200's libraries: the offline build cannot get their models, so they would do nothing. */
internal val OFFLINE_USELESS_GATES = setOf("translate", "ct2")

/**
 * What a feature says on the offline build when its library is missing, on
 * F-Droid before the download opt-in (with the opt-in's own button), or
 * before a vendor's licence: [consent] is the gate's
 * [ModuleState.Missing.consent][com.wasimaster.wmkeyboard.core.modules.ModuleState.Missing.consent].
 * The offline build's banner opens the files of [gates] still missing, each
 * with where it is published, and the import.
 */
@Composable
internal fun NativeConsentBanner(consent: String, vararg gates: String) {
    // F-Droid's opt-in: turned on from here, not by a trip to a row that the
    // Privacy screen may hide behind its depth.
    if (consent == NativeConsent.DOWNLOADS) {
        var confirmOn by remember { mutableStateOf(false) }
        StateBanner(
            stringResource(R.string.models_native_consent_banner_info),
            action = stringResource(R.string.privacy_native_downloads_confirm_action),
            tone = BannerTone.WARNING,
            onAction = { confirmOn = true },
        )
        if (confirmOn) NativeDownloadsConfirmDialog(onDone = { confirmOn = false })
        return
    }
    if (consent != NativeConsent.IMPORT) {
        val navigate = LocalSettingsNavigate.current
        StateBanner(
            stringResource(R.string.models_native_consent_needed_info),
            action = stringResource(R.string.feature_libraries_title),
            tone = BannerTone.WARNING,
            onAction = { navigate(FeatureLibraryList.ROUTE) },
        )
        return
    }
    val context = LocalContext.current
    var showLinks by remember { mutableStateOf(false) }
    val runner = rememberOfflineImport()
    StateBanner(
        stringResource(R.string.models_native_import_needed_info),
        action = stringResource(R.string.offline_import_get_action),
        tone = BannerTone.WARNING,
        onAction = { showLinks = true },
    )
    if (showLinks) {
        val links = remember { nativeLibraryLinks(context, NativeDelivery.missing(gates.toSet())) }
        OfflineLinksDialog(
            links,
            onImport = {
                showLinks = false
                runner.pick()
            },
        ) { showLinks = false }
    }
}

/**
 * The line of text a screen with no room for [NativeConsentBanner] shows for
 * [consent]: where to import on the offline build, where to opt in on F-Droid.
 */
@Composable
internal fun nativeConsentInfo(consent: String): String = stringResource(
    if (consent == NativeConsent.IMPORT) R.string.models_native_import_where_info else R.string.models_native_consent_needed_info,
)

/**
 * Where each of [pins] is published: the data repository's `<sha256>-<name>`,
 * or the vendor's `.aar`, which imports whole. Pins in one archive share a link.
 */
internal fun nativeLibraryLinks(context: Context, pins: List<NativePin>): List<OfflineLink> =
    pins.groupBy { NativeDelivery.publishedUrl(it) }.mapNotNull { (url, group) ->
        url ?: return@mapNotNull null
        val size = Formatter.formatShortFileSize(context, group.sumOf { it.size })
        val names = group.joinToString(", ") { it.name }
        val label = if (group.first().source is NativeSource.Maven) {
            context.safeString(R.string.offline_import_native_archive_label, names, NativeDelivery.publishedName(group.first()), size)
        } else {
            context.safeString(R.string.offline_import_native_label, names, size)
        }
        OfflineLink(label, url)
    }

/**
 * What a screen says when [state]'s library did not arrive: [online], the
 * screen's own "did not download, check the connection" sentence, when the
 * connection is the likely reason, and the real reason otherwise
 * ([ModuleFailure]).
 */
@Composable
internal fun moduleFailedText(state: ModuleState, @StringRes online: Int): String {
    val message = ModuleFailure.message(state, online)
    return if (message.arg.isEmpty()) stringResource(message.res) else stringResource(message.res, message.arg)
}
