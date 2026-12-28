package com.wasimaster.wmkeyboard.core.music

import android.content.Context
import com.wasimaster.wmkeyboard.core.util.SnapshotFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** One recognition the user kept: the song, and when it was heard. */
@Serializable
data class MusicHistoryEntry(
    val id: Long,
    val at: Long,
    val match: SongMatch,
)

