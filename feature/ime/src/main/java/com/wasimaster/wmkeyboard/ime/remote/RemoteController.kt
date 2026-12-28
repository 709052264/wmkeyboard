package com.wasimaster.wmkeyboard.ime.remote

import android.content.Context
import com.wasimaster.wmkeyboard.core.netlog.OfflineBuild
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Where the panel's remote stands. */
enum class RemoteStatus {
    /** Infrared, or a network remote that answered. */
    READY,
    CONNECTING,

    /** Nothing answered; a press of Power sends a wake-up where the TV's MAC is known. */
    UNREACHABLE,

    /** The TV forgot this phone, or never knew it: pair again on the tool's page. */
    NOT_PAIRED,

    /** A Roku with Control by mobile apps disabled. */
    BLOCKED,

    /** An infrared remote on a phone with no emitter. */
    NO_EMITTER,

    /** A network remote in the build without the internet permission, which local sockets need too. */
    OFFLINE_BUILD,
}

/** Everything the Remote panel draws, owned by [RemoteController]. */
data class RemoteUi(
    val devices: List<RemoteDevice> = emptyList(),
    val current: RemoteDevice? = null,
    val status: RemoteStatus = RemoteStatus.READY,
    val keys: Set<RemoteKey> = emptySet(),
    val extras: List<IrButton> = emptyList(),
)

sealed interface RemoteAction {
    data class Select(val id: String) : RemoteAction
    data class Press(val key: RemoteKey) : RemoteAction
    data class Extra(val button: IrButton) : RemoteAction
    data object Retry : RemoteAction
    data object OpenSettings : RemoteAction
}

/** What the Remote panel hands back; one bundle, see `ToolHoldCallbacks.remote`. */
data class RemoteCallbacks(
    val state: StateFlow<RemoteUi> = MutableStateFlow(RemoteUi()),
    val onAction: (RemoteAction) -> Unit = {},
)

