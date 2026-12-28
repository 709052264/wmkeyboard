package com.wasimaster.wmkeyboard.ime.wmchroma

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where the WM Chroma panel is: what WM Chroma answered when it was asked for the library. */
sealed interface ChromaPhase {
    data object Loading : ChromaPhase

    /** Not installed, or installed and not the real one. */
    data object Missing : ChromaPhase

    /** Installed, with Work with WM Keyboard off in its settings. */
    data object Off : ChromaPhase

    data object Failed : ChromaPhase

    data class Ready(val library: ChromaLibrary) : ChromaPhase
}

/** Everything the WM Chroma panel draws, owned by [ChromaController] as MusicUi is by its controller. */
data class ChromaUi(
    val phase: ChromaPhase = ChromaPhase.Loading,
    /** A colour held down: its formats, to type one of them. */
    val formats: ChromaDescribed? = null,
)

sealed interface ChromaAction {
    /** Open WM Chroma's pick from the screen; the colour is typed when the keyboard comes back. */
    data object Pick : ChromaAction

    /** Type a colour as WM Chroma wrote it. */
    data class Insert(val text: String) : ChromaAction

    /** A colour held down: ask WM Chroma for its other formats. */
    data class Formats(val colour: ChromaColour) : ChromaAction

    data object OpenApp : ChromaAction

    data object Retry : ChromaAction

    data object OpenSettings : ChromaAction
}

/** What the WM Chroma panel hands back; one bundle, see `ToolHoldCallbacks.chroma`. */
data class ChromaCallbacks(
    val state: StateFlow<ChromaUi> = MutableStateFlow(ChromaUi()),
    val onAction: (ChromaAction) -> Unit = {},
)

