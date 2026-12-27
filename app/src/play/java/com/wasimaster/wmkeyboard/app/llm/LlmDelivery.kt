package com.wasimaster.wmkeyboard.app.llm

import android.app.Application
import android.content.Context
import com.google.android.play.core.splitcompat.SplitCompat
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory
import com.google.android.play.core.splitinstall.SplitInstallSessionState
import com.google.android.play.core.splitinstall.model.SplitInstallSessionStatus
import com.wasimaster.wmkeyboard.app.modules.PlayRequests
import com.wasimaster.wmkeyboard.core.debug.DebugLog
import com.wasimaster.wmkeyboard.core.localllm.LlmModule
import com.wasimaster.wmkeyboard.core.localllm.LlmModuleGate

/**
 * Play-channel delivery of the on-demand `:feature:llm` module. This
 * directory replaces `src/noplay/java` when `wmkb.enablePlayStore` is on —
 * the same seam that keeps every Play Core binary out of the F-Droid and
 * direct-download APKs (see NoPlayUpdater).
 */

private const val TAG = "modules"

/**
 * Lets this process load classes and native libraries from splits installed
 * after it started — without this, a freshly downloaded module would need an
 * app restart before [Class.forName] on the bridge succeeds. Called from
 * [WMApplication.attachBaseContext], which covers the IME service and the
 * settings activity alike (one process).
 */
fun llmSplitCompat(context: Context) {
    SplitCompat.install(context)
}
